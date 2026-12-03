import CoreMotion
import Foundation
import Observation

private final class SignalCollector: @unchecked Sendable {
    private let lock = NSLock()
    private var items: [NightActivitySignal] = []

    func append(_ item: NightActivitySignal) {
        lock.lock()
        items.append(item)
        lock.unlock()
    }

    func sorted() -> [NightActivitySignal] {
        lock.lock()
        let copy = items.sorted { $0.timestampMillis < $1.timestampMillis }
        lock.unlock()
        return copy
    }
}

private final class PedometerBox: @unchecked Sendable {
    private let pedometer = CMPedometer()
    private let motionManager = CMMotionActivityManager()

    func start(from startOfDay: Date, onSteps: @escaping @Sendable (Int) -> Void) {
        pedometer.queryPedometerData(from: startOfDay, to: Date()) { data, _ in
            if let steps = data?.numberOfSteps.intValue {
                onSteps(steps)
            }
        }
        pedometer.startUpdates(from: startOfDay) { data, _ in
            if let steps = data?.numberOfSteps.intValue {
                onSteps(steps)
            }
        }
    }

    func stop() {
        pedometer.stopUpdates()
    }

    /// Queries iPhone hardware pedometer + motion coprocessor in 15-min buckets offline (past 7 days buffered by iOS).
    func queryOvernightBuckets(from startDate: Date, to endDate: Date, completion: @escaping @Sendable ([NightActivitySignal]) -> Void) {
        guard endDate > startDate else {
            completion([])
            return
        }
        let stepBucketSeconds: TimeInterval = 15 * 60
        var sliceStarts: [Date] = []
        var cursor = startDate
        while cursor < endDate {
            sliceStarts.append(cursor)
            cursor = cursor.addingTimeInterval(stepBucketSeconds)
        }

        let group = DispatchGroup()
        let collector = SignalCollector()

        if CMPedometer.isStepCountingAvailable() {
            for sliceStart in sliceStarts {
                let sliceEnd = min(sliceStart.addingTimeInterval(stepBucketSeconds), endDate)
                group.enter()
                pedometer.queryPedometerData(from: sliceStart, to: sliceEnd) { data, _ in
                    defer { group.leave() }
                    let steps = data?.numberOfSteps.intValue ?? 0
                    if steps >= 5 {
                        let ts = Int64(sliceEnd.timeIntervalSince1970 * 1000)
                        collector.append(NightActivitySignal(timestampMillis: ts, stepDelta: steps, screenActive: false, unlocked: false, note: "iPhone hardware pedometer"))
                    }
                }
            }
        }

        if CMMotionActivityManager.isActivityAvailable() {
            group.enter()
            motionManager.queryActivityStarting(from: startDate, to: endDate, to: .main) { activities, _ in
                defer { group.leave() }
                guard let activities else { return }
                for act in activities where !act.stationary && (act.walking || act.running || act.unknown == false) {
                    let ts = Int64(act.startDate.timeIntervalSince1970 * 1000)
                    collector.append(NightActivitySignal(timestampMillis: ts, stepDelta: 0, screenActive: true, unlocked: true, note: "iPhone motion activity"))
                }
            }
        }

        group.notify(queue: .main) {
            completion(collector.sorted())
        }
    }
}

@Observable
@MainActor
final class StepTrackerService {
    private let box = PedometerBox()
    private(set) var isTrackingActive = false
    private(set) var todayHardwareSteps = 0

    var isStepCountingAvailable: Bool {
        CMPedometer.isStepCountingAvailable()
    }

    var authorizationStatus: CMAuthorizationStatus {
        CMPedometer.authorizationStatus()
    }

    func startTracking(onStepsUpdated: @escaping @MainActor (Int) -> Void) {
        guard CMPedometer.isStepCountingAvailable() else {
            isTrackingActive = false
            return
        }
        let startOfDay = Calendar.current.startOfDay(for: Date())
        isTrackingActive = true

        box.start(from: startOfDay) { [weak self] steps in
            Task { @MainActor in
                self?.todayHardwareSteps = steps
                onStepsUpdated(steps)
            }
        }
    }

    func stopTracking() {
        if isTrackingActive {
            box.stop()
            isTrackingActive = false
        }
    }

    func fetchOvernightMotionSignals(from startDate: Date, to endDate: Date) async -> [NightActivitySignal] {
        await withCheckedContinuation { continuation in
            box.queryOvernightBuckets(from: startDate, to: endDate) { signals in
                continuation.resume(returning: signals)
            }
        }
    }
}
