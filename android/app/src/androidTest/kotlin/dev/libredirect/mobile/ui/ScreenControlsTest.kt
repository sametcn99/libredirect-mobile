package dev.libredirect.mobile.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.libredirect.mobile.R
import dev.libredirect.mobile.settings.RouteMode
import dev.libredirect.mobile.ui.service.ServiceDetailScreen
import dev.libredirect.mobile.ui.services.ServicesScreen
import dev.libredirect.mobile.ui.settings.SettingsActions
import dev.libredirect.mobile.ui.settings.SettingsScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScreenControlsTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val service =
        ServiceUiState(
            routeId = "video",
            name = "Video service",
            enabled = true,
            frontends = emptyList(),
            selectedFrontendId = "Player",
        )

    @Test
    fun serviceSwitchAndCardHaveIndependentActions() {
        val events = mutableListOf<String>()
        compose.setContent {
            MaterialTheme {
                ServicesScreen(
                    onBack = {},
                    state = MainUiState(services = listOf(service)),
                    onServiceClick = { events.add(it) },
                    onServiceEnabledChange = { id, enabled -> events.add("$id:$enabled") },
                )
            }
        }
        compose.onNode(isToggleable()).performClick()
        compose.onNodeWithText(service.name).performClick()
        compose.runOnIdle { assertEquals(listOf("video:false", "video"), events) }
    }

    @Test
    fun serviceModeChipsSelectTheRequestedMode() {
        val choices = mutableListOf<RouteMode>()
        compose.setContent {
            MaterialTheme {
                ServiceDetailScreen(
                    service = service,
                    onBack = {},
                    onFrontendSelected = {},
                    onInstanceSelectionChange = { _, _ -> },
                    onRouteModeChange = { choices.add(it) },
                )
            }
        }
        compose.onNodeWithText(context.getString(R.string.service_mode_ask)).performClick()
        compose.onNodeWithText(context.getString(R.string.service_mode_off)).performClick()
        compose.runOnIdle { assertEquals(listOf(RouteMode.ASK, RouteMode.OFF), choices) }
    }

    @Test
    fun filteredSettingsOpenTheCorrectDestination() {
        val events = mutableListOf<String>()
        compose.setContent {
            MaterialTheme {
                SettingsScreen(
                    onBack = {},
                    onLayout = {},
                    state = MainUiState(),
                    actions =
                        SettingsActions(
                            onOpenSetup = { events.add("setup") },
                            onBrowserClick = { events.add("browser") },
                            onExceptionsClick = {},
                            onCustomServicesClick = {},
                            onRefreshManifest = {},
                        ),
                )
            }
        }
        val title = context.getString(R.string.setup_title)
        compose.onNode(hasSetTextAction()).performTextReplacement(title)
        val scroll = hasScrollToIndexAction()
        val destination = hasText(title) and !hasSetTextAction()
        compose.onNode(scroll and !hasAnyAncestor(scroll)).performScrollToNode(destination)
        compose.onNode(destination).performClick()
        compose.runOnIdle { assertEquals(listOf("setup"), events) }
    }
}
