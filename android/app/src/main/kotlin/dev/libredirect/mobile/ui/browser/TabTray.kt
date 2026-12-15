package dev.libredirect.mobile.ui.browser

internal enum class TabOrder { RECENT, OPENED, GROUP }

/** Filtering and bulk actions use the same profile boundary, even when browsing an inactive profile. */
internal class TabTray(
    tabs: List<BrowserTab>,
    incognito: Boolean,
) {
    val profile = tabs.filter { it.isIncognito == incognito }
    val groups = profile.mapNotNull { it.group }.distinct().sortedWith(String.CASE_INSENSITIVE_ORDER)

    fun visible(
        order: TabOrder,
        group: String?,
        query: String,
    ): List<BrowserTab> {
        val term = query.trim()
        val matches =
            profile.filter { tab ->
                (group == null || tab.group == group) && tab.matches(term)
            }
        return when (order) {
            TabOrder.RECENT ->
                matches.sortedByDescending { tab ->
                    if (tab.isDeferred) 0L else tab.lastActiveAt.takeIf { it > 0L } ?: tab.createdAt
                }
            TabOrder.OPENED -> matches
            TabOrder.GROUP -> matches.sortedWith(compareBy<BrowserTab> { it.group == null }.thenBy { it.group })
        }
    }

    private fun BrowserTab.matches(term: String): Boolean =
        term.isEmpty() ||
            title.contains(term, ignoreCase = true) ||
            url.contains(term, ignoreCase = true) ||
            routeSourceUrl.orEmpty().contains(term, ignoreCase = true) ||
            group.orEmpty().contains(term, ignoreCase = true)

    /** Freeze IDs at confirmation time. A new tab delivered by an intent must not be closed. */
    fun closeTargets(keepId: String? = null): Set<String> {
        if (keepId != null && profile.none { it.id == keepId }) return emptySet()
        return profile.mapNotNullTo(mutableSetOf()) { tab -> tab.id.takeUnless { it == keepId } }
    }
}
