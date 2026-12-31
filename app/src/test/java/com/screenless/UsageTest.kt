package com.screenless

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class UsageTest {
    private val zone = ZoneId.of("America/Sao_Paulo")
    private val day = LocalDate.of(2026, 5, 10)
    private val min = 60_000L

    /** Minutes since midnight of the test day. */
    private fun at(m: Int) = day.atStartOfDay(zone).toInstant().toEpochMilli() + m * min
    private fun on(m: Int, pkg: String, screen: String = "a") = UsageEvent(Moment.Resumed, at(m), pkg, screen)
    private fun off(m: Int, pkg: String, screen: String = "a") = UsageEvent(Moment.Paused, at(m), pkg, screen)
    private fun stop(m: Int, pkg: String, screen: String = "a") = UsageEvent(Moment.Stopped, at(m), pkg, screen)
    private fun of(vararg e: UsageEvent, until: Int = 1440, on: LocalDate = day) = Usage.day(on, Usage.read(e.toList(), at(until)), zone)

    @Test fun addsTimeAndOpens() {
        val u = of(on(60, "x"), off(70, "x"), on(70, "home"), off(71, "home"), on(80, "x"), off(85, "x"))
        assertEquals(AppDay(15 * min, 2), u.apps["x"])
        assertEquals(15 * min, u.total)
    }

    @Test fun changingScreensInsideTheAppIsOneOpen() {
        val u = of(on(0, "x"), off(5, "x"), on(5, "x", "b"), stop(6, "x"), off(10, "x", "b"))
        assertEquals(AppDay(10 * min, 1), u.apps["x"])
    }

    @Test fun recreatedScreenKeepsCounting() {
        assertEquals(10 * min, of(on(0, "x"), off(2, "x"), on(2, "x"), stop(3, "x"), off(10, "x")).total)
    }

    @Test fun crashWithoutPauseEndsOnStop() {
        assertEquals(4 * min, of(on(0, "x"), stop(4, "x"), on(9, "y"), off(10, "y")).apps["x"]!!.millis)
    }

    @Test fun splitScreenCountsOnceForThePhone() {
        val u = of(on(0, "x"), on(5, "y"), off(20, "x"), off(30, "y"))
        assertEquals(20 * min, u.apps["x"]!!.millis)
        assertEquals(25 * min, u.apps["y"]!!.millis)
        assertEquals(30 * min, u.total)
    }

    @Test fun screenOffShutdownAndLostPower() {
        assertEquals(3 * min, of(on(0, "x"), UsageEvent(Moment.ScreenOff, at(3)), off(4, "x")).total)
        assertEquals(3 * min, of(on(0, "x"), UsageEvent(Moment.Shutdown, at(3)), UsageEvent(Moment.Startup, at(9))).total)
        assertEquals(0L, of(on(0, "x"), UsageEvent(Moment.Startup, at(500))).total)
    }

    @Test fun openAppCountsUntilNowAndSplitsAtMidnight() {
        assertEquals(7 * min, of(on(3, "x"), until = 10).total)
        val night = arrayOf(on(1430, "x"), off(1450, "x"))
        assertEquals(10 * min, of(*night, until = 1500).total)
        assertEquals(10 * min, of(*night, until = 1500, on = day.plusDays(1)).total)
    }

    @Test fun nightHoursAndUnlocks() {
        val u = of(on(290, "x"), off(310, "x"), on(1370, "x"), off(1390, "x"), UsageEvent(Moment.Unlocked, at(400)))
        assertEquals(20 * min, u.night)
        assertEquals(1, u.unlocks)
        val hours = Usage.hours(day, Usage.read(listOf(on(50, "x"), off(65, "x")), at(100)), zone, null)
        assertEquals(listOf(10 * min, 5 * min, 0L), hours.take(3))
    }

    @Test fun savedDayComesBackAndDamageIsIgnored() {
        val u = DayUsage(9, 2, 1, mapOf("a.b" to AppDay(5, 1), "c" to AppDay(4, 0)))
        assertEquals(7L to u, Usage.decode(Usage.encode(7, u)))
        assertNull(Usage.decode("7|9;2"))
        assertNull(Usage.decode(""))
    }

    @Test fun firstLastAndLongestBreak() {
        val u = of(on(20, "x"), off(30, "x"), on(420, "x"), off(430, "x"), on(1300, "x"), off(1310, "x"))
        assertEquals(420, u.first)
        assertEquals(1309, u.last)
        assertEquals(870 * min, u.away)
        val today = Usage.day(day, Usage.read(listOf(on(420, "x"), off(430, "x")), at(600)), zone, at(600))
        assertEquals(420 * min, today.away)
        assertNull(of().first)
    }

    @Test fun notificationsCountEvenWithoutUse() {
        val u = of(UsageEvent(Moment.Notified, at(5), "x"), UsageEvent(Moment.Notified, at(6), "x"), on(7, "y"), off(8, "y"))
        assertEquals(AppDay(0, 0, 2), u.apps["x"])
        assertEquals(2, u.notices)
        assertEquals(1 * min, u.total)
    }

    @Test fun dayInTheOldFormatStillReads() {
        assertEquals(DayUsage(9, 2, 1, mapOf("x" to AppDay(5, 1))), Usage.decode("7|9;2;1|x=5;1")!!.second)
        val full = DayUsage(9, 2, 1, mapOf("x" to AppDay(5, 1, 3)), 420, null, 60, 3)
        assertEquals(full, Usage.decode(Usage.encode(7, full))!!.second)
    }

    @Test fun weeklyGoal() {
        val goal = Goal(20, 100 * min, 86)
        assertEquals(560 * min, goal.weekly)
        val full = data(*(86L..100L).map { it to 70L }.toTypedArray())
        assertEquals(100L, goal.week(100))
        assertEquals(99L - 6, goal.week(99))
        assertEquals(70 * min, goal.used(full))
        assertEquals(490 * min, goal.lastWeek(full))
        assertNull(goal.lastWeek(data(100L to 5, 98L to 5)))
        assertNull(goal.copy(start = 95).lastWeek(full))
    }

    private fun data(vararg days: Pair<Long, Long>) = UsageData(100, days.associate { (d, m) ->
        d to DayUsage(m * min, 0, 0, mapOf("x" to AppDay(m * min, 1)))
    }) { emptyList() }

    @Test fun averageLeavesTodayOutUnlessAlone() {
        assertEquals(30 * min, data(100L to 5, 99L to 20, 98L to 40).average("x", 7))
        assertEquals(5 * min, data(100L to 5).average(ALL, 7))
        assertEquals(0L, data(100L to 5, 99L to 20).average("other", 7))
    }

    @Test fun changeNeedsBothFullPeriods() {
        val full = (87L..100L).map { it to if (it <= 93) 100L else 80L }.toTypedArray()
        assertEquals(-0.2, data(*full).change("x", 7)!!, 0.001)
        assertNull(data(*full.drop(1).toTypedArray()).change("x", 7))
        assertNull(data(100L to 5).change("x", 7))
    }
}
