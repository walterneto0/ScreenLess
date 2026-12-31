package com.screenless

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortVideoTest {
    @Test fun neverTurnedOnDoesNotBlock() = assertFalse(ShortRules.blocked(0, 100))
    @Test fun turnedOnAlwaysBlocks() = assertTrue(ShortRules.blocked(ShortRules.ON, 100_000))

    @Test fun turningOffAppliesTomorrow() {
        val off = ShortRules.turnOff(ShortRules.ON, 100)
        assertTrue(ShortRules.blocked(off, 100))
        assertFalse(ShortRules.blocked(off, 101))
    }

    @Test fun turningOffTwiceKeepsTheDay() {
        val off = ShortRules.turnOff(ShortRules.ON, 100)
        assertEquals(101, ShortRules.turnOff(off, 100))
        assertEquals(0, ShortRules.turnOff(0, 100))
    }

    @Test fun shortVideoAddresses() {
        listOf("m.youtube.com/shorts/3G8ASCgxs", "https://www.youtube.com/shorts", "youtube.com/shorts/a?x=1",
            "instagram.com/reels/", "instagram.com/reel/abc/", "instagram.com/someone/reel/abc",
            "m.facebook.com/reel/123", "facebook.com/share/r/abc", "snapchat.com/spotlight/x",
            "tiktok.com", "vm.tiktok.com/abc", "www.tiktok.com/@a/video/1", "kwai.com/@a"
        ).forEach { assertTrue(it, ShortUrls.matches(it)) }
    }

    @Test fun otherAddressesStayFree() {
        listOf("", "youtube.com", "m.youtube.com/watch?v=abc", "youtube.com/results?search_query=/shorts/",
            "instagram.com", "instagram.com/direct/inbox/", "instagram.com/p/abc/", "instagram.com/reelsfan",
            "facebook.com/groups/1", "nottiktok.com", "google.com/search?q=tiktok.com", "tiktok.com.example.org",
            "tiktok.com videos", "example.com/shorts/"
        ).forEach { assertFalse(it, ShortUrls.matches(it)) }
    }

    @Test fun onlyKnownApps() {
        assertEquals(TikTok, ShortVideos.of("com.ss.android.ugc.trill"))
        assertEquals(YouTubeShorts, ShortVideos.of("com.google.android.youtube"))
        assertEquals(null, ShortVideos.of("com.other"))
    }
}
