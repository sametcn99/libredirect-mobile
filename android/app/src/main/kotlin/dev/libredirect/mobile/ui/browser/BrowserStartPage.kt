package dev.libredirect.mobile.ui.browser

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.libredirect.mobile.R
import dev.libredirect.mobile.settings.BrowserLayout
import dev.libredirect.mobile.ui.MainUiState
import dev.libredirect.mobile.ui.components.IconTile
import dev.libredirect.mobile.ui.components.Panel
import dev.libredirect.mobile.ui.components.PanelDivider
import dev.libredirect.mobile.ui.components.RowArrow
import kotlinx.coroutines.delay

private const val WALLPAPER_SHADING = 0.25f
private const val TITLE_SHADING = 0.30f
private const val TITLE_STOP = 0.52f
private const val PRIVATE_TINT = 0.12f
private const val CARD_TINT = 0.06f
internal const val DARK_SURFACE_THRESHOLD = 0.5f

data class StartPageActions(
    val onOpen: (String) -> Unit,
    val onSelectTab: (String) -> Unit,
    val onNewPrivateTab: () -> Unit,
    val onShowTabs: () -> Unit,
    val onRouting: () -> Unit,
    val onCustomize: () -> Unit,
    val onPinsChange: (List<String>) -> Unit,
)

/** Native content only. No startup page request, remote icons or speculative thumbnail loads. */
@Composable
fun BrowserStartPage(
    state: BrowserUiState,
    main: MainUiState,
    options: BrowserLayout,
    actions: StartPageActions,
    modifier: Modifier = Modifier,
) {
    val tab = state.activeTab ?: return
    if (tab.isIncognito) {
        PrivateStartPage(actions.onShowTabs, modifier)
        return
    }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var editing by remember(state.activeTabId) { mutableStateOf(false) }
    Box(
        modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (options.wallpaper) StartWallpaper(landscape)
        Column(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StartHeader(options, landscape, actions.onNewPrivateTab) { editing = true }
            if (options.shortcuts) {
                StartShortcuts(options.pinned, actions.onOpen) { editing = true }
            }
            if (options.recent) {
                val recent = remember(state.tabs, state.activeTabId) { state.resumeTabs() }
                if (recent.isNotEmpty()) RecentTabs(recent, actions)
            }
            RoutingSummary(main, options.metrics, actions.onRouting)
            StartLinks(state, main, options, actions.onOpen)
            FilledTonalButton(onClick = actions.onCustomize, modifier = Modifier.padding(vertical = 12.dp)) {
                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.start_customize), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
    if (editing) {
        StartShortcutDialog(
            pins = options.pinned,
            onSave = actions.onPinsChange,
            onDismiss = { editing = false },
        )
    }
}

@Composable
private fun StartLinks(
    state: BrowserUiState,
    main: MainUiState,
    options: BrowserLayout,
    onOpen: (String) -> Unit,
) {
    if (options.bookmarks && state.bookmarks.isNotEmpty()) {
        StartSection(stringResource(R.string.browser_bookmarks_title))
        Panel {
            state.bookmarks.take(START_LINK_LIMIT).forEachIndexed { index, bookmark ->
                if (index > 0) PanelDivider()
                StartLink(bookmark.title, bookmark.openUrl, onOpen)
            }
        }
    }
    if (options.frequent && main.historyLimit > 0) {
        val frequent = remember(state.history) { frequentSites(state.history) }
        if (frequent.isNotEmpty()) {
            StartSection(stringResource(R.string.start_frequent_sites))
            Panel {
                frequent.forEachIndexed { index, link ->
                    if (index > 0) PanelDivider()
                    StartLink(link.title, link.url, onOpen)
                }
            }
        }
    }
}

@Composable
private fun PrivateStartPage(
    showTabs: () -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(lerp(colors.surface, colors.primary, PRIVATE_TINT))
                .verticalScroll(rememberScrollState())
                .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painterResource(R.drawable.browser_start_private),
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(72.dp),
        )
        Text(
            stringResource(R.string.tab_switcher_incognito_badge),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 16.dp),
        )
        Text(
            stringResource(R.string.start_private_info),
            textAlign = TextAlign.Center,
            color = colors.onSurfaceVariant,
            modifier = Modifier.widthIn(max = 420.dp),
        )
        FilledTonalButton(onClick = showTabs, modifier = Modifier.padding(top = 12.dp)) {
            Text(stringResource(R.string.tab_switcher_title))
        }
    }
}

@Composable
private fun StartWallpaper(landscape: Boolean) {
    val background = MaterialTheme.colorScheme.surface
    Box(Modifier.fillMaxWidth().height(if (landscape) 144.dp else 225.dp)) {
        Image(
            painterResource(R.drawable.browser_start_night),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = WALLPAPER_SHADING),
                    TITLE_STOP to Color.Black.copy(alpha = TITLE_SHADING),
                    1f to background,
                ),
            ),
        )
    }
}

@Composable
private fun StartHeader(
    options: BrowserLayout,
    landscape: Boolean,
    onPrivate: () -> Unit,
    onEdit: () -> Unit,
) {
    val foreground = if (options.wallpaper) Color.White else MaterialTheme.colorScheme.onSurface
    val height =
        when {
            landscape -> 72.dp
            options.wallpaper -> 164.dp
            else -> 132.dp
        }
    val titlePadding =
        if (landscape) Modifier.padding(horizontal = 52.dp) else Modifier.padding(top = 52.dp, bottom = 32.dp)
    Box(Modifier.fillMaxWidth().heightIn(min = height)) {
        if (options.shortcuts) {
            IconButton(
                onClick = onEdit,
                modifier = Modifier.align(Alignment.TopStart).padding(top = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = stringResource(R.string.start_edit_shortcuts),
                    tint = foreground,
                )
            }
        }
        IconButton(
            onClick = onPrivate,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 8.dp),
        ) {
            Icon(
                painterResource(R.drawable.browser_start_private),
                contentDescription = stringResource(R.string.browser_menu_new_incognito_tab),
                tint = foreground,
                modifier = Modifier.background(foreground.copy(alpha = PRIVATE_TINT), CircleShape).padding(8.dp),
            )
        }
        Row(
            modifier = Modifier.align(Alignment.Center).then(titlePadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Image(painterResource(R.drawable.browser_start_mark), contentDescription = null)
            Text(
                stringResource(R.string.start_brand),
                fontWeight = FontWeight.Bold,
                color = foreground,
                style = MaterialTheme.typography.headlineLarge,
                letterSpacing = (-1).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StartSection(
    title: String,
    onAll: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (onAll != null) {
            TextButton(onClick = onAll) { Text(stringResource(R.string.start_all_tabs)) }
        }
    }
}

@Composable
private fun RecentTabs(
    tabs: List<BrowserTab>,
    actions: StartPageActions,
) {
    StartSection(stringResource(R.string.start_recent_tabs), actions.onShowTabs)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        tabs.forEach { tab ->
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { actions.onSelectTab(tab.id) },
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    val thumbnail = tab.thumbnail
                    if (thumbnail != null) {
                        Image(
                            bitmap = remember(thumbnail) { thumbnail.asImageBitmap() },
                            contentDescription = null,
                            modifier = Modifier.matchParentSize(),
                            alignment = Alignment.TopCenter,
                            contentScale = ContentScale.Crop,
                        )
                    }
                    SiteIcon(
                        tab,
                        size = if (thumbnail == null) 40.dp else 24.dp,
                        modifier =
                            if (thumbnail == null) Modifier else Modifier.align(Alignment.BottomStart).padding(8.dp),
                    )
                }
                LinkLabel(tab.title, tab.displayHost, Modifier.padding(horizontal = 12.dp, vertical = 10.dp))
            }
        }
    }
}

@Composable
private fun LinkLabel(
    title: String,
    host: String,
    modifier: Modifier,
) {
    Column(modifier) {
        Text(
            title.ifBlank { host },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (title.isNotBlank() && title != host) {
            Text(
                host,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StartLink(
    title: String,
    url: String,
    onOpen: (String) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable { onOpen(url) }
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Outlined.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        LinkLabel(title, BrowserTab.hostOf(url), Modifier.weight(1f))
        RowArrow()
    }
}

@Composable
private fun isPaused(until: Long): Boolean {
    val paused by produceState(until > System.currentTimeMillis(), until) {
        val remaining = until - System.currentTimeMillis()
        value = remaining > 0
        if (remaining > 0 && until != Long.MAX_VALUE) {
            delay(remaining)
            value = false
        }
    }
    return paused
}

@Composable
private fun RoutingSummary(
    main: MainUiState,
    showMetrics: Boolean,
    onClick: () -> Unit,
) {
    val paused = isPaused(main.pausedUntilEpochMillis)
    val title =
        when {
            !main.routingEnabled -> R.string.home_routing_disabled
            paused -> R.string.home_routing_paused
            else -> R.string.home_routing_active
        }
    val colors = MaterialTheme.colorScheme
    val active = main.routingEnabled && !paused
    val color =
        when {
            active -> colors.routingAccent
            paused -> colors.routingPaused
            else -> colors.onSurfaceVariant
        }
    Row(
        modifier =
            Modifier
                .padding(top = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(lerp(colors.surfaceContainerHigh, color, CARD_TINT))
                .clickable(onClick = onClick)
                .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconTile(if (active) Icons.Outlined.Security else Icons.Outlined.WarningAmber, color)
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            val stats = main.privacyStats
            Text(
                if (showMetrics && active) {
                    stringResource(R.string.start_routing_summary, stats.totalRedirects, stats.blockedRequests)
                } else {
                    stringResource(R.string.start_manage_routes)
                },
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            if (main.manifestErrorMessage != null) {
                Text(stringResource(R.string.home_manifest_error_title), color = colors.error)
            }
            if (main.updateAvailable != null) {
                Text(stringResource(R.string.home_update_available_title), color = colors.primary)
            }
        }
        RowArrow()
    }
}
