package dev.libredirect.mobile.settings

import dev.libredirect.mobile.core.url.UrlValidation
import java.net.URI
import java.net.URISyntaxException

internal const val MAX_START_PINS = 12
private const val MAX_PORT = 65535

val DEFAULT_START_PINS =
    listOf(
        "https://www.youtube.com/",
        "https://www.reddit.com/",
        "https://github.com/",
        "https://www.wikipedia.org/",
        "https://x.com/",
        "https://medium.com/",
        "https://www.twitch.tv/",
        "https://maps.google.com/",
    )

/** Accept a bare host in the editor. Keep the original path/query for normal routing on tap. */
internal fun normalizedStartPin(value: String): String? {
    val input = value.trim()
    val url = if ("://" in input) input else "https://$input"
    if (url.length > UrlValidation.MAX_INPUT_LENGTH || !UrlValidation.isAllowedTargetUrl(url)) return null
    return try {
        val uri = URI(url)
        url.takeIf { uri.rawUserInfo == null && uri.port <= MAX_PORT }
    } catch (_: URISyntaxException) {
        null
    }
}
