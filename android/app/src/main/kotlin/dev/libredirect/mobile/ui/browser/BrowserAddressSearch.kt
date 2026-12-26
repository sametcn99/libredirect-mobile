package dev.libredirect.mobile.ui.browser

import dev.libredirect.mobile.core.manifest.Manifest
import dev.libredirect.mobile.core.routing.RouteMatcher
import dev.libredirect.mobile.settings.DEFAULT_START_PINS
import dev.libredirect.mobile.ui.ServiceUiState

private const val PER_SECTION_LIMIT = 5
private const val MAX_PAGES = 8
private const val MAX_SERVICES = 2
private const val MIN_SUBSTRING = 2
private val whitespace = Regex("\\s+")

internal data class AddressMatches(
    val tabs: List<BrowserTab>,
    val bookmarks: List<BrowserBookmark>,
    val history: List<BrowserHistoryItem>,
)

internal enum class SuggestionSource { TAB, BOOKMARK, HISTORY }

internal data class PageSuggestion(
    val title: String,
    val url: String,
    val source: SuggestionSource,
    val tabId: String? = null,
    val alternate: String? = null,
)

internal data class ServiceSuggestion(val service: ServiceUiState, val host: String?)

private enum class Match { EXACT, PREFIX, WORD, CONTAINS, NONE }

private fun String.folded() = lowercase().replace("i\u0307", "i").replace('ı', 'i')

private fun String.withoutScheme() =
    removePrefix("https://").removePrefix("http://").removePrefix("//").removePrefix("www.")

private class Query(input: String) {
    val value = input.trim().folded().withoutScheme()
    private val words = value.split(whitespace)

    fun rank(vararg fields: String): Match {
        if (value.isEmpty()) return Match.PREFIX
        val labels = fields.map { it.folded().withoutScheme() }
        return when {
            value in labels -> Match.EXACT
            labels.any { it.startsWith(value) } -> Match.PREFIX
            labels.any { it.contains(" $value") } -> Match.WORD
            value.length >= MIN_SUBSTRING && words.all { word -> labels.any { word in it } } -> Match.CONTAINS
            else -> Match.NONE
        }
    }
}

private inline fun <T> List<T>.ranked(crossinline match: (T) -> Match): List<T> =
    mapNotNull { item -> match(item).takeUnless { it == Match.NONE }?.let { it to item } }
        .sortedBy { it.first }
        .map { it.second }

/** Only local data from the active profile. A disabled history limit also excludes old entries. */
internal fun BrowserUiState.addressMatches(input: String, historyLimit: Int = Int.MAX_VALUE): AddressMatches {
    val query = Query(input)
    val isPrivate = activeTab?.isIncognito == true
    val matchingTabs =
        tabs.filter { it.isIncognito == isPrivate && it.id != activeTabId && !it.isStartPage }
            .sortedByDescending { it.lastActiveAt }
            .ranked { query.rank(it.title, it.url, it.routeSourceUrl.orEmpty()) }
            .take(PER_SECTION_LIMIT)
    if (isPrivate) return AddressMatches(matchingTabs, emptyList(), emptyList())

    val matchingBookmarks =
        bookmarks.sortedByDescending { it.createdAtEpochMillis }
            .ranked { query.rank(it.title, it.url, it.openUrl) }
            .take(PER_SECTION_LIMIT)
    val matchingHistory =
        history.take(historyLimit.coerceAtLeast(0))
            .sortedByDescending { it.visitedAtEpochMillis }
            .distinctBy { it.url }
            .ranked { query.rank(it.title, it.url) }
            .take(PER_SECTION_LIMIT)
    return AddressMatches(matchingTabs, matchingBookmarks, matchingHistory)
}

/** Prefer switching to an existing tab over opening the same destination again. */
internal fun AddressMatches.pages(input: String): List<PageSuggestion> {
    val query = Query(input)
    val candidates =
        tabs.map { PageSuggestion(it.title, it.url, SuggestionSource.TAB, it.id, it.routeSourceUrl) } +
            bookmarks.map { PageSuggestion(it.title, it.openUrl, SuggestionSource.BOOKMARK, alternate = it.url) } +
            history.map { PageSuggestion(it.title, it.url, SuggestionSource.HISTORY) }
    val seen = mutableSetOf<String>()
    return candidates
        .filter { page ->
            val urls = listOfNotNull(page.url, page.alternate)
            val unique = urls.none { it in seen }
            seen.addAll(urls)
            unique
        }.ranked { query.rank(it.title, it.url, it.alternate.orEmpty()) }
        .take(MAX_PAGES)
}

/** Built once when the routing manifest changes. Pattern-only services can use a known start-page URL. */
internal class AddressServices(manifest: Manifest? = null) {
    private val matcher = manifest?.let(::RouteMatcher)
    private val shortcuts =
        DEFAULT_START_PINS.mapNotNull { url ->
            val host = addressInput(url).host ?: return@mapNotNull null
            matcher?.match(host)?.let { it.id to host }
        }.toMap()

    fun match(input: AddressInput, services: List<ServiceUiState>): List<ServiceSuggestion> {
        val query = Query(input.value)
        return when {
            query.value.isBlank() || input.kind == AddressKind.INVALID -> emptyList()
            input.host != null -> listOfNotNull(exactService(input.host, services))
            else -> {
                val matches = services.mapNotNull { suggestion(query, it) }.sortedBy { it.first }
                val best = matches.firstOrNull()?.first
                matches.takeWhile { it.first == best }.take(MAX_SERVICES).map { it.second }
            }
        }
    }

    private fun exactService(host: String, services: List<ServiceUiState>): ServiceSuggestion? {
        val routeId = matcher?.match(host)?.id
        val service = services.firstOrNull { it.routeId == routeId } ?: services.firstOrNull { host in it.hosts }
        return service?.let { ServiceSuggestion(it, host) }
    }

    private fun suggestion(query: Query, service: ServiceUiState): Pair<Match, ServiceSuggestion>? {
        val name = query.rank(service.name, service.routeId)
        val frontend = service.frontends.minOfOrNull { query.rank(it.name) } ?: Match.NONE
        val shortcut = shortcuts[service.routeId]
        val hosts = service.hosts + listOfNotNull(shortcut)
        val host =
            hosts.asSequence()
                .map { it to query.rank(it) }
                .filter { it.second <= Match.PREFIX }
                .minWithOrNull(compareBy({ it.second }, { it.first.startsWith("www.") }))
        val hostRank = host?.second ?: Match.NONE
        val rank = minOf(name, frontend, hostRank)
        if (rank == Match.NONE) return null
        val target = if (hostRank == rank) host?.first else shortcut ?: service.sampleHost
        return rank to ServiceSuggestion(service, target)
    }
}

/** Swipe order is creation order, so selecting a tab never reshuffles the next gesture. */
internal fun BrowserUiState.adjacentTabId(next: Boolean): String? {
    val profileTabs = tabs.filter { !it.isDeferred && it.isIncognito == activeTab?.isIncognito }
    val index = profileTabs.indexOfFirst { it.id == activeTabId }
    if (index < 0 || profileTabs.size < 2) return null
    val step = if (next) 1 else -1
    return profileTabs[(index + step + profileTabs.size) % profileTabs.size].id
}
