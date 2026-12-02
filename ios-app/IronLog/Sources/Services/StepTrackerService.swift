import CoreMotion
import Foundation
import Observation

@Observable
@MainActor
final class StepTrackerService {
    private let pedometer = CMPedometer()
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

        pedometer.queryPedometerData(from: startOfDay, to: Date()) { [weak self] data, _ in
            guard let steps = data?.numberOfSteps.intValue else { return }
            Task { @MainActor in
                self?.todayHardwareSteps = steps
                onStepsUpdated(steps)
            }
        }

        pedometer.startUpdates(from: startOfDay) { [weak self] data, _ in
            guard let steps = data?.numberOfSteps.intValue else { return }
            Task { @MainActor in
                self?.todayHardwareSteps = steps
                onStepsUpdated(steps)
            }
        }
    }

    func stopTracking() {
        if isTrackingActive {
            pedometer.stopUpdates()
            isTrackingActive = false
        }
    }
}
