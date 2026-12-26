package dev.libredirect.mobile.ui.browser

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.libredirect.mobile.MainActivity
import dev.libredirect.mobile.R
import dev.libredirect.mobile.settings.BrowserLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BrowserNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val browser: BrowserViewModel
        get() = ViewModelProvider(compose.activity)[BrowserViewModel::class.java]

    private fun newTab(): BrowserViewModel {
        val model = compose.runOnIdle { browser }
        compose.waitUntil(TIMEOUT) { model.uiState.value.ready }
        compose.runOnIdle { model.openNewTab() }
        compose.onNodeWithText(compose.activity.getString(R.string.chrome_search_hint)).assertIsDisplayed()
        return model
    }

    @Test
    fun menuOpensServicesAndBackPreservesLocalTab() {
        val model = newTab()
        val tab = model.uiState.value.activeTabId
        val activity = compose.activity
        compose.onNodeWithContentDescription(activity.getString(R.string.action_menu)).performClick()
        compose.onNodeWithText(activity.getString(R.string.nav_services)).performClick()
        compose.onNodeWithText(activity.getString(R.string.services_title)).assertIsDisplayed()
        compose.onNodeWithContentDescription(activity.getString(R.string.action_back)).performClick()
        compose.onNodeWithText(activity.getString(R.string.chrome_search_hint)).assertIsDisplayed()
        assertEquals(tab, model.uiState.value.activeTabId)
        compose.runOnIdle { model.closeTab(tab) }
    }

    @Test
    fun localPageAndToolbarPreferenceSurviveRecreation() {
        val model = newTab()
        val tab = model.uiState.value.activeTabId
        val previous = model.uiState.value.layout
        try {
            val variants =
                listOf(
                    BrowserLayout(top = true, expanded = false),
                    BrowserLayout(top = true, expanded = true),
                    BrowserLayout(top = false, expanded = false),
                    BrowserLayout(top = false, expanded = true),
                )
            for (layout in variants) {
                compose.runOnIdle { model.changeLayout { layout } }
                compose.waitUntil(TIMEOUT) { model.uiState.value.layout == layout }
                compose.onNodeWithContentDescription(
                    compose.activity.getString(R.string.action_menu),
                ).assertIsDisplayed()
            }
            compose.onNodeWithText(
                compose.activity.getString(R.string.start_customize),
            ).performScrollTo().performClick()
            compose.onNodeWithText(compose.activity.getString(R.string.layout_title)).assertIsDisplayed()
            compose.onNodeWithContentDescription(compose.activity.getString(R.string.action_back)).performClick()
            compose.activityRule.scenario.recreate()
            compose.waitForIdle()
            assertEquals(tab, model.uiState.value.activeTabId)
            assertTrue(requireNotNull(model.uiState.value.activeTab).isStartPage)
            assertEquals(variants.last(), model.uiState.value.layout)
        } finally {
            compose.runOnIdle {
                model.changeLayout { previous }
                model.closeTab(tab)
            }
            compose.waitUntil(TIMEOUT) { model.uiState.value.layout == previous }
        }
    }

    @Test
    fun changingSearchEngineAndReturningFromFirstVisitKeepsTheLocalTab() {
        val model = newTab()
        val initial = model.uiState.value
        try {
            for (engine in listOf(SearchEngine.DUCKDUCKGO, SearchEngine.BRAVE)) {
                compose.runOnIdle { model.setSearchEngine(engine) }
                compose.waitUntil(TIMEOUT) { model.uiState.value.searchEngine == engine }
                // Exercise real routing without issuing a network request in the test.
                compose.runOnIdle {
                    model.navigateActiveTab("libredirect mobile")
                    val active = requireNotNull(model.uiState.value.activeTab)
                    assertEquals(engine.buildSearchUrl("libredirect mobile"), active.url)
                    assertTrue(model.goBackActiveTab())
                    assertTrue(requireNotNull(model.uiState.value.activeTab).isStartPage)
                    assertEquals(initial.activeTabId, model.uiState.value.activeTabId)
                }
            }
        } finally {
            compose.runOnIdle {
                model.setSearchEngine(initial.searchEngine)
                model.closeTab(initial.activeTabId)
            }
            compose.waitUntil(TIMEOUT) { model.uiState.value.searchEngine == initial.searchEngine }
        }
    }

    @Test
    fun bareAddressUsesTheExistingRoutingPipelineInsteadOfTheSearchEngine() {
        val model = newTab()
        compose.runOnIdle {
            val tab = model.uiState.value.activeTabId
            try {
                model.navigateActiveTab("x.com")
                val active = requireNotNull(model.uiState.value.activeTab)
                assertEquals("https://x.com", active.routeSourceUrl ?: active.url)
                assertTrue(model.goBackActiveTab())
                model.submitAddress(AddressInput("x.com", AddressKind.SEARCH))
                val state = model.uiState.value
                assertEquals(state.searchEngine.buildSearchUrl("x.com"), state.activeTab?.url)
            } finally {
                model.closeTab(tab)
            }
        }
    }

    @Test
    fun incomingRedirectIsDeduplicatedAndOriginalIsOneTimeOnly() {
        val model = newTab()
        val local = model.uiState.value.activeTabId
        val source = "https://youtu.be/f-o_o?t=30&si=share"
        val destination = "https://video.example/watch?v=f-o_o&t=30"
        compose.runOnIdle {
            val initialCount = model.uiState.value.tabs.size
            repeat(2) {
                model.openExternalLinkInNewTab(destination, source, "youtube", "invidious", "https://video.example")
            }
            val redirected = requireNotNull(model.uiState.value.activeTab)
            assertEquals(initialCount + 1, model.uiState.value.tabs.size)
            assertEquals(source, redirected.routeSourceUrl)
            assertEquals(destination, redirected.url)
            model.dismissRedirectNotice()
            assertEquals(source, model.uiState.value.activeTab?.mappedRedirect?.originalUrl)
            val latest = "https://www.youtube.com/watch?v=f-o_o&t=30"
            model.openExternalLinkInNewTab(destination, latest, "youtube", "invidious", "https://video.example")
            assertEquals(redirected.id, model.uiState.value.activeTabId)
            assertEquals(latest, model.originalLinkForActiveTab())
            model.openOriginalOnce()
            assertEquals(latest, model.uiState.value.activeTab?.url)
            assertEquals(null, model.uiState.value.activeTab?.mappedRedirect)
            model.closeTabs(setOf(redirected.id, local))
        }
    }

    private companion object {
        const val TIMEOUT = 15000L
    }
}
