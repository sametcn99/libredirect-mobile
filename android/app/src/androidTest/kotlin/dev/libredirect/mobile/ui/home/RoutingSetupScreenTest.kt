package dev.libredirect.mobile.ui.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoutingSetupScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun searchByHostAndExpandMatchingService() {
        compose.setContent {
            MaterialTheme {
                RoutingSetupScreen(browserLabel = "Browser", onBrowserClick = {}, onBack = {})
            }
        }
        val scroll = hasScrollToIndexAction()
        val list = compose.onNode(scroll and !hasAnyAncestor(scroll))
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
