package dev.libredirect.mobile.ui.browser

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.libredirect.mobile.R
import dev.libredirect.mobile.browser.BrowserLauncher
import dev.libredirect.mobile.core.routing.TraceReason
import dev.libredirect.mobile.core.url.UrlParser
import dev.libredirect.mobile.redirect.LinkInspection
import dev.libredirect.mobile.settings.OriginalFallback
import dev.libredirect.mobile.ui.components.Panel
import dev.libredirect.mobile.ui.components.PanelDivider
import dev.libredirect.mobile.ui.components.PreferenceRow
import dev.libredirect.mobile.ui.settings.SettingsChoice

@Composable
internal fun LinkDetails(
    result: LinkInspection,
    viewModel: BrowserViewModel,
    privateTab: Boolean,
    onDismiss: () -> Unit,
    tab: BrowserTab? = null,
) {
    val context = LocalContext.current
    val notice = tab?.mappedRedirect
    val changed = result.cleaned != result.original
    val options = tab?.let { viewModel.currentInstanceOptions(it) }

    fun openUnchanged() {
        if (viewModel.openOriginalOnce(result.original)) {
            onDismiss()
        } else {
            Toast.makeText(context, R.string.redirect_no_browser, Toast.LENGTH_SHORT).show()
        }
    }

    if (options != null) {
        CurrentPageActions(
            options = options,
            onSwitch = {
                onDismiss()
                viewModel.openInstancePickerIfAvailable()
            },
            onOriginal = ::openUnchanged,
        )
    }
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RoutingDecision(result, notice)
            HorizontalDivider()
            if (changed) {
                val incoming =
                    if (result.original == tab?.url) R.string.chrome_destination else R.string.inspect_original
                AddressValue(incoming, result.original) {
                    IconButton(onClick = { viewModel.copyLinkToClipboard(result.original) }) {
                        Icon(Icons.Default.ContentCopy, stringResource(R.string.browser_menu_copy_original))
                    }
                }
            }
            val label =
                when {
                    changed -> R.string.inspect_cleaned
                    tab?.url == result.original -> R.string.chrome_destination
                    else -> R.string.inspect_original
                }
            AddressValue(label, result.cleaned) {
                IconButton(onClick = { viewModel.copyLinkToClipboard(result.cleaned) }) {
                    Icon(Icons.Default.ContentCopy, stringResource(R.string.inspect_copy))
                }
                if (!privateTab) {
                    IconButton(onClick = {
                        context.shareUrl(result.cleaned, context.getString(R.string.browser_share_link_title))
                    }) {
                        Icon(Icons.Default.Share, stringResource(R.string.inspect_share))
                    }
                }
            }
            DestinationAddresses(result, tab)
            CleanupSummary(result)
        }
    }

    if (privateTab) {
        // Always stay in the private profile. Do not send its URLs to Android intents.
        MenuRow(Icons.AutoMirrored.Filled.OpenInNew, stringResource(R.string.inspect_open), {
            onDismiss()
            viewModel.navigateActiveTab(result.original)
        })
        if (options == null) {
            TextButton(onClick = ::openUnchanged) { Text(stringResource(R.string.inspect_unmodified)) }
        }
    } else {
        OpeningOptions(
            result = result,
            onDismiss = onDismiss,
            currentPage = tab != null,
            hasQuickAction = options != null,
            openInTab = ::openUnchanged,
        )
    }
}

@Composable
private fun CurrentPageActions(
    options: InstanceAlternatives,
    onSwitch: () -> Unit,
    onOriginal: () -> Unit,
) {
    val current = options.instances.getOrNull(options.currentIndex)?.let(BrowserTab::hostOf)
    Panel(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        PreferenceRow(
            icon = Icons.Default.SwapHoriz,
            title = stringResource(R.string.chrome_instance),
            subtitle = listOfNotNull(options.frontendName, current).joinToString(" · "),
            modifier = Modifier.clickable(onClick = onSwitch),
        )
        PanelDivider()
        PreferenceRow(
            icon = Icons.Default.Link,
            title = stringResource(R.string.inspect_unmodified),
            modifier = Modifier.clickable(onClick = onOriginal),
        )
    }
}

@Composable
private fun DestinationAddresses(
    result: LinkInspection,
    tab: BrowserTab?,
) {
    // Re-evaluating a rule may pick another instance. Never present that as the page being viewed.
    if (tab != null && tab.url != result.cleaned && tab.url != result.original) {
        AddressValue(R.string.chrome_destination, tab.url)
    }
    result.destination?.takeIf { it != result.cleaned && it != tab?.url && it != result.original }?.let {
        AddressValue(if (tab == null) R.string.inspect_destination else R.string.chrome_preview_destination, it)
    }
}

@Composable
private fun AddressValue(
    label: Int,
    value: String,
    actions: @Composable () -> Unit = {},
) {
    var expanded by remember(value) { mutableStateOf(false) }
    var overflows by remember(value) { mutableStateOf(false) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            actions()
            if (overflows) {
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        stringResource(if (expanded) R.string.chrome_collapse_url else R.string.chrome_toggle_url),
                    )
                }
            }
        }
        SelectionContainer {
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (!expanded) overflows = it.hasVisualOverflow },
            )
        }
    }
}

@Composable
private fun CleanupSummary(result: LinkInspection) {
    val trace = result.trace
    if (trace.strippedParams > 0 || trace.unwrappedLayers > 0 || result.removedParameters.isNotEmpty()) {
        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.routingSurface) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val steps =
                    listOfNotNull(
                        trace.strippedParams.takeIf { it > 0 }?.let { stringResource(R.string.inspect_steps, it) },
                        trace.unwrappedLayers.takeIf { it > 0 }?.let { stringResource(R.string.inspect_layers, it) },
                    )
                Text(
                    steps.joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.routingAccent,
                )
                if (result.removedParameters.isNotEmpty()) {
                    Text(result.removedParameters.joinToString(), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
internal fun ExpandableSiteRow(
    icon: ImageVector,
    label: String,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 22.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Icon(
            if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

private fun Context.launchLink(
    result: LinkInspection,
    original: Boolean,
    target: String?,
): Boolean {
    val url = if (original) result.original else result.destination
    val launched =
        url != null && UrlParser.parse(url)?.scheme in setOf("http", "https") &&
            BrowserLauncher(this).launch(
                this,
                url,
                target ?: result.targetPackage,
                result.redirectInfo().takeUnless { original },
            )
    if (!launched) Toast.makeText(this, R.string.redirect_no_browser, Toast.LENGTH_SHORT).show()
    return launched
}

private fun showUnchangedOption(hasQuickAction: Boolean, target: String?): Boolean =
    !hasQuickAction || (target != null && target != BrowserLauncher.IN_APP_BROWSER_PACKAGE)

@Composable
private fun OpeningOptions(
    result: LinkInspection,
    onDismiss: () -> Unit,
    currentPage: Boolean,
    hasQuickAction: Boolean,
    openInTab: () -> Unit,
) {
    val context = LocalContext.current
    var expanded by remember(result) { mutableStateOf(!currentPage) }
    var target by remember(result) { mutableStateOf<String?>(null) }

    fun open(original: Boolean) {
        val inApp = (target ?: result.targetPackage) == BrowserLauncher.IN_APP_BROWSER_PACKAGE
        val useCurrentTab = inApp || (target == null && currentPage)
        if (original && useCurrentTab) {
            openInTab()
            return
        }
        if (context.launchLink(result, original, target)) onDismiss()
    }

    ExpandableSiteRow(
        icon = Icons.AutoMirrored.Filled.OpenInNew,
        label = stringResource(R.string.chrome_open_options),
        expanded = expanded,
        onClick = { expanded = !expanded },
    )
    if (expanded) {
        val launchUrl = result.destination ?: result.original
        val targets = remember(launchUrl) { BrowserLauncher(context).installedTargets(launchUrl) }
        val choices = mutableMapOf<String?, String>(null to stringResource(R.string.link_target_default))
        targets.forEach { choices[it.packageName] = it.label }
        choices[BrowserLauncher.ASK_PACKAGE] = stringResource(R.string.link_target_ask)
        val preferred = result.targetPackage
        if (preferred != null) {
            val name = choices[preferred] ?: preferred
            choices[null] = stringResource(R.string.link_target_default) + " · " + name
        }
        SettingsChoice(stringResource(R.string.inspect_one_time_target), choices, target) { target = it }
        Column(Modifier.padding(horizontal = 12.dp)) {
            TextButton(onClick = { open(false) }, enabled = result.destination != null) {
                Text(stringResource(R.string.inspect_open))
            }
            if (showUnchangedOption(hasQuickAction, target)) {
                TextButton(onClick = { open(true) }) { Text(stringResource(R.string.inspect_unmodified)) }
            }
        }
    }
}

@Suppress("CyclomaticComplexMethod")
@Composable
private fun RoutingDecision(
    result: LinkInspection,
    notice: RedirectNotice?,
) {
    val trace = result.trace
    val decision =
        when (trace.reason) {
            TraceReason.NONE -> R.string.inspect_redirect
            TraceReason.NO_ROUTE -> R.string.inspect_no_route
            TraceReason.NO_INSTANCE, TraceReason.INSTANCE_COOLDOWN -> R.string.inspect_no_instance
            TraceReason.UNSUPPORTED_LINK_SHAPE -> R.string.inspect_unsupported
            TraceReason.SIGNED_QUERY -> R.string.inspect_signed
            TraceReason.EXCEPTION_MATCHED -> R.string.inspect_exception
            TraceReason.ROUTE_DISABLED, TraceReason.ROUTING_DISABLED -> R.string.inspect_disabled
            TraceReason.PAUSED -> R.string.home_routing_paused
            TraceReason.NOT_ELIGIBLE -> R.string.home_quick_link_error
            TraceReason.STRATEGY_PASSTHROUGH, TraceReason.TARGET_UNCHANGED -> R.string.chrome_unchanged
        }
    if (notice != null) {
        Text(
            stringResource(R.string.browser_redirect_from_to_fmt, notice.serviceName, notice.frontendName),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.routingAccent,
        )
    }
    if (notice == null || trace.reason != TraceReason.NONE) {
        Text(stringResource(decision), style = MaterialTheme.typography.titleSmall)
    }
    if (trace.routeId != null && notice == null) {
        Text(
            listOfNotNull(trace.routeId, trace.frontendId).joinToString(" / "),
            style = MaterialTheme.typography.bodySmall,
        )
    }
    if (result.fallback == OriginalFallback.BLOCK) {
        Text(stringResource(R.string.original_fallback_blocked), color = MaterialTheme.colorScheme.error)
    }
}
