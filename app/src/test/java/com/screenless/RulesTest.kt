package com.screenless

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RulesTest {
    private val start = Now(wall = 1_000_000, elapsed = 5_000, boot = 1)
    private val block = Rules.newBlock("app", start)
    private fun after(ms: Long) = Now(start.wall + ms, start.elapsed + ms, 1)

    private fun reason(
        app: AppRules, now: Now = start, general: List<Version> = emptyList(), generalUnlock: Block? = null,
        today: Long = 100, minute: Int = 23 * 60, exempt: Boolean = false
    ) = Rules.reason(app, general, generalUnlock, now, today, minute) { exempt }

    private val blocked = AppRules("app", block)
    private val night = listOf(Version(0, Window(22 * 60, 6 * 60)))

    @Test fun blocksUntilTheEnd() = assertEquals(Reason(1, listOf("app")), reason(blocked, after(Rules.DAY - 1)))
    @Test fun freesAtTheEnd() = assertNull(reason(blocked, after(Rules.DAY)))
    @Test fun noBlockIsFree() = assertNull(reason(AppRules("app")))
    @Test fun changingTheClockDoesNotFree() =
        assertNotNull(reason(blocked, start.copy(wall = start.wall + 2 * Rules.DAY)))
    @Test fun usesSystemTimeAfterReboot() =
        assertEquals(Rules.DAY - 1000, Rules.remaining(block, Now(start.wall + 1000, 10, 2)))
    @Test fun protectsDeviceAdmin() = assertTrue(Rules.isAdminScreen("x.DeviceAdminAdd", true, true))

    @Test fun unlocksForFiveMinutes() {
        val unlock = Rules.newUnlock("app", start)
        assertNull(reason(blocked.copy(unlock = unlock), after(Rules.UNLOCK_TIME - 1)))
        assertNotNull(reason(blocked.copy(unlock = unlock), after(Rules.UNLOCK_TIME)))
    }
    @Test fun twoUnlocksUntil6am() {
        val window = Rules.newQuotaWindow(start, java.util.TimeZone.getTimeZone("UTC"))
        assertEquals(6 * 60 * 60 * 1000L, window.endWall)
        assertEquals(0, Rules.unlocksLeft(2, window, start))
        assertEquals(2, Rules.unlocksLeft(2, window, after(6 * 60 * 60 * 1000L)))
    }

    @Test fun appScheduleAndLimit() {
        assertEquals(Reason(420, listOf("app")), reason(AppRules("app", schedule = night)))
        assertEquals(Reason(90, listOf("app")), reason(AppRules("app", limitLeft = 90)))
    }
    @Test fun wholePhoneBlocksAllButExempt() {
        assertEquals(Reason(420, listOf(ALL)), reason(AppRules("app"), general = night))
        assertNull(reason(AppRules("app"), general = night, exempt = true))
    }
    @Test fun exemptAppKeepsItsOwnRules() =
        assertEquals(listOf("app"), reason(blocked, general = night, exempt = true)?.keys)
    @Test fun passwordMustUnlockEveryReason() {
        assertEquals(Reason(1440, listOf("app", ALL)), reason(blocked, general = night))
        val unlock = Rules.newUnlock(ALL, start)
        assertNull(reason(AppRules("app"), general = night, generalUnlock = unlock))
        assertEquals(listOf("app"), reason(blocked, general = night, generalUnlock = unlock)?.keys)
    }
    @Test fun removedAppLeavesOnlyTheNextBlock() {
        val app = AppRules("app", freeFrom = 101)
        assertNotNull(reason(app, general = night, today = 101, minute = 60))
        assertNull(reason(app, general = night, today = 101))
    }
    @Test fun newScheduleDoesNotShortenYesterdaysBlock() {
        val changed = night + Version(101, Window(0, 5 * 60))
        assertEquals(Reason(300, listOf(ALL)),
            reason(AppRules("app", freeFrom = 101), general = changed, today = 101, minute = 60))
    }
}
