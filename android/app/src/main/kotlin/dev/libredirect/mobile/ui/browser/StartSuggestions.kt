package dev.libredirect.mobile.ui.browser

import dev.libredirect.mobile.core.url.UrlParser
import dev.libredirect.mobile.core.url.UrlValidation

internal const val START_LINK_LIMIT = 4
private const val RECENT_TAB_LIMIT = 2

internal fun BrowserUiState.resumeTabs(): List<BrowserTab> {
    if (activeTab?.isIncognito != false) return emptyList()
    return tabs
        .asSequence()
        .filterNot { it.isIncognito || it.isStartPage || it.isDeferred || it.id == activeTabId }
        .sortedByDescending { it.lastActiveAt.takeIf { time -> time > 0 } ?: it.createdAt }
        .take(RECENT_TAB_LIMIT)
        .toList()
}

/** History stores a single entry per URL, newest first. Rank by distinct pages per host. */
internal fun frequentSites(history: List<BrowserHistoryItem>): List<BrowserHistoryItem> =
    history
        .groupBy { item ->
            UrlParser
                .parse(item.url)
                ?.takeIf { it.scheme in UrlValidation.ALLOWED_INPUT_SCHEMES }
                ?.host
                ?.removePrefix("www.")
        }.filter { (host, pages) -> host != null && pages.size > 1 }
        .values
        .sortedByDescending { it.size }
        .take(START_LINK_LIMIT)
        .map { it.first() }
