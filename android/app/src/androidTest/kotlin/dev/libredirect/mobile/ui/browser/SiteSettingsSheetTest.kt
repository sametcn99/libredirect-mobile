package dev.libredirect.mobile.ui.browser

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.libredirect.mobile.R
import dev.libredirect.mobile.core.routing.RoutingOutcome
import dev.libredirect.mobile.core.routing.RoutingTrace
import dev.libredirect.mobile.redirect.LinkInspection
import dev.libredirect.mobile.redirect.inspectLink
import dev.libredirect.mobile.settings.AppSettings
import dev.libredirect.mobile.settings.SiteSetting
import dev.libredirect.mobile.ui.theme.LibRedirectMobileTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SiteSettingsSheetTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val original = "https://www.reddit.com/r/android/?utm_source=mail"
    private val cleaned = original.substringBefore('?')
    private val current = "https://reader.example.org/r/android/"
    private val alternative = "https://other.example.org/r/android/"

    private fun showSheet(
        privateTab: Boolean = false,
        direct: Boolean = false,
    ) {
        val notice = RedirectNotice(original, current, "Reddit", "Redlib", "reddit", "redlib")
        val tab =
            if (direct) {
                BrowserTab(url = original)
            } else {
                BrowserTab(url = current, lastRedirect = notice, isIncognito = privateTab)
            }
        val destinations =
            BrowserDestinations(
                onServices = {},
                onService = {},
                onSettings = {},
                onRouting = {},
                inspect = inspect@{ url ->
                    if (direct) return@inspect inspectLink(url, AppSettings(), null, BrowserDataRepository(context))
                    LinkInspection(
                        original = url,
                        cleaned = url.substringBefore('?'),
                        trace = RoutingTrace(url, RoutingOutcome.REDIRECT, alternative, strippedParams = 1),
                        targetPackage = null,
                        fallback = null,
                        removedParameters = listOf("utm_source"),
                    )
                },
                onCustomize = {},
            )
        compose.setContent {
            LibRedirectMobileTheme(darkTheme = true, dynamicColor = false) {
                SiteSettingsSheet(tab, destinations, viewModel(), null, SiteSetting(), {}, {}, {})
            }
        }
    }

    @Test
    fun currentInstanceAndOfflinePreviewAreDistinctAndActionsStayInTheSheet() {
        showSheet()
        compose.onNodeWithText(original).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(cleaned).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(current).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(alternative).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("utm_source").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription(context.getString(R.string.inspect_copy)).assertExists()
        compose.onNodeWithContentDescription(context.getString(R.string.inspect_share)).assertExists()
        compose.onNodeWithText(context.getString(R.string.chrome_open_options)).performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.inspect_one_time_target))
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.inspect_unmodified)).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.browser_site_settings_title))
            .performScrollTo().assertIsDisplayed()
    }

    @Test
    fun directAddressIsShownOnceAndCleanupCountsParametersWithoutARoute() {
        showSheet(direct = true)
        compose.onAllNodesWithText(original).assertCountEquals(1)
        compose.onNodeWithText(cleaned).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.inspect_steps, 1)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun privatePreviewOnlyOffersLocalActions() {
        showSheet(privateTab = true)
        compose.onNodeWithContentDescription(context.getString(R.string.inspect_copy)).assertExists()
        compose.onNodeWithContentDescription(context.getString(R.string.inspect_share)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.chrome_open_options)).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.inspect_open)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun anotherLinkSupportsSelectiveCleanupAndClearsStaleResultsWhenEdited() {
        showSheet()
        compose.onNodeWithText(context.getString(R.string.chrome_other_link)).performClick()
        val input = compose.onNode(hasSetTextAction())
        input.performTextReplacement("See $original and https://example.org/?utm_source=mail")
        compose.onNodeWithText(context.getString(R.string.chrome_inspect)).performScrollTo().performClick()
        compose.onAllNodes(isToggleable()).assertCountEquals(2)
        compose.onAllNodes(isToggleable())[0].performScrollTo().performClick().assertIsOff()
        input.performScrollTo().performTextReplacement("new draft")
        compose.onAllNodesWithText(cleaned).assertCountEquals(0)
        compose.onNodeWithText(context.getString(R.string.chrome_site)).performClick()
        compose.onNodeWithText(current).performScrollTo().assertIsDisplayed()
    }
}
