import Foundation
import XCTest
@testable import ScreenLessCore

final class CoreTests: XCTestCase {
    private var calendar: Calendar = {
        var c = Calendar(identifier: .gregorian)
        c.timeZone = TimeZone(identifier: "America/Sao_Paulo")!
        return c
    }()

    /// 10 May 2026 at 00:00 plus minutes.
    private func at(_ minutes: Double, boot: String = "a", elapsed: Double? = nil) -> Moment {
        let start = calendar.date(from: DateComponents(year: 2026, month: 5, day: 10))!.timeIntervalSince1970
        return Moment(now: Now(wall: start + minutes * 60, elapsed: elapsed ?? minutes * 60, boot: boot), calendar: calendar)
    }

    private func saved() -> Saved { var s = Saved(); s.add("x", "X"); return s }

    func testDayAndMinuteFollowTheTimeZone() {
        let late = at(23 * 60 + 30)
        XCTAssertEqual(late.minute, 23 * 60 + 30)
        XCTAssertEqual(at(24 * 60).day, late.day + 1)
        XCTAssertEqual(at(0).day, 20583)
    }

    func testBlockIgnoresTheClockButSurvivesReboot() {
        var s = saved()
        s.change("x") { $0.block = Timer(Rules.day, at(0).now) }
        XCTAssertEqual(s.reason("x", at(60))?.minutes, 23 * 60)
        XCTAssertNotNil(s.reason("x", at(3000, elapsed: 3600)), "clock moved forward")
        XCTAssertNil(s.reason("x", at(24 * 60)))
        XCTAssertNotNil(s.reason("x", at(60, boot: "b", elapsed: 0)))
    }

    func testScheduleStartsNowAndChangesTomorrow() {
        let t = at(23 * 60)
        let night = Schedule.change([], to: Window(start: 22 * 60, end: 6 * 60), day: t.day, minute: t.minute)
        XCTAssertEqual(Schedule.active(night, day: t.day, minute: t.minute), [Occurrence(day: t.day, left: 7 * 60)])
        let removed = Schedule.change(night, to: nil, day: t.day, minute: t.minute)
        XCTAssertFalse(Schedule.active(removed, day: t.day + 1, minute: 60).isEmpty, "the running night is kept")
        XCTAssertTrue(Schedule.active(removed, day: t.day + 1, minute: 23 * 60).isEmpty)
    }

    func testLimitTightensNowAndLoosensTomorrow() {
        let v = Limit.change([], to: 30, day: 5)
        XCTAssertEqual(current(v, 5), 30)
        XCTAssertEqual(current(Limit.change(v, to: 15, day: 5), 5), 15)
        let looser = Limit.change(v, to: 60, day: 5)
        XCTAssertEqual(current(looser, 5), 30)
        XCTAssertEqual(current(looser, 6), 60)
        XCTAssertEqual(current(Limit.change(v, to: nil, day: 5), 5), 30)
    }

    func testLimitBlocksAfterTheTimeAndResetsAtMidnight() {
        var s = saved()
        s.change("x") { $0.limit = Limit.change([], to: 30, day: at(0).day) }
        XCTAssertFalse(s.opened("x", at(600)))
        s.closed("x", at(629))
        XCTAssertFalse(s.opened("x", at(630)))
        s.closed("x", at(632))
        XCTAssertTrue(s.opened("x", at(640)))
        XCTAssertEqual(s.reason("x", at(640))?.minutes, 800)
        XCTAssertFalse(s.opened("x", at(1441)))
    }

    func testAllAppsAndLeavingThem() {
        var s = saved()
        let t = at(600)
        s.general.schedule = Schedule.change([], to: Window(start: 540, end: 660), day: t.day, minute: t.minute)
        XCTAssertEqual(s.reason("x", t), Reason(minutes: 60, keys: [Rules.all]))
        let from = Schedule.startDay(s.general.schedule, day: t.day, minute: t.minute)
        s.change("x") { $0.freeFrom = from }
        XCTAssertNotNil(s.reason("x", t))
        XCTAssertNil(s.reason("x", at(600 + 1440)))
    }

    func testTwoUnlocksADay() {
        var s = saved()
        s.change("x") { $0.block = Timer(Rules.day, at(0).now) }
        XCTAssertTrue(s.unlock(["x"], at(10)))
        XCTAssertNil(s.reason("x", at(14)))
        XCTAssertNotNil(s.reason("x", at(15)))
        XCTAssertTrue(s.unlock(["x"], at(20)))
        XCTAssertFalse(s.unlock(["x"], at(30)))
        XCTAssertEqual(s.unlocksLeft(at(1440).day), 2)
    }

    func testShortVideosTurnOffTomorrow() {
        var s = saved()
        s.setVideo("x", true, 5)
        XCTAssertTrue(s.video("x", 5))
        s.setVideo("x", false, 5)
        XCTAssertTrue(s.video("x", 5))
        s.setVideo("x", false, 6)
        XCTAssertFalse(s.video("x", 6))
        XCTAssertFalse(s.video("y", 5))
    }

    func testRemovingIsNotAWayOut() {
        var s = saved()
        s.change("x") { $0.limit = Limit.change([], to: 30, day: at(0).day) }
        s.remove("x", at(5))
        XCTAssertNotNil(s.app("x"))
        s.change("x") { $0.limit = Limit.change($0.limit, to: nil, day: at(0).day) }
        s.remove("x", at(5))
        XCTAssertNotNil(s.app("x"))
        s.remove("x", at(1445))
        XCTAssertNil(s.app("x"))
    }

    func testUsageDropsWhatHasNoEnd() {
        var u = Usage()
        u.opened("x", at: 0); u.closed("x", at: 100)
        u.closed("x", at: 200)
        u.opened("y", at: 50); u.closed("y", at: 150)
        XCTAssertEqual(u.time(nil, from: 0, to: 1000, now: 1000), 150)
        XCTAssertEqual(u.time("x", from: 40, to: 1000, now: 1000), 60)
        u.opened("x", at: 1000)
        XCTAssertEqual(u.time("x", from: 1000, to: 9999, now: 1060), 60)
        XCTAssertEqual(u.time("x", from: 1000, to: 1e9, now: 1000 + 7 * 3600), 0)
        u.closed("x", at: 1000 + 7 * 3600)
        XCTAssertEqual(u.spans.count, 2)
        XCTAssertEqual(u.openings("x", from: 0, to: 1000), 1)
    }

    func testDaysAndAverageCountOnlyFullDays() {
        var u = Usage()
        let first = at(600).now.wall, day = 86400.0
        u.opened("x", at: first); u.closed("x", at: first + 60)
        u.opened("x", at: first + day); u.closed("x", at: first + day + 600)
        u.opened("x", at: first + 2 * day); u.closed("x", at: first + 2 * day + 30)
        let days = u.days("x", 7, now: first + 2 * day + 60, calendar)
        XCTAssertEqual(days.suffix(3).map(\.seconds), [60, 600, 30])
        XCTAssertEqual(days.average, 600)
        u.opened("y", at: first - 5 * day)
        XCTAssertEqual(u.since, first - 5 * day, "whatever the order")
        XCTAssertNil(Usage().days(nil, 7, now: first, calendar).average)
        XCTAssertEqual(u.hours("x", dayStart: at(0).now.wall, now: first + 60)[10], 60)
    }

    func testGoalWeekStartsWhenChosen() {
        var u = Usage()
        let start = Date(timeIntervalSince1970: at(0).now.wall), day = 86400.0
        let goal = Goal(percent: 20, baseline: 1000, start: start)
        XCTAssertEqual(goal.weekly, 5600)
        for d in [6.0, 7.0, 8.0] { u.opened("x", at: at(600).now.wall + d * day); u.closed("x", at: at(601).now.wall + d * day) }
        XCTAssertEqual(goal.used(u, now: at(700).now.wall + 8 * day, calendar), 120)
    }

    func testExitWaitsADayAndExpires() {
        let request = Timer(Rules.day, at(0).now)
        XCTAssertEqual(Rules.exit(nil, at(0).now), .none)
        XCTAssertEqual(Rules.exit(request, at(60).now), .waiting(23 * 3600))
        XCTAssertEqual(Rules.exit(request, at(1450).now), .open(50 * 60))
        XCTAssertEqual(Rules.exit(request, at(1501).now), .none)
    }

    func testShortVideoAddresses() {
        for yes in ["https://m.youtube.com/shorts/abc", "https://www.instagram.com/reels/", "https://instagram.com/reel/x/",
                    "https://www.instagram.com/user/reel/x/", "https://www.tiktok.com/", "https://www.facebook.com/reel/1", "https://k.kwai.com/p/1"] {
            XCTAssertTrue(ShortUrls.matches(URL(string: yes)!), yes)
        }
        for no in ["https://m.youtube.com/watch?v=1", "https://www.instagram.com/direct/inbox/", "https://www.instagram.com/p/x/",
                   "https://nottiktok.com/", "https://www.instagram.com/reelsfan/", "about:blank"] {
            XCTAssertFalse(ShortUrls.matches(URL(string: no)!), no)
        }
    }

    func testSignatureExpiry() {
        let list = "<?xml version=\"1.0\"?><plist version=\"1.0\"><dict><key>ExpirationDate</key><date>2026-05-17T00:00:00Z</date></dict></plist>"
        let expiry = Signature.expiry(Data([0x30, 0x82, 0xFF]) + Data(list.utf8) + Data([0x00, 0xFE]))
        XCTAssertEqual(expiry, ISO8601DateFormatter().date(from: "2026-05-17T00:00:00Z"))
        XCTAssertNil(Signature.expiry(Data("nothing".utf8)))
        let end = expiry!.timeIntervalSince1970
        XCTAssertFalse(Signature.ending(expiry, now: end - 86401))
        XCTAssertTrue(Signature.ending(expiry, now: end - 86400))
        XCTAssertFalse(Signature.ending(nil, now: end))
    }

    func testStateSurvivesSaving() throws {
        var s = saved()
        s.setVideo("x", true, 5)
        s.change("x") { $0.block = Timer(60, at(0).now); $0.schedule = [Version(from: 1, value: nil)] }
        XCTAssertEqual(try JSONDecoder().decode(Saved.self, from: JSONEncoder().encode(s)), s)
    }
}
