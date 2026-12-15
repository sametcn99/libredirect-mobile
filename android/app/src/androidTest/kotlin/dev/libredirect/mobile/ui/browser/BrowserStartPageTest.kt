package dev.libredirect.mobile.ui.browser

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.libredirect.mobile.R
import dev.libredirect.mobile.settings.BrowserLayout
import dev.libredirect.mobile.ui.MainUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BrowserStartPageTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val recent = BrowserTab(title = "Reading", url = "https://reading.example.org/")
    private val pin = "https://example.org/"
    private val bookmark =
        BrowserBookmark(
            title = "Saved article",
            url = "https://mirror.example.org/item",
            canonicalUrl = "https://source.example.org/item",
        )
    private var opened = ""
    private var managed = false
    private var saved = listOf(pin)

    private fun show(privateTab: Boolean) {
        val active = BrowserTab(isIncognito = privateTab)
        val browser =
            BrowserUiState(
                tabs = listOf(active, recent),
                activeTabId = active.id,
                bookmarks = listOf(bookmark),
            )
        compose.setContent {
            MaterialTheme {
                BrowserStartPage(
                    state = browser,
                    main = MainUiState(),
                    options = BrowserLayout(pinned = listOf(pin), metrics = false),
                    actions =
                        StartPageActions(
                            onOpen = { opened = it },
                            onSelectTab = {},
                            onNewPrivateTab = {},
                            onShowTabs = {},
                            onRouting = { managed = true },
                            onCustomize = {},
                            onPinsChange = { saved = it },
                        ),
                )
            }
        }
    }

    @Test
    fun privatePageDoesNotRevealPersonalSuggestions() {
        show(privateTab = true)
        compose.onNodeWithText(context.getString(R.string.start_private_info)).assertExists()
        compose.onNodeWithContentDescription(pin).assertDoesNotExist()
        compose.onNodeWithText(recent.title).assertDoesNotExist()
        compose.onNodeWithText(bookmark.title).assertDoesNotExist()
    }

    @Test
    fun normalPagePreservesRoutingEvenWithHiddenCounters() {
        show(privateTab = false)
        compose.onNodeWithContentDescription(pin).performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(pin, opened) }
        compose.onNodeWithText(bookmark.title).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(bookmark.canonicalUrl, opened) }
        compose.onNodeWithText(context.getString(R.string.start_manage_routes)).performScrollTo().performClick()
        compose.runOnIdle { assertTrue(managed) }
    }

    @Test
    fun removingLastShortcutAllowsAnEmptyLayout() {
        show(privateTab = false)
        compose.onNodeWithContentDescription(context.getString(R.string.start_edit_shortcuts)).performClick()
        compose.onNodeWithContentDescription(context.getString(R.string.start_remove, pin)).performClick()
        compose.onNodeWithText(context.getString(R.string.action_save)).performClick()
        compose.runOnIdle { assertTrue(saved.isEmpty()) }
    }
}
