package dev.libredirect.mobile.ui.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.libredirect.mobile.R
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoutingSetupScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val scroll = hasScrollToIndexAction()
    private val list get() = compose.onNode(scroll and !hasAnyAncestor(scroll))

    private fun showSetup(onBrowserClick: () -> Unit = {}) {
        compose.setContent {
            MaterialTheme {
                RoutingSetupScreen(browserLabel = "Browser", onBrowserClick = onBrowserClick, onBack = {})
            }
        }
    }

    @Test
    fun helpClosesBackToTheSameTargetRow() {
        var opened = false
        showSetup { opened = true }
        compose.onNodeWithContentDescription(context.getString(R.string.setup_help)).performClick()
        compose.onNodeWithText(context.getString(R.string.setup_target_help)).assertExists()
        compose.onNodeWithText(context.getString(R.string.action_close)).performClick()
        list.performScrollToNode(hasText("Browser"))
        compose.onNodeWithText("Browser").performClick()
        compose.runOnIdle { assertTrue(opened) }
    }

    @Test
    fun resetClearsBothSearchAndCategory() {
        showSetup()
        list.performScrollToNode(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performTextReplacement("github")
        val video = context.getString(R.string.service_category_video)
        list.performScrollToNode(hasText(video))
        compose.onNodeWithText(video).performClick()
        val reset = context.getString(R.string.setup_reset)
        list.performScrollToNode(hasText(reset))
        compose.onNodeWithText(reset).performClick()
        list.performScrollToNode(hasText("Bandcamp"))
        compose.onNodeWithText("Bandcamp").assertIsDisplayed()
    }

    @Test
    fun searchByHostAndExpandMatchingService() {
        showSetup()
        list.performScrollToNode(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performTextReplacement("GIST.GITHUB")
        list.performScrollToNode(hasText("GitHub", substring = true))
        compose.onNodeWithText("GitHub", substring = true).performClick()
        list.performScrollToNode(hasText("gist.github.com"))
        compose.onNodeWithText("gist.github.com").assertIsDisplayed()
        list.performScrollToNode(hasText("github.com"))
        compose.onNodeWithText("github.com").assertIsDisplayed()
    }
}
