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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TabSwitcherSheetTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val regular = BrowserTab(id = "normal", title = "Documentation", url = "https://docs.example.org")
    private val secret = BrowserTab(id = "private", title = "Secret", url = "https://example.org", isIncognito = true)
    private var closed = emptySet<String>()
    private var selected = ""

    private fun showTray() {
        compose.setContent {
            MaterialTheme {
                TabSwitcherSheet(
                    tabs = listOf(regular, secret),
                    activeTabId = regular.id,
                    actions =
                        TabSwitcherActions(
                            onTabSelect = { selected = it },
                            onTabClose = { closed = setOf(it) },
                            onNewTab = {},
                            onNewIncognitoTab = {},
                            onCloseTabs = { closed = it },
                            onAssignGroup = { _, _ -> },
                            onDismiss = {},
                        ),
                )
            }
        }
    }

    @Test
    fun selectingPrivateListDoesNotActivateTabOrExposeNormalCards() {
        showTray()
        compose.onNodeWithText(context.getString(R.string.tab_switcher_new_tab)).assertIsDisplayed()
        compose.onNodeWithText(secret.title).assertDoesNotExist()
        compose.onNodeWithText(context.getString(R.string.tray_private, 1)).performClick()
        compose.onNodeWithText(regular.title).assertDoesNotExist()
        assertTrue(selected.isEmpty())
        compose.onNodeWithText(secret.title).performScrollTo().assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(secret.id, selected) }
    }

    @Test
    fun bulkCloseRequiresConfirmationAndTargetsOnlyTheVisibleProfile() {
        showTray()
        compose.onNodeWithText(context.getString(R.string.tray_private, 1)).performClick()
        compose.onNodeWithContentDescription(context.getString(R.string.tray_options)).performClick()
        compose.onNodeWithText(context.getString(R.string.tray_close_private)).performClick()
        compose.runOnIdle { assertTrue(closed.isEmpty()) }
        compose.onNodeWithText(context.getString(R.string.action_close)).performClick()
        compose.runOnIdle { assertEquals(setOf(secret.id), closed) }
    }
}
