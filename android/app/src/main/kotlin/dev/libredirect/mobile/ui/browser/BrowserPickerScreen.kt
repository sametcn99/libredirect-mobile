@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package dev.libredirect.mobile.ui.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.libredirect.mobile.R
import dev.libredirect.mobile.browser.BrowserInfo
import dev.libredirect.mobile.browser.BrowserLauncher
import dev.libredirect.mobile.ui.browser.routingAccent
import dev.libredirect.mobile.ui.browser.routingSurface
import dev.libredirect.mobile.ui.components.OptionRow
import dev.libredirect.mobile.ui.components.PageBar
import dev.libredirect.mobile.ui.components.Panel

@Composable
fun BrowserPickerScreen(
    browsers: List<BrowserInfo>,
    selectedPackageName: String?,
    onBack: () -> Unit,
    onBrowserSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isSystemDefault = selectedPackageName == BrowserLauncher.SYSTEM_DEFAULT_PACKAGE

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { PageBar(stringResource(R.string.browser_picker_title), onBack) },
        modifier = modifier.fillMaxSize(),
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    stringResource(R.string.setup_target_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                BrowserOption(
                    title = stringResource(R.string.browser_picker_system_default),
                    subtitle = stringResource(R.string.browser_picker_system_default_desc),
                    selected = isSystemDefault,
                    onSelect = { onBrowserSelected(BrowserLauncher.SYSTEM_DEFAULT_PACKAGE) },
                )
            }
            items(browsers, key = BrowserInfo::packageName) { browser ->
                val inApp = browser.packageName == BrowserLauncher.IN_APP_BROWSER_PACKAGE
                BrowserOption(
                    title = browser.label,
                    subtitle = if (inApp) stringResource(R.string.browser_picker_in_app_desc) else browser.packageName,
                    selected = !isSystemDefault && browser.packageName == selectedPackageName,
                    inApp = inApp,
                    onSelect = { onBrowserSelected(browser.packageName) },
                )
            }
        }
    }
}

@Composable
private fun BrowserOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    inApp: Boolean = false,
    onSelect: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Panel(color = if (selected) colors.routingSurface else colors.surfaceContainer) {
        OptionRow(
            title = title,
            subtitle = subtitle,
            selected = selected,
            icon = if (inApp) Icons.Outlined.Security else Icons.Outlined.Language,
            onSelect = onSelect,
        )
        if (inApp) {
            Text(
                stringResource(R.string.browser_picker_recommended),
                style = MaterialTheme.typography.labelMedium,
                color = colors.routingAccent,
                modifier = Modifier.padding(start = 52.dp, bottom = 14.dp),
            )
        }
    }
}
