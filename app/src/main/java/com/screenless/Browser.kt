package com.screenless

/** Only Chrome was verified. The URL is read to decide and then discarded: never stored or sent. */
val Browser = ShortVideo(
    listOf("com.android.chrome"), R.string.chrome_videos, Target.Address("com.android.chrome:id/url_bar")
)

/** Short-video addresses on social networks. The rest of each site stays available. */
object ShortUrls {
    private val WHOLE_SITE = listOf("tiktok.com", "kwai.com", "kwai-video.com", "kw.ai")
    private val PATHS = mapOf(
        "youtube.com" to Regex("/shorts(/.*)?"),
        "instagram.com" to Regex("/(reels?(/.*)?|[^/]+/reel/.+)"),
        "facebook.com" to Regex("/(reels?(/.*)?|share/r/.+|[^/]+/reels?/.+)"),
        "snapchat.com" to Regex("/(@[^/]+/)?spotlight(/.*)?")
    )

    private fun belongs(host: String, site: String) = host == site || host.endsWith(".$site")

    /** Accepts the URL as the address bar shows it: without "https://" and sometimes without "www.". */
    fun matches(address: String): Boolean {
        val url = address.trim().substringAfter("://")
        if (url.any { it.isWhitespace() }) return false
        val host = url.takeWhile { it !in "/?#" }.substringBefore(":").lowercase()
        if (WHOLE_SITE.any { belongs(host, it) }) return true
        val path = url.drop(url.takeWhile { it !in "/?#" }.length).takeWhile { it !in "?#" }.lowercase()
        return PATHS.any { (site, regex) -> belongs(host, site) && regex.matches(path) }
    }
}
