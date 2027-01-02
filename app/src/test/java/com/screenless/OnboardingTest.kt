package com.screenless

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingTest {
    private val none = Missing(false, false, false, false, false, false, false, false, false)
    private val all = Missing(true, true, true, true, true, true, true, false, false)

    @Test fun asksOneAtATimeUntilNothingIsMissing() {
        assertEquals(Progress(Grant.Notices, 1, 7), Onboarding.next(all, popup = true))
        assertEquals(Progress(Grant.Battery, 2, 7), Onboarding.next(all.copy(notices = false), popup = true))
        assertNull(Onboarding.next(none, popup = true))
    }

    @Test fun whatHoldsBackUninstallingComesLast() {
        val last = Grant.entries.takeLast(2)
        assertEquals(listOf(Grant.Accessibility, Grant.Admin), last)
        assertEquals(Progress(Grant.Restart, 5, 7), Onboarding.next(all.copy(notices = false, battery = false, usage = false, popup = false), true))
    }

    @Test fun countsOnlyWhatThisPhoneHas() =
        assertEquals(Progress(Grant.Admin, 6, 6), Onboarding.next(none.copy(admin = true), popup = false))

    @Test fun somethingLostIsAskedAgain() =
        assertEquals(Grant.Usage, Onboarding.next(none.copy(usage = true, admin = true), false)?.grant)

    @Test fun androidHoldsBackOnlyAppsFromAFile() {
        assertEquals(listOf(Grant.Usage, Grant.Accessibility, Grant.Admin), Grant.entries.filter { Restricted.holds(it, 35, true) })
        assertEquals(listOf(Grant.Accessibility), Grant.entries.filter { Restricted.holds(it, 34, true) })
        assertTrue(Grant.entries.none { Restricted.holds(it, 32, true) || Restricted.holds(it, 37, false) })
    }

    private val home = Wifi(1, open = false)
    private fun step(wifi: Wifi? = home, trust: Trust? = Trust(1, true), developer: Boolean = true, security: Boolean = false, wireless: Boolean = true) =
        Restart.step(true, true, wifi, trust, developer, security, wireless)

    @Test fun restartGoesInOrder() {
        assertEquals(RestartStep.Why, Restart.step(false, false, null, null, false, true, false))
        assertEquals(RestartStep.How, Restart.step(true, false, null, null, false, true, false))
        assertEquals(RestartStep.Connect, step(wifi = null))
        assertEquals(RestartStep.Ask, step(trust = null))
        assertEquals(RestartStep.Developer, step(developer = false, security = true, wireless = false))
        assertEquals(RestartStep.Security, step(security = true, wireless = false))
        assertEquals(RestartStep.Wireless, step(wireless = false))
        assertEquals(RestartStep.Pair, step())
    }

    @Test fun neverOnAPublicWifi() {
        assertEquals(RestartStep.Open, step(wifi = Wifi(1, open = true)))
        assertEquals(RestartStep.Public, step(trust = Trust(1, false)))
        assertFalse(Restart.safe(Wifi(1, open = true), Trust(1, true)))
        assertFalse(Restart.safe(home, Trust(1, false)))
        assertFalse(Restart.safe(home, null))
        assertFalse(Restart.safe(null, Trust(1, true)))
        assertTrue(Restart.safe(home, Trust(1, true)))
    }

    @Test fun anotherWifiIsAskedAbout() {
        assertEquals(RestartStep.Ask, step(wifi = Wifi(2, open = false)))
        assertFalse(Restart.safe(Wifi(2, open = false), Trust(1, true)))
    }
}
