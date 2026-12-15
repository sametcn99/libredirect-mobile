@file:OptIn(ExperimentalMaterial3Api::class)

package dev.libredirect.mobile.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.libredirect.mobile.BuildConfig
import dev.libredirect.mobile.R
import dev.libredirect.mobile.settings.BrowserLayout
import dev.libredirect.mobile.settings.OpeningScreen
import dev.libredirect.mobile.settings.ToolbarShortcut
import dev.libredirect.mobile.ui.BrowserBackButton

@Composable
internal fun BrowserLayoutScreen(
    layout: BrowserLayout,
    change: ((BrowserLayout) -> BrowserLayout) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.layout_title)) },
                navigationIcon = { BrowserBackButton(onBack) },
            )
        },
    ) { insets ->
        Column(
            modifier = Modifier.padding(insets).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionTitle(stringResource(R.string.layout_toolbar))
            Card(Modifier.fillMaxWidth()) {
                SettingsChoice(
                    stringResource(R.string.layout_position),
                    mapOf(true to stringResource(R.string.layout_top), false to stringResource(R.string.layout_bottom)),
                    layout.top,
                ) { position -> change { it.copy(top = position) } }
                SettingsChoice(
                    stringResource(R.string.layout_toolbar),
                    mapOf(
                        true to stringResource(R.string.layout_expanded),
                        false to stringResource(R.string.layout_simple),
                    ),
                    layout.expanded,
                ) { expanded -> change { it.copy(expanded = expanded) } }
                SettingsChoice(
                    stringResource(R.string.layout_shortcut),
                    mapOf(
                        ToolbarShortcut.NEW_TAB to stringResource(R.string.browser_menu_new_tab),
                        ToolbarShortcut.HOME to stringResource(R.string.nav_home),
                        ToolbarShortcut.BACK to stringResource(R.string.action_back),
                        ToolbarShortcut.INSPECT to stringResource(R.string.inspect_title),
                        ToolbarShortcut.SHARE to stringResource(R.string.browser_quick_share),
                        ToolbarShortcut.BOOKMARK to stringResource(R.string.browser_action_bookmark),
                    ),
                    layout.shortcut,
                ) { shortcut -> change { it.copy(shortcut = shortcut) } }
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    LayoutSwitch(R.string.layout_palette, layout.dynamicColors) { value ->
                        change { it.copy(dynamicColors = value) }
                    }
                }
                LayoutSwitch(R.string.layout_gestures, layout.gestures) { value ->
                    change { it.copy(gestures = value) }
                }
            }
            if (BuildConfig.DEBUG) {
                LayoutSwitch(R.string.layout_classic, layout.classicNavigation) { enabled ->
                    change { it.copy(classicNavigation = enabled) }
                }
            }
            SectionTitle(stringResource(R.string.layout_start))
            Card(Modifier.fillMaxWidth()) {
                SettingsChoice(
                    stringResource(R.string.layout_opening),
                    mapOf(
                        OpeningScreen.RESUME to stringResource(R.string.layout_resume),
                        OpeningScreen.NEW_TAB to stringResource(R.string.browser_menu_new_tab),
                        OpeningScreen.ROUTING to stringResource(R.string.layout_routing),
                    ),
                    layout.opening,
                ) { preference -> change { it.copy(opening = preference) } }
                LayoutSwitch(R.string.layout_wallpaper, layout.wallpaper) { v -> change { it.copy(wallpaper = v) } }
                LayoutSwitch(R.string.layout_sites, layout.shortcuts) { v -> change { it.copy(shortcuts = v) } }
                LayoutSwitch(R.string.layout_recent, layout.recent) { v -> change { it.copy(recent = v) } }
                LayoutSwitch(R.string.browser_menu_bookmarks, layout.bookmarks) { v ->
                    change { it.copy(bookmarks = v) }
                }
                LayoutSwitch(R.string.layout_frequent, layout.frequent) { v -> change { it.copy(frequent = v) } }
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
    ListItem(
        headlineContent = { Text(stringResource(label)) },
        trailingContent = { Switch(checked = value, onCheckedChange = null) },
        modifier = Modifier.toggleable(value = value, role = Role.Switch, onValueChange = toggle),
    )
}
