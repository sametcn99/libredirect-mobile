@file:OptIn(ExperimentalMaterial3Api::class)

package dev.libredirect.mobile.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.libredirect.mobile.BuildConfig
import dev.libredirect.mobile.R
import dev.libredirect.mobile.settings.BrowserLayout
import dev.libredirect.mobile.settings.OpeningScreen
import dev.libredirect.mobile.settings.ToolbarShortcut
import dev.libredirect.mobile.ui.components.PageBar
import dev.libredirect.mobile.ui.components.Panel
import dev.libredirect.mobile.ui.components.PanelDivider
import dev.libredirect.mobile.ui.components.ToggleRow

@Composable
internal fun BrowserLayoutScreen(
    layout: BrowserLayout,
    change: ((BrowserLayout) -> BrowserLayout) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = { PageBar(stringResource(R.string.layout_title), onBack) },
    ) { insets ->
        Column(
            modifier = Modifier.padding(insets).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionTitle(stringResource(R.string.layout_toolbar))
            Panel {
                SettingsChoice(
                    stringResource(R.string.layout_position),
                    mapOf(true to stringResource(R.string.layout_top), false to stringResource(R.string.layout_bottom)),
                    layout.top,
                    icon = Icons.Default.VerticalAlignTop,
                ) { position -> change { it.copy(top = position) } }
                PanelDivider()
                SettingsChoice(
                    stringResource(R.string.layout_toolbar),
                    mapOf(
                        true to stringResource(R.string.layout_expanded),
                        false to stringResource(R.string.layout_simple),
                    ),
                    layout.expanded,
                    icon = Icons.Default.ViewAgenda,
                ) { expanded -> change { it.copy(expanded = expanded) } }
                PanelDivider()
                SettingsChoice(
                    stringResource(R.string.layout_shortcut),
                    mapOf(
                        ToolbarShortcut.NEW_TAB to stringResource(R.string.browser_menu_new_tab),
                        ToolbarShortcut.HOME to stringResource(R.string.nav_home),
                        ToolbarShortcut.BACK to stringResource(R.string.action_back),
                        ToolbarShortcut.SHARE to stringResource(R.string.browser_quick_share),
                        ToolbarShortcut.BOOKMARK to stringResource(R.string.browser_action_bookmark),
                    ),
                    layout.shortcut,
                    icon = Icons.Default.TouchApp,
                ) { shortcut -> change { it.copy(shortcut = shortcut) } }
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    PanelDivider()
                    LayoutSwitch(R.string.layout_palette, layout.dynamicColors) { value ->
                        change { it.copy(dynamicColors = value) }
                    }
                }
                PanelDivider()
                LayoutSwitch(R.string.layout_gestures, layout.gestures) { value ->
                    change { it.copy(gestures = value) }
                }
            }
            if (BuildConfig.DEBUG) {
                Panel {
                    LayoutSwitch(R.string.layout_classic, layout.classicNavigation) { enabled ->
                        change { it.copy(classicNavigation = enabled) }
                    }
                }
            }
            SectionTitle(stringResource(R.string.layout_start))
            Panel {
                SettingsChoice(
                    stringResource(R.string.layout_opening),
                    mapOf(
                        OpeningScreen.RESUME to stringResource(R.string.layout_resume),
                        OpeningScreen.NEW_TAB to stringResource(R.string.browser_menu_new_tab),
                        OpeningScreen.ROUTING to stringResource(R.string.layout_routing),
                    ),
                    layout.opening,
                    icon = Icons.Default.Home,
                ) { preference -> change { it.copy(opening = preference) } }
                PanelDivider()
                LayoutSwitch(R.string.layout_wallpaper, layout.wallpaper) { v -> change { it.copy(wallpaper = v) } }
                PanelDivider()
                LayoutSwitch(R.string.layout_sites, layout.shortcuts) { v -> change { it.copy(shortcuts = v) } }
                PanelDivider()
                LayoutSwitch(R.string.layout_recent, layout.recent) { v -> change { it.copy(recent = v) } }
                PanelDivider()
                LayoutSwitch(R.string.browser_menu_bookmarks, layout.bookmarks) { v ->
                    change { it.copy(bookmarks = v) }
                }
                PanelDivider()
                LayoutSwitch(R.string.layout_frequent, layout.frequent) { v -> change { it.copy(frequent = v) } }
                PanelDivider()
                LayoutSwitch(R.string.layout_stats, layout.metrics) { v -> change { it.copy(metrics = v) } }
            }
        }
    }
}

@Composable
private fun LayoutSwitch(
    label: Int,
    value: Boolean,
    toggle: (Boolean) -> Unit,
) {
    val icon =
        when (label) {
            R.string.layout_palette -> Icons.Default.Palette
            R.string.layout_gestures -> Icons.Default.Gesture
            R.string.layout_wallpaper -> Icons.Default.Wallpaper
            R.string.layout_sites -> Icons.Default.GridView
            R.string.layout_recent -> Icons.Default.History
            R.string.layout_frequent -> Icons.AutoMirrored.Filled.TrendingUp
            R.string.layout_stats -> Icons.Default.BarChart
            R.string.browser_menu_bookmarks -> Icons.Default.Bookmark
            else -> Icons.Default.Tune
        }
    ToggleRow(icon, stringResource(label), value, toggle)
}
