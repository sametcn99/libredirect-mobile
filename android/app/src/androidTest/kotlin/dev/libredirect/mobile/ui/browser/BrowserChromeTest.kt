package dev.libredirect.mobile.ui.browser

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.libredirect.mobile.R
import dev.libredirect.mobile.settings.BrowserLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class BrowserChromeTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val page = BrowserTab(id = "active", url = "https://docs.example.org/article?lang=tr")
    private val secret = BrowserTab(id = "secret", url = "https://private.example.org", isIncognito = true)
    private val state = BrowserUiState(activeTabId = page.id, tabs = listOf(page, secret))
    private var inspected: String? = null
    private var edited = false
    private var closed = false
    private var siteOpened = false

    private fun showToolbar(expanded: Boolean) {
        compose.setContent {
            MaterialTheme {
                BrowserToolbar(
                    state = state.copy(layout = BrowserLayout(expanded = expanded)),
                    viewModel = viewModel(),
                    onEdit = { edited = true },
                    onSite = { siteOpened = true },
                    onInspect = { inspected = it },
                    onShare = {},
                )
            }
        }
    }

    @Test
    fun expandedLayoutUsesTwoRowsAndCountsOnlyTheActiveProfile() {
        showToolbar(expanded = true)
        val host = compose.onNodeWithText("docs.example.org")
        val tabs = compose.onNodeWithContentDescription(context.getString(R.string.browser_tabs_fmt, 1))
        assertTrue(tabs.fetchSemanticsNode().boundsInRoot.top >= host.fetchSemanticsNode().boundsInRoot.bottom)
        host.assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(edited) }
    }

    @Test
    fun compactLayoutKeepsSiteInformationInTheAddressRow() {
        showToolbar(expanded = false)
        val security = context.getString(R.string.browser_secure_connection)
        val site = compose.onNodeWithContentDescription(context.getString(R.string.chrome_site_security, security))
        val menu = compose.onNodeWithContentDescription(context.getString(R.string.action_menu))
        val center = site.fetchSemanticsNode().boundsInRoot.center.y
        assertTrue(abs(center - menu.fetchSemanticsNode().boundsInRoot.center.y) <= 1f)
        site.assertIsDisplayed().performClick()
        compose.runOnIdle { assertTrue(siteOpened) }
    }

    @Test
    fun editorShowsFullUrlFiltersLocalMatchesAndPassesUnopenedInputToInspection() {
        val match = BrowserBookmark(title = "Read about Compose", url = "https://example.org/compose")
        val other = BrowserHistoryItem(title = "Recipes", url = "https://food.example.org")
        compose.setContent {
            MaterialTheme {
                BrowserAddressEditor(
                    state = state.copy(bookmarks = listOf(match), history = listOf(other)),
                    viewModel = viewModel(),
                    onInspect = { inspected = it },
                    onClose = { closed = true },
                )
            }
        }
        compose.onNodeWithText(page.url).assertIsDisplayed()
        val input = compose.onNode(hasSetTextAction())
        input.performTextReplacement("compose")
        compose.onNodeWithText(match.title).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(other.title).assertDoesNotExist()
        input.performTextReplacement("https://example.org/?utm_source=test")
        compose.onNodeWithText(context.getString(R.string.chrome_inspect_input)).performScrollTo().performClick()
        compose.runOnIdle {
            assertTrue(closed)
            assertEquals("https://example.org/?utm_source=test", inspected)
        }
    }
}
