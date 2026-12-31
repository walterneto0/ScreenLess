import Foundation

/// One stretch of use, in seconds since 1970.
struct Span: Codable, Equatable { var app: String; var start: Double; var end: Double }

/// Time of use, from what the automations tell. A use without its end is not counted: nothing is estimated.
struct Usage: Codable, Equatable {
    var spans: [Span] = []
    var opens: [String: [Double]] = [:]
    /// Apps open now. Older than this, the closing was missed.
    var open: [String: Double] = [:]
    static let longest: Double = 6 * 3600
    static let kept: Double = 62 * 24 * 3600

    mutating func opened(_ app: String, at time: Double) {
        open[app] = time
        opens[app, default: []].append(time)
        spans.removeAll { $0.end < time - Self.kept }
        opens[app]?.removeAll { $0 < time - Self.kept }
    }

    mutating func closed(_ app: String, at time: Double) {
        guard let start = open.removeValue(forKey: app), time > start, time - start <= Self.longest else { return }
        spans.append(Span(app: app, start: start, end: time))
    }

    /// Seconds of use in a period, today's running use included. app nil: all, counting split view once.
    func time(_ app: String?, from: Double, to: Double, now: Double) -> Double {
        let running = open.filter { now - $0.value <= Self.longest }.map { Span(app: $0.key, start: $0.value, end: now) }
        let clipped = (spans + running).filter { app == nil || $0.app == app }
            .map { (max($0.start, from), min($0.end, to)) }.filter { $0.1 > $0.0 }.sorted { $0.0 < $1.0 }
        var total = 0.0, reached = -Double.infinity
        for (start, end) in clipped where end > reached {
            total += end - max(start, reached)
            reached = end
        }
        return total
    }

    func openings(_ app: String, from: Double, to: Double) -> Int {
        (opens[app] ?? []).filter { $0 >= from && $0 < to }.count
    }

    /// First moment with data. nil: none yet.
    var since: Double? { opens.values.compactMap { $0.min() }.min() }

    /// Seconds in each hour of the day that starts at dayStart.
    func hours(_ app: String?, dayStart: Double, now: Double) -> [Double] {
        (0..<24).map { time(app, from: dayStart + Double($0) * 3600, to: dayStart + Double($0 + 1) * 3600, now: now) }
    }

    /// The last days, today included. full: has data from beginning to end, so it counts in averages.
    func days(_ app: String?, _ count: Int, now: Double, _ calendar: Calendar) -> [DayUse] {
        let today = calendar.startOfDay(for: Date(timeIntervalSince1970: now))
        return (0..<count).reversed().map { back in
            let start = calendar.date(byAdding: .day, value: -back, to: today)!
            let end = calendar.date(byAdding: .day, value: 1, to: start)!
            let full = back > 0 && (since ?? .infinity) <= start.timeIntervalSince1970
            return DayUse(start: start, seconds: time(app, from: start.timeIntervalSince1970, to: end.timeIntervalSince1970, now: now), full: full)
        }
    }
}

struct DayUse: Equatable { var start: Date; var seconds: Double; var full: Bool }

extension [DayUse] {
    /// Average of the full days. nil: none yet.
    var average: Double? {
        let full = filter(\.full)
        return full.isEmpty ? nil : full.map(\.seconds).reduce(0, +) / Double(full.count)
    }
}

/// Use the listed apps percent less than baseline, the daily average when it was chosen. start: its first day.
struct Goal: Codable, Equatable {
    var percent: Int
    var baseline: Double
    var start: Date
    static let options = [10, 20, 30]
    static let daysNeeded = 3

    static func target(_ baseline: Double, _ percent: Int) -> Double { baseline * Double(100 - percent) / 100 }
    var weekly: Double { Self.target(baseline, percent) * 7 }

    /// Time in the running week, which begins on the weekday the goal was chosen.
    func used(_ usage: Usage, now: Double, _ calendar: Calendar) -> Double {
        let today = calendar.startOfDay(for: Date(timeIntervalSince1970: now))
        let passed = calendar.dateComponents([.day], from: start, to: today).day ?? 0
        let week = calendar.date(byAdding: .day, value: -((passed % 7 + 7) % 7), to: today)!
        return usage.time(nil, from: week.timeIntervalSince1970, to: now + 1, now: now)
    }
}
