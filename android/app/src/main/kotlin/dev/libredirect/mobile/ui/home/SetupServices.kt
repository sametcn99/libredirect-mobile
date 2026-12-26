@file:OptIn(ExperimentalLayoutApi::class)

package dev.libredirect.mobile.ui.home

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import dev.libredirect.mobile.R
import dev.libredirect.mobile.redirect.HostStatus
import dev.libredirect.mobile.redirect.SupportedService
import dev.libredirect.mobile.redirect.WebLinkState
import dev.libredirect.mobile.redirect.supportedServices
import dev.libredirect.mobile.ui.browser.routingAccent
import dev.libredirect.mobile.ui.browser.routingSurface
import dev.libredirect.mobile.ui.components.FilterOption
import dev.libredirect.mobile.ui.components.SearchField
import dev.libredirect.mobile.ui.components.SectionHeading
import dev.libredirect.mobile.ui.components.ServiceMonogram
import dev.libredirect.mobile.ui.services.ServiceCategory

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
internal fun ServiceFilters(
    count: Int,
    query: String,
    onQuery: (String) -> Unit,
    category: ServiceCategory,
    onCategory: (ServiceCategory) -> Unit,
) {
    val focus = LocalFocusManager.current
    val categories = remember { supportedServices.map { ServiceCategory.of(it.id) }.toSet() + ServiceCategory.ALL }
    SectionHeading(
        stringResource(R.string.setup_directory),
        modifier = Modifier.padding(vertical = 12.dp),
        count = count,
    )
    SearchField(query, onQuery, stringResource(R.string.setup_search))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
        items(ServiceCategory.entries.filter { it in categories }) { option ->
            val selected = category == option
            FilterOption(selected, stringResource(option.labelRes)) {
                focus.clearFocus()
                onCategory(if (selected) ServiceCategory.ALL else option)
            }
        }
    }
}

@Composable
internal fun NoMatchingServices(onReset: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            Icons.Outlined.SearchOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(32.dp),
        )
        Text(stringResource(R.string.setup_no_matches), style = MaterialTheme.typography.titleSmall)
        TextButton(onClick = onReset) { Text(stringResource(R.string.setup_reset)) }
    }
}

@Composable
internal fun ServiceHosts(
    service: SupportedService,
    state: WebLinkState,
) {
    var expanded by rememberSaveable(service.id) { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val active = service.hosts.count(state::active)
    val colors = MaterialTheme.colorScheme
    val toggle = stringResource(if (expanded) R.string.setup_hide_hosts else R.string.setup_show_hosts)
    Surface(shape = RoundedCornerShape(16.dp), color = colors.surfaceContainer) {
        Column {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = toggle) {
                            focus.clearFocus()
                            expanded = !expanded
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ServiceMonogram(service.title)
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        service.title,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.align(Alignment.CenterVertically).padding(end = 8.dp),
                    )
                    if (state.allowed != null) {
                        Surface(
                            color = if (active > 0) colors.routingSurface else colors.surfaceContainerHighest,
                            shape = RoundedCornerShape(8.dp),
                        ) {
                            Text(
                                stringResource(R.string.setup_count, active, service.hosts.size),
                                modifier = Modifier.padding(vertical = 4.dp, horizontal = 8.dp),
                                color = if (active > 0) colors.routingAccent else colors.onSurfaceVariant,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                )
            }
            if (expanded) {
                HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                Text(
                    stringResource(R.string.setup_probe_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )
                service.hosts.forEach { host -> DomainRow(host, state) }
            }
        }
    }
}

@Composable
private fun DomainRow(
    host: String,
    state: WebLinkState,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val status =
        when (state.domains[host]) {
            HostStatus.SELECTED -> R.string.setup_selected
            HostStatus.VERIFIED -> R.string.setup_verified
            HostStatus.UNSELECTED -> R.string.setup_unselected
            else -> R.string.setup_unknown
        }
    FlowRow(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { context.checkDomain(host) }
                .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Text(
            host,
            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.CenterVertically).padding(end = 8.dp),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Text(
                stringResource(status),
                modifier = Modifier.align(Alignment.CenterVertically),
                style = MaterialTheme.typography.labelMedium,
                color = if (state.active(host)) colors.routingAccent else colors.onSurfaceVariant,
            )
        }
    }
}

// Resolve without an explicit package so the Android default is honored. No page is opened.
private fun Context.checkDomain(host: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://$host/")).addCategory(Intent.CATEGORY_BROWSABLE)
    val target = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
    val result =
        if (target?.activityInfo?.packageName == packageName) R.string.setup_probe_self else R.string.setup_probe_other
    Toast.makeText(this, getString(result, host), Toast.LENGTH_LONG).show()
}
