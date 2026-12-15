@file:OptIn(ExperimentalMaterial3Api::class)

package dev.libredirect.mobile.ui.browser

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.libredirect.mobile.R
import dev.libredirect.mobile.core.url.UrlParser
import dev.libredirect.mobile.redirect.LinkInspection
import dev.libredirect.mobile.settings.SiteSetting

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
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.chrome_site),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            val notice = tab.mappedRedirect
            val source = tab.inspectionAddress
            // Re-run only the offline cleanup. The actual instance always comes from the active tab.
            val inspection by produceState<LinkInspection?>(null, source) {
                value = destinations.inspect(source)
            }
            SiteSummary(tab, inspection)
            if (notice != null) {
                if (viewModel.canChangeInstance()) {
                    MenuRow(
                        icon = Icons.Default.SwapHoriz,
                        label = stringResource(R.string.chrome_instance),
                        onClick = dismissThen(viewModel::openInstancePickerIfAvailable),
                    )
                }
                MenuRow(
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    label = stringResource(R.string.inspect_unmodified),
                    onClick = dismissThen(viewModel::openOriginalOnce),
                )
                MenuRow(
                    icon = Icons.Default.ContentCopy,
                    label = stringResource(R.string.browser_menu_copy_original),
                    onClick = dismissThen(viewModel::copyOriginalLink),
                )
            }
            MenuRow(
                icon = Icons.Default.Link,
                label = stringResource(R.string.inspect_title),
                onClick = dismissThen { destinations.onInspect(source) },
            )
            HorizontalDivider(Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
            SiteToggleRow(
                title = stringResource(R.string.site_settings_content_blocking),
                subtitle = stringResource(R.string.browser_blocked_fmt, tab.blockedCount),
                checked = current.contentBlocking ?: defaults.contentBlocking ?: true,
                onChange = { value -> update { it.copy(contentBlocking = value) } },
            )
            ServiceRuleRow(notice, inspection) { routeId ->
                onDismiss()
                destinations.onService(routeId)
            }
            MenuRow(
                icon = Icons.Default.Settings,
                label = stringResource(R.string.browser_site_settings_title),
                onClick = { advanced = !advanced },
                trailing = if (advanced) "−" else "+",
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
private fun SiteSummary(
    tab: BrowserTab,
    inspection: LinkInspection?,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = if (tab.isSecure) Icons.Default.Lock else Icons.Outlined.LockOpen,
                    contentDescription = null,
                    tint = if (tab.isSecure) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
                Column {
                    Text(tab.addressHost, style = MaterialTheme.typography.titleMedium)
                    val security = if (tab.isSecure) R.string.browser_secure_connection else R.string.browser_not_secure
                    Text(stringResource(security), style = MaterialTheme.typography.bodySmall)
                }
            }
            HorizontalDivider()
            val notice = tab.mappedRedirect
            if (notice != null) {
                Text(
                    stringResource(R.string.browser_redirect_from_to_fmt, notice.serviceName, notice.frontendName),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.routingAccent,
                )
                AddressLabel(stringResource(R.string.inspect_original), notice.originalUrl)
            } else {
                Text(stringResource(R.string.chrome_direct), style = MaterialTheme.typography.titleSmall)
            }
            if (inspection != null && inspection.cleaned != inspection.original) {
                if (notice == null && inspection.original != tab.url) {
                    AddressLabel(stringResource(R.string.inspect_original), inspection.original)
                }
                AddressLabel(stringResource(R.string.inspect_cleaned), inspection.cleaned)
                if (inspection.removedParameters.isNotEmpty()) {
                    AddressLabel(
                        stringResource(R.string.inspect_removed_names),
                        inspection.removedParameters.joinToString(),
                    )
                }
            }
            AddressLabel(stringResource(R.string.chrome_destination), tab.url)
        }
    }
}

@Composable
private fun AddressLabel(
    label: String,
    url: String,
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text(
            url,
            style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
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

/** Keep private text local to this tab and never dispatch it to a normal tab via an Android intent. */
@Composable
internal fun PrivateInspectionDialog(
    input: String,
    inspect: suspend (String) -> LinkInspection,
    onOpen: (String) -> Unit,
    onCopy: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf(input) }
    var submitted by remember { mutableStateOf(input.trim()) }
    val address =
        remember(submitted) {
            if (submitted.contains('.') && "://" !in submitted) "https://$submitted" else submitted
        }
    val valid = remember(address) { UrlParser.parse(address)?.scheme in setOf("https", "http") }
    val inspection by produceState<LinkInspection?>(null, address) {
        value = if (valid) inspect(address) else null
    }
    val result = inspection?.takeIf { it.original == address && submitted == draft.trim() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.inspect_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text(stringResource(R.string.tab_switcher_incognito_badge)) },
                    maxLines = 4,
                )
                if (result != null) {
                    AddressLabel(stringResource(R.string.inspect_cleaned), result.cleaned)
                    result.destination?.let { AddressLabel(stringResource(R.string.inspect_destination), it) }
                    TextButton(onClick = { onCopy(result.cleaned) }) {
                        Text(stringResource(R.string.inspect_copy))
                    }
                } else if (!valid && submitted.isNotBlank() && draft.trim() == submitted) {
                    Text(stringResource(R.string.home_quick_link_error), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            if (result != null) {
                TextButton(
                    onClick = {
                        onDismiss()
                        // Route the original again inside the same private profile with its current policies.
                        onOpen(result.original)
                    },
                ) { Text(stringResource(R.string.inspect_open)) }
            } else {
                TextButton(onClick = { submitted = draft.trim() }, enabled = draft.isNotBlank()) {
                    Text(stringResource(R.string.chrome_inspect))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
    )
}
