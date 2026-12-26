package dev.libredirect.mobile.ui.browser

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.libredirect.mobile.R
import dev.libredirect.mobile.ui.components.Panel
import dev.libredirect.mobile.ui.components.PanelDivider
import dev.libredirect.mobile.ui.components.SectionHeading
import dev.libredirect.mobile.ui.components.ServiceMonogram

@Composable
internal fun ServiceMatches(
    results: List<ServiceSuggestion>,
    target: AddressInput,
    onOpen: (String) -> Unit,
    onFill: (String) -> Unit,
    onService: (String) -> Unit,
) {
    SectionHeading(stringResource(R.string.nav_services), Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
    Panel(Modifier.padding(horizontal = 16.dp)) {
        results.forEachIndexed { index, result ->
            if (index > 0) PanelDivider()
            val service = result.service
            val host = result.host
            val settings = { onService(service.routeId) }
            val site = if (target.kind == AddressKind.WEB) target.value else host?.let { "https://$it" }
            val frontend = service.frontends.find { it.id == service.selectedFrontendId }?.name
            val detail =
                when {
                    !service.enabled -> stringResource(R.string.service_status_disabled)
                    frontend != null -> frontend
                    else -> stringResource(R.string.address_settings)
                }
            Row(
                Modifier.fillMaxWidth()
                    .clickable { if (site != null) onOpen(site) else settings() }
                    .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ServiceMonogram(service.name)
                Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        service.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        listOfNotNull(host, detail).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = settings) {
                    Icon(
                        Icons.Default.Tune,
                        stringResource(R.string.chrome_service_rule, service.name),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                if (host != null && target.kind != AddressKind.WEB) FillButton { onFill(host) }
            }
        }
    }
}

@Composable
internal fun PageMatch(
    page: PageSuggestion,
    query: String,
    onFill: (String) -> Unit,
    onOpen: () -> Unit,
) {
    val (icon, label) =
        when (page.source) {
            SuggestionSource.TAB -> Icons.Outlined.Tab to R.string.address_switch
            SuggestionSource.BOOKMARK -> Icons.Default.Bookmark to R.string.address_bookmark
            SuggestionSource.HISTORY -> Icons.Outlined.History to R.string.address_history
        }
    Row(
        Modifier.fillMaxWidth()
            .clickable(onClick = onOpen)
            .heightIn(min = 64.dp)
            .padding(start = 22.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val title = page.title.takeUnless { it.isBlank() || it == page.url } ?: BrowserTab.hostOf(page.url)
            HighlightedLabel(title, query)
            HighlightedLabel(stringResource(label) + " · " + page.url.removePrefix("https://"), query, subtitle = true)
        }
        FillButton { onFill(page.url) }
    }
}

@Composable
private fun FillButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.Default.NorthWest, stringResource(R.string.address_fill), tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun HighlightedLabel(text: String, query: String, subtitle: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val start = text.indexOf(query, ignoreCase = true)
    Text(
        buildAnnotatedString {
            append(text)
            if (query.isNotEmpty() && start >= 0) {
                addStyle(SpanStyle(color = colors.primary, fontWeight = FontWeight.Bold), start, start + query.length)
            }
        },
        style = if (subtitle) MaterialTheme.typography.bodySmall else MaterialTheme.typography.titleSmall,
        color = if (subtitle) colors.onSurfaceVariant else colors.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
