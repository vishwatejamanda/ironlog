import CoreMotion
import Foundation
import Observation

private final class PedometerBox: @unchecked Sendable {
    private let pedometer = CMPedometer()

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
}
