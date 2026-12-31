package com.screenless

import org.junit.Assert.assertEquals
import org.junit.Test

class LimitTest {
    private val v = LimitRules.change(emptyList(), 30, 100)

    @Test fun diminuirValeHoje() =
        assertEquals(15, Schedule.at(LimitRules.change(v, 15, 100), 100)?.start)

    @Test fun aumentarValeAmanha() {
        val more = LimitRules.change(v, 60, 100)
        assertEquals(30, Schedule.at(more, 100)?.start)
        assertEquals(60, Schedule.at(more, 101)?.start)
    }

    @Test fun apagarValeAmanha() =
        assertEquals(30, Schedule.at(LimitRules.change(v, null, 100), 100)?.start)
}
