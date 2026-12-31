package com.screenless

/** Verified on version 21.51.370: exists only in the Shorts player, not on the home screen. */
val YouTubeShorts = ShortVideo(
    listOf("com.google.android.youtube"), R.string.youtube_shorts,
    Target.Player("com.google.android.youtube:id/reel_watch_fragment_root")
)
