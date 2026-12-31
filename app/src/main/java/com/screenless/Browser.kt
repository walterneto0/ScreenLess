package com.screenless

/** Só o Chrome foi conferido. A URL é lida para decidir e descartada: não é gravada nem enviada. */
val Browser = ShortVideo(
    listOf("com.android.chrome"), "Vídeos curtos no Chrome", Target.Address("com.android.chrome:id/url_bar")
)

/** Endereços de vídeos curtos em redes sociais. O resto de cada site continua livre. */
object ShortUrls {
    private val WHOLE_SITE = listOf("tiktok.com", "kwai.com", "kwai-video.com", "kw.ai")
    private val PATHS = mapOf(
        "youtube.com" to Regex("/shorts(/.*)?"),
        "instagram.com" to Regex("/(reels?(/.*)?|[^/]+/reel/.+)"),
        "facebook.com" to Regex("/(reels?(/.*)?|share/r/.+|[^/]+/reels?/.+)"),
        "snapchat.com" to Regex("/(@[^/]+/)?spotlight(/.*)?")
    )

    private fun belongs(host: String, site: String) = host == site || host.endsWith(".$site")

    /** Aceita a URL como a barra mostra: sem "https://" e às vezes sem "www.". */
    fun matches(address: String): Boolean {
        val url = address.trim().substringAfter("://")
        if (url.any { it.isWhitespace() }) return false
        val host = url.takeWhile { it !in "/?#" }.substringBefore(":").lowercase()
        if (WHOLE_SITE.any { belongs(host, it) }) return true
        val path = url.drop(url.takeWhile { it !in "/?#" }.length).takeWhile { it !in "?#" }.lowercase()
        return PATHS.any { (site, regex) -> belongs(host, site) && regex.matches(path) }
    }
}
