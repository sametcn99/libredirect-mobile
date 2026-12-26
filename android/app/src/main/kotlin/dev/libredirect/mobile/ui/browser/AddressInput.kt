package dev.libredirect.mobile.ui.browser

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

internal enum class AddressKind { WEB, SEARCH, INVALID }

internal data class AddressInput(
    val value: String,
    val kind: AddressKind,
    val host: String? = null,
) {
    fun target(engine: SearchEngine): String? =
        when (kind) {
            AddressKind.WEB -> value
            AddressKind.SEARCH -> engine.buildSearchUrl(value)
            AddressKind.INVALID -> null
        }
}

private val webPrefix = Regex("^https?://", RegexOption.IGNORE_CASE)
private val unsupportedPrefix =
    Regex("^(?:[a-z][a-z0-9+.-]*://|javascript:|data:|file:|intent:)", RegexOption.IGNORE_CASE)
private val domainLabel = Regex("[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?")
private val topLevelDomain = Regex("[a-z]{2,63}|xn--[a-z0-9-]+")
private val ipv4 = Regex("(?:[0-9]{1,3}\\.){3}[0-9]{1,3}")
private const val MAX_OCTET = 255

/** Only user submissions use this heuristic. Do not reinterpret a link supplied by a web page. */
internal fun addressInput(raw: String): AddressInput {
    val text = raw.trim()
    val explicit = webPrefix.containsMatchIn(text)
    val relative = text.startsWith("//")
    val candidate =
        when {
            explicit -> text
            relative -> "https:$text"
            else -> "https://$text"
        }
    val authority = candidate.substringAfter("://").substringBefore('/').substringBefore('?').substringBefore('#')
    val url = candidate.toHttpUrlOrNull()
    val kind = classify(text, explicit || relative, authority, url)
    if (kind != AddressKind.WEB || url == null) return AddressInput(text, kind)

    // Preserve the original path and query, including percent escapes and '+'.
    val suffix = candidate.substringAfter("://").drop(authority.length)
    val origin = url.scheme + "://" + url.toString().substringAfter("://").substringBefore('/')
    return AddressInput(origin + suffix.replace(" ", "%20"), kind, url.host)
}

private fun classify(text: String, explicit: Boolean, authority: String, url: HttpUrl?): AddressKind {
    val fallback = if (explicit) AddressKind.INVALID else AddressKind.SEARCH
    return when {
        text.isEmpty() -> AddressKind.INVALID
        !explicit && unsupportedPrefix.containsMatchIn(text) -> AddressKind.INVALID
        authority.contains('@') && ':' in authority.substringBefore('@') -> AddressKind.INVALID
        url == null || !validAuthority(authority) -> fallback
        explicit || isAddressHost(url.host) -> AddressKind.WEB
        else -> AddressKind.SEARCH
    }
}

private fun validAuthority(value: String): Boolean =
    value.isNotEmpty() && !value.endsWith(':') && value.none { it == '@' || it == '\\' || it.isWhitespace() }

private fun isAddressHost(host: String): Boolean {
    val name = host.removeSuffix(".")
    return when {
        name == "localhost" || ':' in name -> true
        ipv4.matches(name) -> name.split('.').all { it.toInt() <= MAX_OCTET }
        else ->
            '.' in name && topLevelDomain.matches(name.substringAfterLast('.')) &&
                name.split('.').all(domainLabel::matches)
    }
}
