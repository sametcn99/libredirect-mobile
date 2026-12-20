@file:OptIn(ExperimentalMaterial3Api::class)

package dev.libredirect.mobile.ui.home

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.libredirect.mobile.R
import dev.libredirect.mobile.redirect.HostStatus
import dev.libredirect.mobile.redirect.SetupCheck
import dev.libredirect.mobile.redirect.SupportedService
import dev.libredirect.mobile.redirect.WebLinkSettings
import dev.libredirect.mobile.redirect.WebLinkState
import dev.libredirect.mobile.redirect.supportedServices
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
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.setup_title)) },
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) } },
            )
        },
    ) { padding ->
        var query by rememberSaveable { mutableStateOf("") }
        var category by rememberSaveable { mutableStateOf(ServiceCategory.ALL) }
        val services = remember(query, category) { matchingServices(query, category) }
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SupportedLinks(state) { enabled ->
                        if (!WebLinkSettings.setSupportedOnly(context, enabled)) context.showSettingsError()
                        state = WebLinkSettings.read(context)
                    }
                    HorizontalDivider()
                    Text(
                        stringResource(R.string.setup_target, browserLabel),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(stringResource(R.string.setup_target_help))
                    TextButton(onClick = onBrowserClick) { Text(stringResource(R.string.setup_change_target)) }
                    HorizontalDivider()
                    DefaultBrowserSetup(state)
                    HorizontalDivider()
                }
            }
            item {
                ServiceFilters(query, { query = it }, category, { category = it })
                Text(stringResource(R.string.services_count_fmt, services.size))
            }
            items(services, key = { it.id }) { service -> ServiceHosts(service, state) }
        }
    }
}

internal fun matchingServices(
    query: String,
    category: ServiceCategory,
): List<SupportedService> {
    val term = query.trim()
    return supportedServices.filter { service ->
        val matchesCategory = category == ServiceCategory.ALL || ServiceCategory.of(service.id) == category
        val matchesSearch =
            service.title.contains(term, ignoreCase = true) ||
                service.hosts.any { it.contains(term, ignoreCase = true) }
        matchesCategory && matchesSearch
    }
}

@Composable
private fun ServiceFilters(
    query: String,
    onQuery: (String) -> Unit,
    category: ServiceCategory,
    onCategory: (ServiceCategory) -> Unit,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(stringResource(R.string.setup_search)) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQuery("") }) {
                    Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.action_clear))
                }
            }
        },
    )
    val categories = remember { supportedServices.map { ServiceCategory.of(it.id) }.toSet() + ServiceCategory.ALL }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ServiceCategory.entries.filter { it in categories }) { option ->
            FilterChip(
                selected = category == option,
                onClick = { onCategory(if (category == option) ServiceCategory.ALL else option) },
                label = { Text(stringResource(option.labelRes)) },
            )
        }
    }
}

@Composable
private fun SupportedLinks(
    state: WebLinkState,
    onModeChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val modern = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    Text(stringResource(R.string.setup_supported), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(if (modern) R.string.setup_supported_help else R.string.setup_legacy))
    Row(
        modifier =
            Modifier.fillMaxWidth().toggleable(
                value = state.supportedOnly,
                enabled = !state.defaultBrowser || state.supportedOnly,
                role = Role.Switch,
                onValueChange = onModeChange,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.setup_only), Modifier.weight(1f))
        Switch(
            checked = state.supportedOnly,
            onCheckedChange = null,
            enabled = !state.defaultBrowser || state.supportedOnly,
        )
    }
    Text(
        stringResource(if (state.defaultBrowser) R.string.setup_switch_default else R.string.setup_only_help),
        style = MaterialTheme.typography.bodyMedium,
    )
    if (modern) {
        val status =
            when (state.allowed) {
                true -> R.string.setup_allowed
                false -> R.string.setup_disallowed
                null -> R.string.setup_unknown
            }
        Text(stringResource(status), color = MaterialTheme.colorScheme.primary)
    }
    TextButton(onClick = {
        if (!WebLinkSettings.openSettings(context)) context.showSettingsError()
    }) { Text(stringResource(R.string.setup_manage)) }
    Text(stringResource(R.string.setup_defaults_help), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun ServiceHosts(
    service: SupportedService,
    state: WebLinkState,
) {
    val context = LocalContext.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    val active = service.hosts.count(state::active)
    val label =
        if (state.allowed == null) {
            service.title
        } else {
            stringResource(R.string.setup_count, service.title, active, service.hosts.size)
        }
    TextButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(1f))
        Text(stringResource(if (expanded) R.string.setup_hide_hosts else R.string.setup_show_hosts))
    }
    if (expanded) {
        Text(stringResource(R.string.setup_probe_hint), style = MaterialTheme.typography.bodySmall)
        service.hosts.forEach { host ->
            val status =
                when (state.domains[host]) {
                    HostStatus.SELECTED -> R.string.setup_selected
                    HostStatus.VERIFIED -> R.string.setup_verified
                    HostStatus.UNSELECTED -> R.string.setup_unselected
                    else -> R.string.setup_unknown
                }
            TextButton(onClick = { context.checkDomain(host) }, modifier = Modifier.fillMaxWidth()) {
                Text(host, Modifier.weight(1f))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Text(stringResource(status))
            }
        }
    }
}

// Resolve an unscoped intent. Setting a package or an explicit component would bypass the user's
// choice. Unlike the end-to-end example below, this never sends a request to a third-party site.
private fun Context.checkDomain(host: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://$host/")).addCategory(Intent.CATEGORY_BROWSABLE)
    val target = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
    val result =
        if (target?.activityInfo?.packageName == packageName) R.string.setup_probe_self else R.string.setup_probe_other
    Toast.makeText(this, getString(result, host), Toast.LENGTH_LONG).show()
}

private fun Context.showSettingsError() {
    Toast.makeText(this, R.string.setup_settings_error, Toast.LENGTH_LONG).show()
}

@Composable
private fun DefaultBrowserSetup(state: WebLinkState) {
    val context = LocalContext.current
    Text(stringResource(R.string.setup_role), style = MaterialTheme.typography.titleMedium)
    if (state.supportedOnly) {
        Text(stringResource(R.string.setup_role_disabled))
        return
    }
    Text(stringResource(if (state.defaultBrowser) R.string.setup_default_active else R.string.setup_default_inactive))
    TextButton(onClick = {
        if (!state.defaultBrowser && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && context is BrowserRoleHost) {
            context.requestBrowserRole()
        } else {
            runCatching { context.startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)) }
                .onFailure { context.showSettingsError() }
        }
    }) { Text(stringResource(R.string.setup_request_role)) }
    Text(stringResource(R.string.setup_defaults), style = MaterialTheme.typography.titleMedium)
    TextButton(onClick = {
        runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_SETTINGS)) }
            .onFailure { context.showSettingsError() }
    }) { Text(stringResource(R.string.setup_open_defaults)) }
    DefaultBrowserTest()
}

@Composable
private fun DefaultBrowserTest() {
    val context = LocalContext.current
    val stage by SetupCheck.stage.collectAsState()
    TextButton(onClick = {
        SetupCheck.start()
        val opened =
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SetupCheck.SAMPLE_URL)))
            }.isSuccess
        if (!opened) SetupCheck.record(SetupCheck.SAMPLE_URL, SetupCheck.Stage.FAILED)
    }) { Text(stringResource(R.string.setup_try_link)) }
    if (stage == SetupCheck.Stage.IDLE) return
    Text(stringResource(R.string.setup_result), style = MaterialTheme.typography.titleMedium)
    if (stage >= SetupCheck.Stage.RECEIVED && stage != SetupCheck.Stage.FAILED) {
        Text(stringResource(R.string.setup_received))
    }
    if (stage >= SetupCheck.Stage.RESOLVED && stage != SetupCheck.Stage.FAILED) {
        Text(stringResource(R.string.setup_resolved))
    }
    when (stage) {
        SetupCheck.Stage.WAITING -> Text(stringResource(R.string.setup_waiting))
        SetupCheck.Stage.CHOOSER -> Text(stringResource(R.string.setup_chooser))
        SetupCheck.Stage.DELIVERED -> Text(stringResource(R.string.setup_delivered))
        SetupCheck.Stage.FAILED -> Text(stringResource(R.string.setup_failed))
        else -> Unit
    }
}
