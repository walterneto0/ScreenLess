#if DEBUG
import Foundation

/// Made-up data for the screenshots of UITests. Never saved, and not in release builds.
enum Demo {
    static func saved(_ time: Moment) -> Saved {
        var saved = Saved()
        for id in ["instagram", "youtube", "tiktok", "whatsapp", "netflix"] { saved.add(id, KnownApp.of(id)!.name) }
        for i in saved.apps.indices where saved.apps[i].id != "netflix" { saved.apps[i].ready = true }
        for back in 0..<30 {
            let day = time.dayStart - Double(back) * 86400
            for (n, app) in saved.apps.enumerated() {
                let start = day + Double(8 + n * 2) * 3600, length = Double(600 + (back * 7 + n * 5) % 9 * 240)
                guard start + length < time.now.wall else { continue }
                saved.usage.opened(app.id, at: start)
                saved.usage.closed(app.id, at: start + length)
            }
        }
        saved.setVideo("instagram", true, time.day)
        saved.change("youtube") { $0.limit = [Version(from: time.day - 9, value: 30)] }
        saved.change("whatsapp") { $0.schedule = [Version(from: time.day - 9, value: Window(start: 1320, end: 360))] }
        saved.change("tiktok") { $0.block = Timer(Rules.day, time.now) }
        saved.average = 285
        return saved
    }
}
#endif
