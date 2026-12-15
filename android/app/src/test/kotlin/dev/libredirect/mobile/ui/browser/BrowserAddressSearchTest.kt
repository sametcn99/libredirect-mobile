package dev.libredirect.mobile.ui.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserAddressSearchTest {
    private val current = BrowserTab(id = "current")
    private val source = "https://youtube.com/watch?v=sample"
    private val destination = "https://video.example.org/watch?v=sample"
    private val redirect = RedirectNotice(source, destination, "YouTube", "Invidious")
    private val movie = BrowserTab(id = "movie", url = destination, lastRedirect = redirect)
    private val hidden = BrowserTab(id = "hidden", url = "https://private.example.org", isIncognito = true)
    private val bookmark = BrowserBookmark(title = "Video", url = destination, canonicalUrl = source)
    private val past = BrowserHistoryItem(title = "Local history", url = "https://news.example.org")
    private val state =
        BrowserUiState(
            tabs = listOf(current, hidden, movie),
            activeTabId = current.id,
            bookmarks = listOf(bookmark),
            history = listOf(past, past.copy(id = "different")),
        )

    @Test
    fun `address results search original and displayed URLs without changing the bookmark destination`() {
        val matches = state.addressMatches("  YoUtUbE  ")
        assertEquals(listOf(movie), matches.tabs)
        assertEquals(source, matches.bookmarks.single().openUrl)
        assertTrue(matches.history.isEmpty())
        assertEquals(matches, state.addressMatches("video.example.org"))
        assertEquals(listOf(past), state.addressMatches("local").history)
    }

    @Test
    fun `local suggestions never cross profiles`() {
        assertEquals(listOf(movie), state.addressMatches("").tabs)
        val incognito = state.copy(activeTabId = hidden.id)
        assertEquals(AddressMatches(emptyList(), emptyList(), emptyList()), incognito.addressMatches(""))
    }

    @Test
    fun `a horizontal swipe wraps within the current profile and ignores singletons`() {
        assertEquals(movie.id, state.adjacentTabId(next = true))
        assertEquals(movie.id, state.adjacentTabId(next = false))
        assertEquals(current.id, state.copy(activeTabId = movie.id).adjacentTabId(next = true))
        assertNull(state.copy(activeTabId = hidden.id).adjacentTabId(next = false))
        assertNull(BrowserUiState().adjacentTabId(next = true))
        val deferred = state.copy(tabs = listOf(current, movie.copy(isDeferred = true)))
        assertNull(deferred.adjacentTabId(next = true))
    }

    @Test
    fun `site mapping survives the timeout but never follows navigation to another page`() {
        val expired = state.copy(activeTabId = movie.id, dismissedNoticeTimestamps = setOf(redirect.timestamp))
        assertNull(expired.activeRedirectNotice)
        assertEquals(redirect, expired.activeTab?.mappedRedirect)
        assertNull(movie.copy(url = "https://elsewhere.example.org").mappedRedirect)
        assertNull(movie.copy(pageError = true).mappedRedirect)
        assertFalse(current.hasBackAction)
        assertTrue(current.copy(pageError = true).hasBackAction)
        assertTrue(movie.copy(returnToStart = true).hasBackAction)
    }
}
