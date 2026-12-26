@file:OptIn(ExperimentalMaterial3Api::class)

package dev.libredirect.mobile.ui.home

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.libredirect.mobile.R
import dev.libredirect.mobile.redirect.SetupCheck
import dev.libredirect.mobile.redirect.WebLinkSettings
import dev.libredirect.mobile.redirect.WebLinkState
import dev.libredirect.mobile.redirect.supportedServices
import dev.libredirect.mobile.ui.browser.routingAccent
import dev.libredirect.mobile.ui.browser.routingPaused
import dev.libredirect.mobile.ui.browser.routingSurface
import dev.libredirect.mobile.ui.components.IconTile
import dev.libredirect.mobile.ui.components.PageBar
import dev.libredirect.mobile.ui.components.Panel
import dev.libredirect.mobile.ui.components.PanelDivider
import dev.libredirect.mobile.ui.components.PreferenceRow
import dev.libredirect.mobile.ui.services.ServiceCategory
import dev.libredirect.mobile.ui.settings.BrowserRoleHost

@Composable
internal fun RoutingSetupScreen(
    browserLabel: String,
    onBrowserClick: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var state by remember(context) { mutableStateOf(WebLinkSettings.read(context)) }
    DisposableEffect(lifecycle, context) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) state = WebLinkSettings.read(context)
            }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf(ServiceCategory.ALL) }
    val services = remember(query, category) { matchingServices(query, category) }

    if (showHelp) SetupHelp { showHelp = false }
    Scaffold(
        topBar = {
            PageBar(stringResource(R.string.setup_title), onBack) {
                IconButton(onClick = { showHelp = true }) {
                    Icon(Icons.AutoMirrored.Outlined.HelpOutline, stringResource(R.string.setup_help))
                }
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                SupportedLinks(state)
            }
            item {
                BrowserPreferences(state, browserLabel, onBrowserClick) { enabled ->
                    if (!WebLinkSettings.setSupportedOnly(context, enabled)) context.showSettingsError()
                    state = WebLinkSettings.read(context)
                }
            }
            if (!state.supportedOnly) item { DefaultBrowserTest() }
            item {
                ServiceFilters(services.size, query, { query = it }, category, { category = it })
            }
            if (services.isEmpty()) {
                item {
                    NoMatchingServices {
                        query = ""
                        category = ServiceCategory.ALL
                    }
                }
            }
            items(services, key = { it.id }) { service -> ServiceHosts(service, state) }
        }
    }
}

@Composable
private fun SupportedLinks(state: WebLinkState) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val modern = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val hosts = remember { supportedServices.flatMap { it.hosts }.distinct() }
    val active = remember(state) { hosts.count(state::active) }
    val accent =
        when {
            state.allowed == false -> colors.routingPaused
            active > 0 -> colors.routingAccent
            else -> colors.primary
        }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceContainer,
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconTile(Icons.Default.Link, accent)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        stringResource(R.string.setup_supported),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (modern) {
                        val status =
                            when (state.allowed) {
                                true -> stringResource(R.string.setup_active_addresses, active, hosts.size)
                                false -> stringResource(R.string.setup_disallowed)
                                null -> stringResource(R.string.setup_unknown)
                            }
                        Text(status, color = accent, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            val help =
                when {
                    !modern -> R.string.setup_legacy
                    state.allowed == false -> R.string.setup_disabled_help
                    else -> R.string.setup_supported_help
                }
            SetupDescription(stringResource(help))
            Button(
                onClick = { if (!WebLinkSettings.openSettings(context)) context.showSettingsError() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp),
            ) {
                Text(stringResource(R.string.setup_manage), Modifier.weight(1f, fill = false))
                Icon(
                    Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.padding(start = 10.dp).size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun BrowserPreferences(
    state: WebLinkState,
    browserLabel: String,
    onBrowserClick: () -> Unit,
    onModeChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val enabled = !state.defaultBrowser || state.supportedOnly
    val external = Icons.AutoMirrored.Filled.OpenInNew
    Panel {
        PreferenceRow(
            icon = Icons.Outlined.Tune,
            title = stringResource(R.string.setup_only),
            subtitle = stringResource(if (enabled) R.string.setup_only_summary else R.string.setup_switch_default),
            modifier = Modifier.toggleable(state.supportedOnly, enabled, Role.Switch, onModeChange),
        ) {
            Switch(checked = state.supportedOnly, onCheckedChange = null, enabled = enabled)
        }
        PanelDivider()
        PreferenceRow(
            icon = Icons.Outlined.Language,
            title = stringResource(R.string.setup_target),
            subtitle = browserLabel,
            modifier =
                Modifier.clickable(
                    onClickLabel = stringResource(R.string.setup_change_target),
                    onClick = onBrowserClick,
                ),
        ) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) }
        PanelDivider()
        val subtitle =
            when {
                state.supportedOnly -> R.string.setup_role_disabled
                state.defaultBrowser -> R.string.setup_default_active
                else -> R.string.setup_default_inactive
            }
        PreferenceRow(
            icon = Icons.Outlined.Public,
            title = stringResource(R.string.setup_role),
            subtitle = stringResource(subtitle),
            modifier =
                Modifier.clickable(
                    enabled = !state.supportedOnly,
                    onClickLabel = stringResource(R.string.setup_request_role),
                ) { context.chooseDefaultBrowser(state) },
        ) {
            if (!state.supportedOnly) Icon(external, contentDescription = null, Modifier.size(20.dp))
        }
        if (!state.supportedOnly) {
            PanelDivider()
            PreferenceRow(
                icon = Icons.Outlined.Apps,
                title = stringResource(R.string.setup_defaults),
                modifier =
                    Modifier.clickable(onClickLabel = stringResource(R.string.setup_open_defaults)) {
                        runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_SETTINGS)) }
                            .onFailure { context.showSettingsError() }
                    },
            ) { Icon(external, contentDescription = null, Modifier.size(20.dp)) }
        }
    }
}

@Composable
private fun SetupDescription(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun Context.chooseDefaultBrowser(state: WebLinkState) {
    if (!state.defaultBrowser && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && this is BrowserRoleHost) {
        requestBrowserRole()
    } else {
        runCatching { startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)) }
            .onFailure { showSettingsError() }
    }
}

private fun Context.showSettingsError() {
    Toast.makeText(this, R.string.setup_settings_error, Toast.LENGTH_LONG).show()
}

@Composable
private fun SetupHelp(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.setup_help)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                listOf(
                    R.string.setup_only to R.string.setup_only_help,
                    R.string.setup_target to R.string.setup_target_help,
                    R.string.setup_defaults to R.string.setup_defaults_help,
                ).forEach { (title, help) ->
                    Text(
                        stringResource(title),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                    )
                    SetupDescription(stringResource(help))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
    )
}

@Composable
private fun DefaultBrowserTest() {
    val context = LocalContext.current
    val stage by SetupCheck.stage.collectAsState()
    FilledTonalButton(
        onClick = {
            SetupCheck.start()
            val opened =
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SetupCheck.SAMPLE_URL)))
                }.isSuccess
            if (!opened) SetupCheck.record(SetupCheck.SAMPLE_URL, SetupCheck.Stage.FAILED)
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Outlined.Science, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(stringResource(R.string.setup_try_link), Modifier.padding(start = 10.dp))
    }
    if (stage != SetupCheck.Stage.IDLE) TestResult(stage)
}

@Composable
private fun TestResult(stage: SetupCheck.Stage) {
    val colors = MaterialTheme.colorScheme
    val failed = stage == SetupCheck.Stage.FAILED
    val delivered = stage == SetupCheck.Stage.DELIVERED
    val background =
        when {
            failed -> colors.errorContainer
            delivered -> colors.routingSurface
            else -> colors.surfaceContainerHigh
        }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = background,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(stringResource(R.string.setup_result), style = MaterialTheme.typography.titleMedium)
            if (stage >= SetupCheck.Stage.RECEIVED && !failed) ResultStep(R.string.setup_received)
            if (stage >= SetupCheck.Stage.RESOLVED && !failed) ResultStep(R.string.setup_resolved)
            when (stage) {
                SetupCheck.Stage.WAITING -> SetupDescription(stringResource(R.string.setup_waiting))
                SetupCheck.Stage.CHOOSER -> SetupDescription(stringResource(R.string.setup_chooser))
                SetupCheck.Stage.DELIVERED -> ResultStep(R.string.setup_delivered)
                SetupCheck.Stage.FAILED -> ResultStep(R.string.setup_failed, failed = true)
                else -> Unit
            }
        }
    }
}

@Composable
private fun ResultStep(label: Int, failed: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            if (failed) Icons.Outlined.ErrorOutline else Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = if (failed) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.routingAccent,
            modifier = Modifier.size(18.dp),
        )
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium)
    }
}
