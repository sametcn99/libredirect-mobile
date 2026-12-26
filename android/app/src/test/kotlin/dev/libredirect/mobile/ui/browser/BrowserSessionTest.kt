package dev.libredirect.mobile.ui.browser

import dev.libredirect.mobile.settings.AppSettings
import dev.libredirect.mobile.settings.BrowserLayout
import dev.libredirect.mobile.settings.OpeningScreen
import dev.libredirect.mobile.settings.SettingsBackupCodec
import dev.libredirect.mobile.settings.ToolbarShortcut
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserSessionTest {
    private val home = BrowserTab(id = "start")
    private val privateTab = BrowserTab(id = "private", url = "https://example.org/private", isIncognito = true)
    private val web = BrowserTab(id = "web", url = "https://duckduckgo.com")
    private val later = BrowserTab(id = "later", url = "https://example.org/later", group = "Read", isDeferred = true)

    private fun session(vararg tabs: BrowserTab) = BrowserUiState(tabs = tabs.toList(), activeTabId = tabs.first().id)

    @Test
    fun legacySearchEnginePageIsARealPage() {
        val legacy = Json.decodeFromString<PersistedTab>("""{"url":"https://duckduckgo.com"}""")
        assertFalse(legacy.deferred)
        assertFalse(web.isStartPage)
        assertTrue(home.isStartPage)
        assertTrue(home.navigatedTo(web.url).returnToStart)
        assertTrue(session(web).copy(bookmarks = listOf(BrowserBookmark("1", "DDG", web.url))).isCurrentPageBookmarked)
    }

    @Test
    fun closingNormalTabsNeverRevealsPrivateOrLoadsDeferred() {
        val state = session(web, privateTab, later).afterClosing(setOf(web.id))
        assertTrue(requireNotNull(state.activeTab).isStartPage)
        assertFalse(requireNotNull(state.activeTab).isIncognito)
        assertEquals(listOf(privateTab, later), state.tabs.take(2))
        assertEquals(web, session(privateTab, web, later).afterClosing(setOf(privateTab.id)).activeTab)
    }

    @Test
    fun privateTabsStayOutOfSnapshotsAndDeferredLinksStayDormant() {
        val saved = session(privateTab, later, home).sessionSnapshot()
        assertEquals(listOf(later.url, ""), saved.tabs.map { it.url })
        assertTrue(saved.tabs.first().deferred)
        assertEquals("Read", saved.tabs.first().group)
        val restored = session(home).restoreTabs(listOf(later), home.id, later.id)
        assertEquals(home, restored.activeTab)
        assertTrue(restored.tabs.contains(later))
    }

    @Test
    fun incomingLinkTakesFocusAndReplacesSavedDuplicate() {
        val link = web.copy(id = "incoming")
        val restored = session(link, home).restoreTabs(listOf(web, later), home.id, web.id)
        assertEquals(link, restored.activeTab)
        assertEquals(listOf(later, link), restored.tabs)
    }

    @Test
    fun leavingDestinationClearsOldNoticeBeforeWritingSession() {
        val notice = RedirectNotice("https://example.org/watch", web.url, "Example", "Reader", "route")
        val routed = web.copy(lastRedirect = notice, originalUrl = notice.originalUrl)
        assertEquals(notice.originalUrl, session(routed).sessionSnapshot().tabs.single().originalUrl)
        val changed = routed.navigatedTo("https://another.example.org/")
        assertNull(changed.routeSourceUrl)
        assertNull(changed.originalUrl)
        assertNull(session(changed).sessionSnapshot().tabs.single().routeId)
        assertNull(session(routed.copy(url = later.url)).activeRedirectNotice)
    }

    @Test
    fun retiredInspectShortcutPreservesOtherPreferences() {
        val layout = Json.decodeFromString<BrowserLayout>("""{"shortcut":"INSPECT","top":true,"expanded":false}""")
        assertEquals(BrowserLayout(top = true, expanded = false), layout)
    }

    @Test
    fun browserLayoutSurvivesBackupAndLegacySettingsUseDefaults() {
        val layout =
            BrowserLayout(
                top = true,
                expanded = false,
                gestures = false,
                shortcut = ToolbarShortcut.SHARE,
                opening = OpeningScreen.ROUTING,
                pinned = listOf("https://example.org/"),
            )
        val backup =
            SettingsBackupCodec.Backup(
                exportedAtEpochMillis = 1L,
                appVersionName = "1",
                settings = AppSettings(browserLayout = layout),
            )
        val result = SettingsBackupCodec.decode(SettingsBackupCodec.encode(backup))
        assertEquals(layout, (result as SettingsBackupCodec.ImportResult.Success).backup.settings.browserLayout)
        assertEquals(BrowserLayout(), Json.decodeFromString<AppSettings>("{}").browserLayout)
    }
}
