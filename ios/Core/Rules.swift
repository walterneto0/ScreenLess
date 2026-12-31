import Foundation

/// Daily window in minutes of the day. May cross midnight.
struct Window: Codable, Equatable { var start: Int; var end: Int }

/// What applies from a day on. nil: nothing.
struct Version<Value: Codable & Equatable>: Codable, Equatable { var from: Int; var value: Value? }

/// Running occurrence of a schedule: the day it started and the minutes left.
struct Occurrence: Equatable { var day: Int; var left: Int }

/// elapsed keeps counting while the phone sleeps and ignores clock changes; it restarts with the phone (boot).
struct Now { var wall: Double; var elapsed: Double; var boot: String }

struct Timer: Codable, Equatable {
    var endWall: Double
    var endElapsed: Double
    var boot: String

    init(_ seconds: Double, _ now: Now) {
        endWall = now.wall + seconds
        endElapsed = now.elapsed + seconds
        boot = now.boot
    }

    /// Negative after the end. After a reboot, uses the system time.
    func signed(_ now: Now) -> Double {
        !boot.isEmpty && boot == now.boot ? endElapsed - now.elapsed : endWall - now.wall
    }

    func left(_ now: Now) -> Double { max(0, signed(now)) }
}

func current<V>(_ versions: [Version<V>], _ day: Int) -> V? { versions.last { $0.from <= day }?.value }

private func adding<V>(_ versions: [Version<V>], _ value: V?, from: Int) -> [Version<V>] {
    Array((versions.filter { $0.from < from } + [Version(from: from, value: value)]).suffix(3))
}

enum Schedule {
    /// There can be two: yesterday's, under the old rules, and today's.
    static func active(_ versions: [Version<Window>], day today: Int, minute: Int) -> [Occurrence] {
        [today, today - 1].compactMap { day in
            guard let window = current(versions, day) else { return nil }
            let since = (today - day) * 1440 + minute - window.start
            let length = (window.end - window.start + 1440) % 1440
            return (0..<length).contains(since) ? Occurrence(day: day, left: length - since) : nil
        }
    }

    /// First day a change can apply without shortening the running block.
    static func startDay(_ versions: [Version<Window>], day: Int, minute: Int) -> Int {
        if current(versions, day) != nil { return day + 1 }
        return active(versions, day: day, minute: minute).isEmpty ? day - 1 : day
    }

    /// Creating takes effect now; changing or deleting, tomorrow.
    static func change(_ versions: [Version<Window>], to window: Window?, day: Int, minute: Int) -> [Version<Window>] {
        adding(versions, window, from: window == nil ? day + 1 : startDay(versions, day: day, minute: minute))
    }
}

enum Limit {
    /// Creating or lowering takes effect now; raising or deleting, tomorrow.
    static func change(_ versions: [Version<Int>], to minutes: Int?, day: Int) -> [Version<Int>] {
        let now = current(versions, day)
        let tighter = minutes.map { now == nil || $0 < now! } ?? false
        return adding(versions, minutes, from: tighter ? day : day + 1)
    }
}

/// Why an app is blocked: minutes left and what the unlock must release.
struct Reason: Equatable { var minutes: Int; var keys: [String] }

struct AppRules: Codable, Equatable {
    var block: Timer?
    var unlock: Timer?
    var schedule: [Version<Window>] = []
    var limit: [Version<Int>] = []
    /// Day from which the app is left out of the block for all apps.
    var freeFrom: Int?
}

/// Unlock progress of the code kept by the barrier.
enum ExitPhase: Equatable { case none, waiting(Double), open(Double) }

enum Rules {
    static let all = "*"
    static let day: Double = 24 * 3600
    static let exitWindow: Double = 3600
    static let unlockTime: Double = 5 * 60
    static let maxUnlocks = 2

    /// Central decision. used: seconds of use today.
    static func reason(_ id: String, _ app: AppRules, all general: AppRules, used: Double, now: Now, day: Int, minute: Int) -> Reason? {
        var minutes: [Int] = []
        var keys: [String] = []
        if (app.unlock?.left(now) ?? 0) == 0 {
            if let left = app.block?.left(now), left > 0 { minutes.append(Int((left / 60).rounded(.up))) }
            minutes += Schedule.active(app.schedule, day: day, minute: minute).map(\.left)
            if let limit = current(app.limit, day), used >= Double(limit * 60) { minutes.append(1440 - minute) }
            if !minutes.isEmpty { keys.append(id) }
        }
        if (general.unlock?.left(now) ?? 0) == 0 {
            let hits = Schedule.active(general.schedule, day: day, minute: minute).filter { (app.freeFrom ?? .max) > $0.day }
            if !hits.isEmpty {
                minutes += hits.map(\.left)
                keys.append(all)
            }
        }
        return minutes.max().map { Reason(minutes: $0, keys: keys) }
    }

    /// 24 h wait and 1 h to use it; then the request expires.
    static func exit(_ request: Timer?, _ now: Now) -> ExitPhase {
        guard let left = request?.signed(now) else { return .none }
        if left > 0 { return .waiting(left) }
        return left > -exitWindow ? .open(left + exitWindow) : .none
    }
}
