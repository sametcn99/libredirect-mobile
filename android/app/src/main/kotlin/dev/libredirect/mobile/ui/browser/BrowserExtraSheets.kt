@file:OptIn(ExperimentalMaterial3Api::class)

package dev.libredirect.mobile.ui.browser

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import dev.libredirect.mobile.R
import dev.libredirect.mobile.redirect.LinkInspection
import dev.libredirect.mobile.settings.SiteSetting

private const val SITE_SHEET_HEIGHT = 0.86f
private const val ZOOM_DEFAULT = 100
private const val ZOOM_STEP = 25
private const val ZOOM_MIN = 50
private const val ZOOM_MAX = 300

/**
 * Per-site browser overrides (4.3), opened from the address bar's security
 * icon. Unset toggles follow the global setting; changing a value applies
 * to the live tabs of that host immediately.
 */
@Composable
fun SiteSettingsSheet(
    tab: BrowserTab,
    destinations: BrowserDestinations,
    viewModel: BrowserViewModel,
    siteSetting: SiteSetting?,
    defaults: SiteSetting,
    onToggle: (transform: (SiteSetting) -> SiteSetting) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var current by remember(tab.id, tab.url) { mutableStateOf(siteSetting ?: SiteSetting()) }
    var otherLink by remember(tab.id, tab.url) { mutableStateOf(false) }
    var advanced by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    fun update(transform: (SiteSetting) -> SiteSetting) {
        val next = transform(current)
        current = next
        onToggle { next }
    }

    fun dismissThen(action: () -> Unit): () -> Unit =
        {
            onDismiss()
            action()
        }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.browser_clear_this_site)) },
            text = { Text(stringResource(R.string.chrome_clear_site_confirm, tab.addressHost)) },
            confirmButton = {
                TextButton(onClick = dismissThen(viewModel::clearCurrentSiteBrowsingData)) {
                    Text(stringResource(R.string.action_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        val source = tab.inspectionAddress
        val inspection by produceState<LinkInspection?>(null, source) {
            value = destinations.inspect(source)
        }
        val preview = remember(tab.id, source) { LinkPreviewState("") }
        Column(Modifier.fillMaxHeight(SITE_SHEET_HEIGHT)) {
            SiteTabs(otherLink) { otherLink = it }
            if (otherLink) {
                LinkPreviewContent(preview, destinations.inspect, viewModel, tab.isIncognito, onDismiss)
            } else {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 24.dp),
                ) {
                    SiteHeader(tab)
                    val notice = tab.mappedRedirect
                    val result = inspection?.takeIf { it.original == source }
                    if (result != null) {
                        LinkDetails(result, viewModel, tab.isIncognito, onDismiss, tab)
                    } else {
                        Text(stringResource(R.string.inspect_loading), modifier = Modifier.padding(20.dp))
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
                    SiteToggleRow(
                        title = stringResource(R.string.site_settings_content_blocking),
                        subtitle = stringResource(R.string.browser_blocked_fmt, tab.blockedCount),
                        checked = current.contentBlocking ?: defaults.contentBlocking ?: true,
                        onChange = { value -> update { it.copy(contentBlocking = value) } },
                    )
                    ServiceRuleRow(notice, result) { routeId ->
                        onDismiss()
                        destinations.onService(routeId)
                    }
                    ExpandableSiteRow(
                        icon = Icons.Default.Settings,
                        label = stringResource(R.string.browser_site_settings_title),
                        onClick = { advanced = !advanced },
                        expanded = advanced,
                    )
                    if (advanced) {
                        SiteOverrides(
                            current = current,
                            defaults = defaults,
                            onToggle = ::update,
                            onReset = onReset,
                        )
                        if (tab.isSecure && viewModel.isSiteDataDeletionSupported()) {
                            MenuRow(
                                icon = Icons.Default.DeleteSweep,
                                label = stringResource(R.string.browser_clear_this_site),
                                onClick = { confirmClear = true },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SiteTabs(
    otherLink: Boolean,
    onSelect: (Boolean) -> Unit,
) {
    PrimaryTabRow(selectedTabIndex = if (otherLink) 1 else 0) {
        Tab(
            selected = !otherLink,
            onClick = { onSelect(false) },
            text = { Text(stringResource(R.string.chrome_site)) },
        )
        Tab(
            selected = otherLink,
            onClick = { onSelect(true) },
            text = { Text(stringResource(R.string.chrome_other_link)) },
        )
    }
}

@Composable
private fun SiteHeader(tab: BrowserTab) {
    val secure = tab.isSecure
    val color = if (secure) MaterialTheme.colorScheme.routingAccent else MaterialTheme.colorScheme.error
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(shape = RoundedCornerShape(14.dp), color = color.copy(alpha = 0.12f)) {
            Icon(
                imageVector = if (secure) Icons.Default.Lock else Icons.Outlined.LockOpen,
                contentDescription = null,
                tint = color,
                modifier = Modifier.padding(10.dp),
            )
        }
        Column(Modifier.weight(1f)) {
            Text(
                tab.addressHost,
                style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr),
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                stringResource(if (secure) R.string.browser_secure_connection else R.string.browser_not_secure),
                style = MaterialTheme.typography.bodySmall,
                color = color,
            )
        }
    }
}

@Composable
private fun ServiceRuleRow(
    notice: RedirectNotice?,
    inspection: LinkInspection?,
    onService: (String) -> Unit,
) {
    val routeId = notice?.routeId ?: inspection?.trace?.routeId ?: return
    MenuRow(
        icon = Icons.Default.Tune,
        label = stringResource(R.string.chrome_service_rule, notice?.serviceName ?: routeId),
        onClick = { onService(routeId) },
    )
}

@Composable
private fun SiteOverrides(
    current: SiteSetting,
    defaults: SiteSetting,
    onToggle: (transform: (SiteSetting) -> SiteSetting) -> Unit,
    onReset: () -> Unit,
) {
    SiteToggleRow(
        title = stringResource(R.string.site_settings_javascript),
        subtitle = stringResource(R.string.site_settings_javascript_desc),
        checked = current.javaScriptEnabled ?: true,
        onChange = { value -> onToggle { it.copy(javaScriptEnabled = value) } },
    )
    SiteToggleRow(
        title = stringResource(R.string.site_settings_desktop),
        subtitle = null,
        checked = current.desktopMode ?: false,
        onChange = { value -> onToggle { it.copy(desktopMode = value) } },
    )
    SiteToggleRow(
        title = stringResource(R.string.site_settings_force_dark),
        subtitle = null,
        checked = current.forceDark ?: false,
        onChange = { value -> onToggle { it.copy(forceDark = value) } },
    )
    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 20.dp))

    // Text size override: stepped +/- control; steps land on the same
    // values the global text-size dialog offers.
    Row(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.site_settings_text_size),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text =
                    stringResource(
                        R.string.browser_text_zoom_percent_fmt,
                        current.textZoom ?: defaults.textZoom ?: ZOOM_DEFAULT,
                    ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        IconButton(
            onClick = {
                onToggle {
                    it.copy(
                        textZoom =
                            ((it.textZoom ?: defaults.textZoom ?: ZOOM_DEFAULT) - ZOOM_STEP).coerceAtLeast(
                                ZOOM_MIN,
                            ),
                    )
                }
            },
        ) {
            Icon(
                Icons.Default.Remove,
                contentDescription = stringResource(R.string.chrome_shrink_text),
                modifier = Modifier.size(18.dp),
            )
        }
        IconButton(
            onClick = {
                onToggle {
                    it.copy(
                        textZoom =
                            ((it.textZoom ?: defaults.textZoom ?: ZOOM_DEFAULT) + ZOOM_STEP).coerceAtMost(
                                ZOOM_MAX,
                            ),
                    )
                }
            },
        ) {
            Icon(
                Icons.Default.Add,
                contentDescription = stringResource(R.string.chrome_grow_text),
                modifier = Modifier.size(18.dp),
            )
        }
    }

    TextButton(
        onClick = onReset,
        modifier = Modifier.padding(horizontal = 12.dp),
    ) {
        Text(stringResource(R.string.site_settings_reset))
    }
}

@Composable
private fun SiteToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable { onChange(!checked) }
                .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
