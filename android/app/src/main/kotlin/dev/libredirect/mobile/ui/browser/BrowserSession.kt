package dev.libredirect.mobile.ui.browser

/** Only a tab the user actually selected may start a deferred request or reveal a private page. */
internal fun BrowserUiState.afterClosing(ids: Set<String>): BrowserUiState {
    val remaining = tabs.filterNot { it.id in ids }
    if (activeTabId !in ids) return copy(tabs = remaining)
    val next =
        remaining.lastOrNull { !it.isDeferred && it.isIncognito == activeTab?.isIncognito }
            ?: remaining.lastOrNull { !it.isDeferred && !it.isIncognito }
    val target = next ?: BrowserTab()
    return copy(
        tabs = if (next == null) remaining + target else remaining,
        activeTabId = target.id,
        isTabsSheetVisible = isTabsSheetVisible && remaining.isNotEmpty(),
        isFindInPageVisible = false,
        isMenuSheetVisible = false,
        isInstancePickerVisible = false,
    )
}

internal fun BrowserUiState.restoreTabs(
    restored: List<BrowserTab>,
    placeholder: String,
    activeId: String?,
): BrowserUiState {
    val arrived = tabs.filterNot { it.id == placeholder && it.isStartPage }
    val kept =
        restored.filterNot { saved ->
            !saved.isStartPage && !saved.isDeferred &&
                arrived.any { !it.isIncognito && (it.url == saved.url || it.originalUrl == saved.url) }
        }
    val combined = kept + arrived
    val next =
        arrived.firstOrNull { it.id == activeTabId }
            ?: kept.firstOrNull { it.id == activeId && !it.isDeferred }
            ?: combined.firstOrNull { !it.isDeferred }
    val active = next ?: tabs.find { it.id == placeholder } ?: BrowserTab()
    return copy(tabs = if (next == null) combined + active else combined, activeTabId = active.id)
}

internal fun BrowserUiState.sessionSnapshot(): PersistedSession {
    val normal = tabs.filter { !it.isIncognito && (it.isStartPage || it.isWebAddress()) }
    val saved =
        normal.map { tab ->
            val notice = tab.lastRedirect?.takeIf { tab.routeSourceUrl != null }
            PersistedTab(
                url = tab.url,
                originalUrl = notice?.originalUrl,
                routeId = notice?.routeId,
                frontendId = notice?.frontendId,
                instance = notice?.instance,
                createdAtEpochMillis = tab.createdAt,
                group = tab.group,
                deferred = tab.isDeferred,
            )
        }
    val active = normal.indexOfFirst { it.id == activeTabId }.coerceAtLeast(0)
    return PersistedSession(saved, active)
}

internal fun BrowserTab.isWebAddress(): Boolean =
    url.startsWith("https://", ignoreCase = true) || url.startsWith("http://", ignoreCase = true)

internal fun BrowserTab.navigatedTo(destination: String): BrowserTab {
    val notice =
        lastRedirect?.takeIf { it.redirectedUrl.sameWebAddress(destination) }
            ?.copy(redirectedUrl = destination)
    return copy(
        url = destination,
        lastRedirect = notice,
        originalUrl =
            notice?.originalUrl ?: originalUrl?.takeIf { lastRedirect == null && url.sameWebAddress(destination) },
        returnToStart = isStartPage || returnToStart,
        pageError = pageError && destination == url,
        toolbarHidden = toolbarHidden && destination == url,
    )
}

/** Different incoming links may resolve to one page. Keep the latest source for copy/open-original. */
internal fun BrowserUiState.refocusExternalTab(
    id: String,
    notice: RedirectNotice?,
): BrowserUiState {
    if (notice == null) return copy(activeTabId = id)
    val updated =
        tabs.map { tab ->
            if (tab.id == id) tab.copy(lastRedirect = notice, originalUrl = notice.originalUrl) else tab
        }
    return copy(tabs = updated, activeTabId = id)
}
