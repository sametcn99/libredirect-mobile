package dev.libredirect.mobile.ui.browser

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** WebView serializes hosts, default ports and empty paths before firing navigation callbacks. */
internal fun String.sameWebAddress(other: String): Boolean =
    this == other || toHttpUrlOrNull()?.let { it == other.toHttpUrlOrNull() } == true

/** A decision belongs to one top-level load in one tab, never to a host or a future visit. */
internal class PendingPageLoads {
    private data class Load(val address: String, val unchanged: Boolean)

    private val loads = mutableMapOf<String, Load>()

    fun start(tabId: String, url: String, unchanged: Boolean = false) {
        loads[tabId] = Load(url, unchanged)
    }

    fun contains(tabId: String, url: String): Boolean = loads[tabId]?.address?.sameWebAddress(url) == true

    fun shouldSkipRouting(tabId: String, url: String, serverRedirect: Boolean): Boolean {
        val load = loads[tabId] ?: return false
        val followsRedirect = load.unchanged && serverRedirect
        val skip = followsRedirect || load.address.sameWebAddress(url)
        // Keep only the latest hop so navigating back cannot reuse the decision.
        if (followsRedirect) start(tabId, url, unchanged = true)
        if (!skip) remove(tabId)
        return skip
    }

    fun remove(tabId: String) {
        loads.remove(tabId)
    }
}
