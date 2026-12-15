package dev.libredirect.mobile.ui.browser

private const val PER_SECTION_LIMIT = 5

internal data class AddressMatches(
    val tabs: List<BrowserTab>,
    val bookmarks: List<BrowserBookmark>,
    val history: List<BrowserHistoryItem>,
)

/** Local matches only. Never advertise a private tab in a normal window or vice versa. */
internal fun BrowserUiState.addressMatches(input: String): AddressMatches {
    val query = input.trim()
    val isPrivate = activeTab?.isIncognito == true

    fun matches(
        title: String,
        url: String,
    ): Boolean = title.contains(query, ignoreCase = true) || url.contains(query, ignoreCase = true)

    val matchingTabs =
        tabs
            .asSequence()
            .filter { it.isIncognito == isPrivate && it.id != activeTabId && !it.isStartPage }
            .filter { matches(it.title, it.url) || it.routeSourceUrl?.contains(query, ignoreCase = true) == true }
            .sortedByDescending { it.lastActiveAt }
            .take(PER_SECTION_LIMIT)
            .toList()

    if (isPrivate) return AddressMatches(matchingTabs, emptyList(), emptyList())

    val matchingBookmarks =
        bookmarks
            .asSequence()
            .filter { matches(it.title, it.url) || it.openUrl.contains(query, ignoreCase = true) }
            .take(PER_SECTION_LIMIT)
            .toList()
    val matchingHistory =
        history
            .asSequence()
            .filter { matches(it.title, it.url) }
            .distinctBy { it.url }
            .take(PER_SECTION_LIMIT)
            .toList()
    return AddressMatches(matchingTabs, matchingBookmarks, matchingHistory)
}

/** Swipe order is creation order, so selecting a tab never reshuffles the next gesture. */
internal fun BrowserUiState.adjacentTabId(next: Boolean): String? {
    val profileTabs = tabs.filter { !it.isDeferred && it.isIncognito == activeTab?.isIncognito }
    val index = profileTabs.indexOfFirst { it.id == activeTabId }
    if (index < 0 || profileTabs.size < 2) return null
    val step = if (next) 1 else -1
    return profileTabs[(index + step + profileTabs.size) % profileTabs.size].id
}
