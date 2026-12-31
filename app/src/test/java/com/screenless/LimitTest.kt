package com.screenless

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

class LimitTest {
    private val v = LimitRules.change(emptyList(), 30, 100)

    @Test fun loweringAppliesToday() =
        assertEquals(15, Schedule.at(LimitRules.change(v, 15, 100), 100)?.start)

    @Test fun raisingAppliesTomorrow() {
        val more = LimitRules.change(v, 60, 100)
        assertEquals(30, Schedule.at(more, 100)?.start)
        assertEquals(60, Schedule.at(more, 101)?.start)
    }

    @Test fun deletingAppliesTomorrow() =
        assertEquals(30, Schedule.at(LimitRules.change(v, null, 100), 100)?.start)

    @Test fun cycleChangesOnlyWhenUsageResets() {
        val utc = TimeZone.getTimeZone("UTC")
        val hour = 60 * 60 * 1000L
        fun day(h: Long) = Rules.cycleDay(Rules.newQuotaWindow(Now(h * hour, 0, 1), utc), utc)
        assertEquals(10L, day(10 * 24 + 23))
        assertEquals(10L, day(11 * 24 + 5))
        assertEquals(11L, day(11 * 24 + 6))
    }
}
