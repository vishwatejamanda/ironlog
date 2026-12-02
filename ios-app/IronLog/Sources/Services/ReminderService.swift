import Foundation
import UserNotifications

enum ReminderType: String, CaseIterable, Sendable {
    case gym = "GYM"
    case walking = "WALKING"

    var identifier: String { "com.ironlog.reminder.\(rawValue.lowercased())" }
    var title: String {
        switch self {
        case .gym: return "Let's Start Gym!"
        case .walking: return "Walking Time!"
        }
    }
    var defaultMessage: String {
        switch self {
        case .gym: return "Time for your workout. Open IronLog and crush your sets."
        case .walking: return "Time for your daily walk. Lace up and get your steps in."
        }
    }
    var defaultHour: Int { self == .gym ? 18 : 7 }
    var defaultMinute: Int { self == .gym ? 0 : 30 }
}

struct ReminderConfig: Sendable, Equatable {
    var type: ReminderType
    var enabled: Bool
    var hour: Int
    var minute: Int

    var formattedTime: String {
        String(format: "%02d:%02d", hour, minute)
    }

    var dateValue: Date {
        var comps = Calendar.current.dateComponents([.year, .month, .day], from: Date())
        comps.hour = hour
        comps.minute = minute
        return Calendar.current.date(from: comps) ?? Date()
    }
}

enum ReminderService {
    private static var defaults: UserDefaults { .standard }

    static func load(type: ReminderType) -> ReminderConfig {
        let prefix = type.rawValue.lowercased()
        let enabled = defaults.bool(forKey: "reminder_\(prefix)_enabled")
        let hasHour = defaults.object(forKey: "reminder_\(prefix)_hour") != nil
        let hour = hasHour ? defaults.integer(forKey: "reminder_\(prefix)_hour") : type.defaultHour
        let minute = hasHour ? defaults.integer(forKey: "reminder_\(prefix)_minute") : type.defaultMinute
        return ReminderConfig(type: type, enabled: enabled, hour: hour, minute: minute)
    }

    static func save(_ config: ReminderConfig) {
        let prefix = config.type.rawValue.lowercased()
        defaults.set(config.enabled, forKey: "reminder_\(prefix)_enabled")
        defaults.set(config.hour, forKey: "reminder_\(prefix)_hour")
        defaults.set(config.minute, forKey: "reminder_\(prefix)_minute")
    }

    static func requestPermissionAndSchedule(_ config: ReminderConfig) async -> Bool {
        save(config)
        let center = UNUserNotificationCenter.current()
        if !config.enabled {
            center.removePendingNotificationRequests(withIdentifiers: [config.type.identifier])
            return true
        }
        let granted = (try? await center.requestAuthorization(options: [.alert, .sound, .badge])) ?? false
        guard granted else { return false }

        center.removePendingNotificationRequests(withIdentifiers: [config.type.identifier])
        let content = UNMutableNotificationContent()
        content.title = config.type.title
        content.body = config.type.defaultMessage
        content.sound = .default

        var dateComponents = DateComponents()
        dateComponents.hour = config.hour
        dateComponents.minute = config.minute
        let trigger = UNCalendarNotificationTrigger(dateMatching: dateComponents, repeats: true)
        let request = UNNotificationRequest(identifier: config.type.identifier, content: content, trigger: trigger)
        try? await center.add(request)
        return true
    }

    static func triggerTestNotification(type: ReminderType) async {
        let center = UNUserNotificationCenter.current()
        _ = try? await center.requestAuthorization(options: [.alert, .sound])
        let content = UNMutableNotificationContent()
        content.title = "[Test] \(type.title)"
        content.body = type.defaultMessage
        content.sound = .default
        let trigger = UNTimeIntervalNotificationTrigger(timeInterval: 2, repeats: false)
        let request = UNNotificationRequest(identifier: "\(type.identifier).test", content: content, trigger: trigger)
        try? await center.add(request)
    }

    static func cancelAll() {
        let center = UNUserNotificationCenter.current()
        center.removePendingNotificationRequests(withIdentifiers: ReminderType.allCases.map(\.identifier))
        for type in ReminderType.allCases {
            let prefix = type.rawValue.lowercased()
            defaults.removeObject(forKey: "reminder_\(prefix)_enabled")
            defaults.removeObject(forKey: "reminder_\(prefix)_hour")
            defaults.removeObject(forKey: "reminder_\(prefix)_minute")
        }
    }
}
