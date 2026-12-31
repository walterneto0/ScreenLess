package com.screenless

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleTest {
    private val night = Window(22 * 60, 6 * 60)
    private val v = Schedule.change(emptyList(), night, 100, NOON)

    @Test fun crossesMidnight() {
        assertEquals(listOf(Occurrence(99, 300)), Schedule.active(v, 100, 60))
        assertEquals(listOf(Occurrence(100, 480)), Schedule.active(v, 100, 22 * 60))
        assertTrue(Schedule.active(v, 100, 6 * 60).isEmpty())
    }

    @Test fun changeAppliesTomorrow() {
        val changed = Schedule.change(v, Window(23 * 60, 6 * 60), 100, NOON)
        assertEquals(night, Schedule.at(changed, 100))
        assertEquals(listOf(Occurrence(100, 300)), Schedule.active(changed, 101, 60))
        assertTrue(Schedule.active(changed, 101, 22 * 60).isEmpty())
    }

    @Test fun deletingAppliesTomorrow() =
        assertEquals(night, Schedule.at(Schedule.change(v, null, 100, NOON), 100))

    @Test fun savesAndLoads() = assertEquals(v, Schedule.decode(Schedule.encode(v)))

    @Test fun recreatingDoesNotEndRunningBlock() {
        val deleted = Schedule.change(v, null, 100, 23 * 60 + 50)
        val again = Schedule.change(deleted, Window(13 * 60, 14 * 60), 101, 1)
        assertEquals(listOf(Occurrence(100, 359)), Schedule.active(again, 101, 1))
        assertEquals(listOf(Occurrence(101, 60)), Schedule.active(again, 101, 13 * 60))
    }

    @Test fun recreatingAfterTheEndAppliesNow() {
        val deleted = Schedule.change(v, null, 100, NOON)
        val again = Schedule.change(deleted, Window(22 * 60, 14 * 60), 101, NOON)
        assertEquals(listOf(Occurrence(100, 120)), Schedule.active(again, 101, NOON))
    }

    @Test fun removingAppDoesNotAffectRunningBlock() {
        val deleted = Schedule.change(v, null, 100, NOON)
        assertEquals(101, Schedule.startDay(v, 100, NOON))
        assertEquals(101, Schedule.startDay(deleted, 101, 1))
        assertEquals(100, Schedule.startDay(deleted, 101, NOON))
    }

    private companion object { const val NOON = 12 * 60 }
}
