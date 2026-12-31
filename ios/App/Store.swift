import LocalAuthentication
import SwiftUI
import UserNotifications

/// Saves everything in one file and gives the time to the rules.
@MainActor
final class Store: ObservableObject {
    static let shared = Store()

    struct Shown: Identifiable { let id: String }

    @Published private(set) var saved: Saved
    /// App whose block screen is open.
    @Published var shown: Shown?
    @Published private(set) var notices = true
    /// Only for the screenshots.
    private(set) var dark = false
    private let file: URL
    /// When the free signature ends. nil: does not end, as on the simulator.
    private(set) var expiry = Bundle.main.url(forResource: "embedded", withExtension: "mobileprovision")
        .flatMap { try? Data(contentsOf: $0) }.flatMap(Signature.expiry)

    private init() {
        let folder = URL.applicationSupportDirectory
        try? FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        file = folder.appending(path: "state.json")
        saved = Saved()
        #if DEBUG
        if ProcessInfo.processInfo.arguments.contains("-demo") {
            saved = Demo.saved(time)
            expiry = .now.addingTimeInterval(20 * 3600)
            dark = ProcessInfo.processInfo.arguments.contains("-dark")
            shown = UserDefaults.standard.string(forKey: "block").map { Shown(id: $0) }
            return
        }
        #endif
        guard let data = try? Data(contentsOf: file) else { return }
        if let read = try? JSONDecoder().decode(Saved.self, from: data) { saved = read }
        // Kept apart, so that saving again does not destroy the rules
        else { try? data.write(to: folder.appending(path: "state.broken.json")) }
    }

    var time: Moment { Moment(now: Now(wall: Date.now.timeIntervalSince1970, elapsed: Self.elapsed, boot: Self.boot), calendar: .current) }

    /// Continues while the phone sleeps.
    private static var elapsed: Double { Double(clock_gettime_nsec_np(CLOCK_MONOTONIC_RAW)) / 1e9 }

    /// Empty if the system does not tell; then the rules use the wall clock.
    private static let boot: String = {
        var size = 0
        guard sysctlbyname("kern.bootsessionuuid", nil, &size, nil, 0) == 0, size > 0 else { return "" }
        var text = [CChar](repeating: 0, count: size)
        return sysctlbyname("kern.bootsessionuuid", &text, &size, nil, 0) == 0 ? String(cString: text) : ""
    }()

    @discardableResult
    func update<T>(_ edit: (inout Saved, Moment) -> T) -> T {
        var next = saved
        let result = edit(&next, time)
        if next != saved {
            saved = next
            try? JSONEncoder().encode(saved).write(to: file, options: .atomic)
        }
        return result
    }

    /// Screens show time left, so they must be drawn again when the app returns.
    func refresh() {
        objectWillChange.send()
        warnBeforeExpiry()
        Task { notices = await UNUserNotificationCenter.current().notificationSettings().authorizationStatus == .authorized }
    }

    // MARK: Automations

    private static let lastKey = "lastBlocked"

    func opened(_ id: String) -> Bool {
        warnBeforeExpiry()
        let blocked = update { $0.opened(id, $1) }
        if blocked { UserDefaults.standard.set(id, forKey: Self.lastKey) } else { warnAtLimit(id) }
        return blocked
    }

    func closed(_ id: String) {
        update { $0.closed(id, $1) }
        UNUserNotificationCenter.current().removePendingNotificationRequests(withIdentifiers: [id])
    }

    func showLast() {
        if let id = UserDefaults.standard.string(forKey: Self.lastKey), saved.blocked(id, time) { shown = Shown(id: id) }
    }

    /// iOS does not let an app come to the front by itself, so the end of the limit is only told.
    private func warnAtLimit(_ id: String) {
        guard let app = saved.app(id), let limit = current(app.rules.limit, time.day) else { return }
        let left = Double(limit * 60) - saved.used(id, time)
        guard left > 0 else { return }
        let content = UNMutableNotificationContent()
        content.title = T("app_blocked", app.name)
        content.body = T("until_day_end")
        content.sound = .default
        let trigger = UNTimeIntervalNotificationTrigger(timeInterval: max(1, left), repeats: false)
        UNUserNotificationCenter.current().add(UNNotificationRequest(identifier: id, content: content, trigger: trigger))
    }

    /// Scheduled again at each use: a renewed app has a new date, and the same identifier replaces the old notice.
    private func warnBeforeExpiry() {
        let center = UNUserNotificationCenter.current(), key = "expiry"
        guard let expiry else { return center.removePendingNotificationRequests(withIdentifiers: [key]) }
        let left = expiry.timeIntervalSinceNow - Signature.warning
        guard left > 0 else { return }
        let content = UNMutableNotificationContent()
        content.title = T("expiry")
        content.body = expiryNote ?? ""
        content.sound = .default
        center.add(UNNotificationRequest(identifier: key, content: content,
                                         trigger: UNTimeIntervalNotificationTrigger(timeInterval: left, repeats: false)))
    }

    var expiryNote: String? { expiry.map { T("expiry_note", $0.formatted(date: .abbreviated, time: .shortened)) } }

    func askNotices() async {
        let center = UNUserNotificationCenter.current()
        if await center.notificationSettings().authorizationStatus == .denied { openSettings() }
        else { _ = try? await center.requestAuthorization(options: [.alert, .sound]) }
        refresh()
    }

    func openSettings() {
        if let url = URL(string: UIApplication.openSettingsURLString) { UIApplication.shared.open(url) }
    }

    // MARK: Unlock

    static var hasPasscode: Bool { LAContext().canEvaluatePolicy(.deviceOwnerAuthentication, error: nil) }

    func confirm(_ reason: String) async -> Bool {
        (try? await LAContext().evaluatePolicy(.deviceOwnerAuthentication, localizedReason: reason)) ?? false
    }

    func unlock(_ id: String) async {
        guard let keys = saved.reason(id, time)?.keys, await confirm(T("unlock", duration(Rules.unlockTime))),
              update({ $0.unlock(keys, $1) }) else { return }
        shown = nil
        if let scheme = KnownApp.of(id)?.scheme, let url = URL(string: "\(scheme)://") { await UIApplication.shared.open(url) }
    }
}
