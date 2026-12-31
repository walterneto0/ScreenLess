package com.screenless

/** "clips" is the internal name for Reels; "reel_viewer" is stories, which stay available. Version 460.0.0.45.74. */
val InstagramReels = ShortVideo(
    listOf("com.instagram.android"), R.string.instagram_reels,
    Target.Player("com.instagram.android:id/clips_viewer_view_pager")
)
