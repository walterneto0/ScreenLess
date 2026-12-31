package com.screenless

/** "clips" é o nome interno dos Reels; "reel_viewer" são os stories, que continuam livres. Versão 460.0.0.45.74. */
val InstagramReels = ShortVideo(
    listOf("com.instagram.android"), "Reels do Instagram",
    Target.Player("com.instagram.android:id/clips_viewer_view_pager")
)
