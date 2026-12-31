package com.screenless

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScheduleTest {
    private val night = Window(22 * 60, 6 * 60)
    private val v = Schedule.change(emptyList(), night, 100)

    @Test fun atravessaMeiaNoite() {
        assertEquals(Occurrence(99, 300), Schedule.active(v, 100, 60))
        assertEquals(Occurrence(100, 480), Schedule.active(v, 100, 22 * 60))
        assertNull(Schedule.active(v, 100, 6 * 60))
    }

    @Test fun mudancaSoValeAmanha() {
        val changed = Schedule.change(v, Window(23 * 60, 6 * 60), 100)
        assertEquals(night, Schedule.at(changed, 100))
        assertEquals(Occurrence(100, 300), Schedule.active(changed, 101, 60))
        assertNull(Schedule.active(changed, 101, 22 * 60))
    }

    @Test fun apagarSoValeAmanha() =
        assertEquals(night, Schedule.at(Schedule.change(v, null, 100), 100))

    @Test fun salvaELe() = assertEquals(v, Schedule.decode(Schedule.encode(v)))
}
