package dev.libredirect.mobile.ui.browser

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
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
import dev.libredirect.mobile.ui.MainUiState
import dev.libredirect.mobile.ui.ServiceUiState
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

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

    @Test
    fun serviceAliasesFillTheFieldAndInspectAsHttpsWithoutOpeningThePage() {
        val service =
            ServiceUiState(
                name = "Twitter",
                routeId = "twitter",
                enabled = true,
                frontends = emptyList(),
                selectedFrontendId = "nitter",
                hosts = listOf("twitter.com", "x.com"),
            )
        compose.setContent {
            MaterialTheme {
                BrowserAddressEditor(
                    state = state,
                    main = MainUiState(services = listOf(service)),
                    viewModel = viewModel(),
                    onInspect = { inspected = it },
                    onClose = { closed = true },
                )
            }
        }
        val field = compose.onNode(hasSetTextAction())
        field.performTextReplacement("x")
        compose.onNodeWithText(service.name).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription(context.getString(R.string.address_fill)).performScrollTo().performClick()
        field.assertTextContains("x.com")
        compose.onNodeWithText(context.getString(R.string.address_visit, "x.com")).assertIsDisplayed()
        compose.runOnIdle { assertTrue(!closed) }
        compose.onNodeWithText(context.getString(R.string.chrome_inspect_input)).performScrollTo().performClick()
        compose.runOnIdle { assertEquals("https://x.com", inspected) }
    }

    @Test
    fun historyCompletionKeepsThePathAndPrivateTabsAreExcluded() {
        val visit = BrowserHistoryItem(title = "Kotlin Guide", url = "https://docs.example.org/Kotlin?page=2")
        compose.setContent {
            MaterialTheme {
                BrowserAddressEditor(
                    state = state.copy(history = listOf(visit)),
                    viewModel = viewModel(),
                    onInspect = {},
                    onClose = { closed = true },
                )
            }
        }
        val field = compose.onNode(hasSetTextAction())
        field.performTextReplacement("kotl")
        compose.onNodeWithText(visit.title).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription(context.getString(R.string.address_fill)).performScrollTo().performClick()
        field.assertTextContains("docs.example.org/Kotlin?page=2")
        compose.runOnIdle { assertTrue(!closed) }
        field.performTextReplacement("private")
        compose.onNodeWithText("private.example.org", substring = true).assertDoesNotExist()
    }

    @Test
    fun privateEditorOffersOnlyMatchingPrivateTabs() {
        val other =
            BrowserTab(id = "private-2", title = "Example private", url = "https://example.org", isIncognito = true)
        val saved = BrowserBookmark(title = "Example bookmark", url = "https://example.org/saved")
        val past = BrowserHistoryItem(title = "Example visit", url = "https://example.org/visit")
        compose.setContent {
            MaterialTheme {
                BrowserAddressEditor(
                    state =
                        state.copy(
                            tabs = state.tabs + other,
                            activeTabId = secret.id,
                            bookmarks = listOf(saved),
                            history = listOf(past),
                        ),
                    viewModel = viewModel(),
                    onInspect = {},
                    onClose = {},
                )
            }
        }
        compose.onNodeWithText(context.getString(R.string.address_quick)).assertDoesNotExist()
        compose.onNode(hasSetTextAction()).performTextReplacement("example")
        compose.onNodeWithText(other.title).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(saved.title).assertDoesNotExist()
        compose.onNodeWithText(past.title).assertDoesNotExist()
    }
}
