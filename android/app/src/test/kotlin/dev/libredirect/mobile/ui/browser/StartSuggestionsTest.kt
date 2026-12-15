package dev.libredirect.mobile.ui.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StartSuggestionsTest {
    @Test
    fun `resume excludes other profiles start pages deferred links and active tab`() {
        val active = BrowserTab(url = "https://active.example.org")
        val opened = BrowserTab(url = "https://one.example.org", createdAt = 2)
        val visited = BrowserTab(url = "https://two.example.org", createdAt = 1, lastActiveAt = 3)
        val secret = BrowserTab(url = "https://private.example.org", isIncognito = true)
        val waiting = BrowserTab(url = "https://later.example.org", isDeferred = true)
        val state =
            BrowserUiState(
                activeTabId = active.id,
                tabs =
                    listOf(
                        active,
                        opened,
                        visited,
                        secret,
                        BrowserTab(),
                        waiting,
                        BrowserTab(url = "https://old.example.org", createdAt = 1),
                    ),
            )
        assertEquals(listOf(visited, opened), state.resumeTabs())
        assertTrue(state.copy(activeTabId = secret.id).resumeTabs().isEmpty())
    }

    @Test
    fun `frequency uses distinct page history and opens the newest page of each repeated host`() {
        val history =
            listOf(
                "https://a.example.org/newest",
                "https://b.example.org/newest",
                "https://just-once.example.org",
                "https://www.a.example.org/old",
                "https://b.example.org/older",
                "https://b.example.org/oldest",
                "file://example.org/path",
                "file://example.org/another",
            ).map { BrowserHistoryItem(title = it, url = it) }
        assertEquals(listOf(history[1], history[0]), frequentSites(history))
    }
}
