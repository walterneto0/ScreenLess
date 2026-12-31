import Foundation

struct ListedApp: Codable, Equatable, Identifiable {
    var id: String
    var name: String
    var rules = AppRules()
    /// Its automation ran at least once.
    var ready = false
}

/// Everything the app saves. Pure: the time always comes from outside.
struct Saved: Codable, Equatable {
    var apps: [ListedApp] = []
    var general = AppRules()
    /// By app: first day without the short-video block. .max: on.
    var videos: [String: Int] = [:]
    var usage = Usage()
    var unlockDay = 0
    var unlocks = 0
    /// Average read in Settings, in minutes.
    var average: Int?
    var exit: Timer?
    var goal: Goal?
    /// Screen Time code while the user is still setting the barrier up. Then it goes to the Keychain.
    var newCode: String?

    func app(_ id: String) -> ListedApp? { apps.first { $0.id == id } }

    mutating func add(_ id: String, _ name: String) {
        if app(id) == nil { apps.append(ListedApp(id: id, name: name)) }
    }

    /// Only without rules, so removing is not a way out of them.
    func removable(_ id: String, _ time: Moment) -> Bool {
        guard let app = app(id) else { return false }
        return app.rules.block?.left(time.now) ?? 0 == 0 && current(app.rules.schedule, time.day) == nil
            && current(app.rules.limit, time.day) == nil && !video(id, time.day) && reason(id, time) == nil
    }

    mutating func remove(_ id: String, _ time: Moment) {
        if removable(id, time) { apps.removeAll { $0.id == id } }
    }

    mutating func change(_ id: String, _ edit: (inout AppRules) -> Void) {
        if id == Rules.all { edit(&general) }
        else if let i = apps.firstIndex(where: { $0.id == id }) { edit(&apps[i].rules) }
    }

    func used(_ id: String, _ time: Moment) -> Double {
        usage.time(id, from: time.dayStart, to: time.now.wall + 1, now: time.now.wall)
    }

    func reason(_ id: String, _ time: Moment) -> Reason? {
        guard let app = app(id) else { return nil }
        return Rules.reason(id, app.rules, all: general, used: used(id, time), now: time.now, day: time.day, minute: time.minute)
    }

    func video(_ id: String, _ day: Int) -> Bool { day < videos[id] ?? 0 }

    /// Turning on takes effect now; off, the next day. Asking again does not delay it.
    mutating func setVideo(_ id: String, _ on: Bool, _ day: Int) {
        videos[id] = on ? .max : min(videos[id] ?? 0, day + 1)
    }

    func blocked(_ id: String, _ time: Moment) -> Bool { video(id, time.day) || reason(id, time) != nil }

    /// The automation told that an app opened. true: show the block.
    mutating func opened(_ id: String, _ time: Moment) -> Bool {
        guard let i = apps.firstIndex(where: { $0.id == id }) else { return false }
        apps[i].ready = true
        if blocked(id, time) { return true }
        usage.opened(id, at: time.now.wall)
        return false
    }

    mutating func closed(_ id: String, _ time: Moment) { usage.closed(id, at: time.now.wall) }

    func unlocksLeft(_ day: Int) -> Int { unlockDay == day ? max(0, Rules.maxUnlocks - unlocks) : Rules.maxUnlocks }

    mutating func unlock(_ keys: [String], _ time: Moment) -> Bool {
        guard unlocksLeft(time.day) > 0 else { return false }
        unlocks = unlockDay == time.day ? unlocks + 1 : 1
        unlockDay = time.day
        for key in keys { change(key) { $0.unlock = Timer(Rules.unlockTime, time.now) } }
        return true
    }
}

/// A moment seen by both clocks and by the calendar.
struct Moment {
    var now: Now
    /// Days since 1970, in the phone's time zone.
    var day: Int
    var minute: Int
    var dayStart: Double

    init(now: Now, calendar: Calendar) {
        let date = Date(timeIntervalSince1970: now.wall)
        let start = calendar.startOfDay(for: date)
        let parts = calendar.dateComponents([.hour, .minute], from: date)
        self.now = now
        day = Self.day(of: date, calendar)
        minute = parts.hour! * 60 + parts.minute!
        dayStart = start.timeIntervalSince1970
    }

    static func day(of date: Date, _ calendar: Calendar) -> Int {
        var utc = Calendar(identifier: .gregorian)
        utc.timeZone = TimeZone(secondsFromGMT: 0)!
        var local = Calendar(identifier: .gregorian)
        local.timeZone = calendar.timeZone
        let same = utc.date(from: local.dateComponents([.year, .month, .day], from: date))!
        return Int((same.timeIntervalSince1970 / 86400).rounded(.down))
    }
}
