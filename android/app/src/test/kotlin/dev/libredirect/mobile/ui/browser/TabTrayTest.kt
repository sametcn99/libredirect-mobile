package dev.libredirect.mobile.ui.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TabTrayTest {
    private val start = BrowserTab(id = "start", lastActiveAt = 2L)
    private val recent =
        BrowserTab(
            id = "active",
            title = "Learning Kotlin",
            url = "https://developer.example.org/compose",
            group = "Work",
            lastActiveAt = 3L,
        )
    private val background =
        BrowserTab(
            id = "later",
            url = "https://news.example.org",
            group = "Reading",
            isDeferred = true,
        )
    private val hidden =
        BrowserTab(
            id = "private",
            url = "https://private.example.org",
            group = "Private",
            isIncognito = true,
        )
    private val tabs = listOf(start, background, hidden, recent)
    private val normal = TabTray(tabs, incognito = false)

    @Test
    fun `search matches title address and group but cannot reveal the other profile`() {
        assertEquals(listOf(recent), normal.visible(TabOrder.OPENED, null, " kotlin "))
        assertEquals(listOf(recent), normal.visible(TabOrder.OPENED, null, "compose"))
        assertEquals(listOf(background), normal.visible(TabOrder.RECENT, null, "reading"))
        assertTrue(normal.visible(TabOrder.RECENT, null, "private").isEmpty())
        assertEquals(listOf("Reading", "Work"), normal.groups)
        assertEquals(listOf("Private"), TabTray(tabs, incognito = true).groups)
    }

    @Test
    fun `group filter intersects search and retains deferred tabs without selecting them`() {
        assertTrue(normal.visible(TabOrder.OPENED, "Work", "news").isEmpty())
        val saved = normal.visible(TabOrder.GROUP, "Reading", "news")
        assertEquals(listOf(background), saved)
        assertTrue(saved.single().isDeferred)
    }

    @Test
    fun `opening order recent and grouped are distinct with ungrouped cards last`() {
        assertEquals(listOf(start, background, recent), normal.visible(TabOrder.OPENED, null, ""))
        assertEquals(listOf(recent, start, background), normal.visible(TabOrder.RECENT, null, ""))
        assertEquals(listOf(background, recent, start), normal.visible(TabOrder.GROUP, null, ""))
    }

    @Test
    fun `newly opened tabs sort by creation but never loaded links remain at the end`() {
        val fresh = BrowserTab(id = "fresh", createdAt = 4L)
        val tray = TabTray(tabs + fresh, incognito = false)
        assertEquals(listOf(fresh, recent, start, background), tray.visible(TabOrder.RECENT, null, ""))
    }

    @Test
    fun `bulk actions only affect the requested profile and reject out-of-profile anchors`() {
        assertEquals(setOf(start.id, recent.id, background.id), normal.closeTargets())
        assertEquals(setOf(start.id, recent.id), normal.closeTargets(background.id))
        assertEquals(setOf(hidden.id), TabTray(tabs, incognito = true).closeTargets())
        assertTrue(normal.closeTargets(hidden.id).isEmpty())
        assertTrue(normal.closeTargets("missing").isEmpty())
    }
}
