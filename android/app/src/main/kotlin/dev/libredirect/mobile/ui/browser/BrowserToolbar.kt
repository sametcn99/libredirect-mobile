package dev.libredirect.mobile.ui.browser

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import dev.libredirect.mobile.R
import dev.libredirect.mobile.redirect.LinkInspection
import dev.libredirect.mobile.settings.ToolbarShortcut
import kotlin.math.abs

private const val PROGRESS_MAX = 100f
private val gestureThreshold = 44.dp
private const val ROUTE_TINT = 0.10f
private const val ROUTE_ON_DARK = 0xFF77E1BE
private const val ROUTE_ON_LIGHT = 0xFF006A56

private const val PAUSED_ON_DARK = 0xFFFFC16A
private const val PAUSED_ON_LIGHT = 0xFF8D4C00
internal val ColorScheme.routingPaused: Color
    get() = Color(if (surface.luminance() < DARK_SURFACE_THRESHOLD) PAUSED_ON_DARK else PAUSED_ON_LIGHT)

internal val ColorScheme.routingAccent: Color
    get() = Color(if (surface.luminance() < DARK_SURFACE_THRESHOLD) ROUTE_ON_DARK else ROUTE_ON_LIGHT)

internal val ColorScheme.routingSurface: Color
    get() = lerp(surface, routingAccent, ROUTE_TINT)

data class BrowserDestinations(
    val onServices: () -> Unit,
    val onService: (String) -> Unit,
    val onSettings: () -> Unit,
    val onRouting: () -> Unit,
    val onInspect: (String) -> Unit,
    val inspect: suspend (String) -> LinkInspection,
    val onCustomize: () -> Unit,
)

internal val BrowserTab.hasBackAction: Boolean
    get() = canGoBack || returnToStart || (isStartPage && pageError)

internal val BrowserTab.hasPage: Boolean
    get() = !isStartPage && !pageError

internal val BrowserTab.mappedRedirect: RedirectNotice?
    get() = lastRedirect?.takeIf { hasPage && it.redirectedUrl == url }

internal val BrowserTab.inspectionAddress: String
    get() = routeSourceUrl ?: originalUrl?.takeIf { lastRedirect == null } ?: url

internal val BrowserTab.addressHost: String
    get() = url.toUri().encodedAuthority?.substringAfterLast('@')?.takeIf { it.isNotBlank() } ?: displayHost

@Composable
internal fun BrowserToolbar(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onEdit: () -> Unit,
    onSite: () -> Unit,
    onInspect: (String) -> Unit,
    onShare: () -> Unit,
) {
    val tab = state.activeTab ?: return
    val layout = state.layout
    val latestState by rememberUpdatedState(state)
    val gestures =
        if (layout.gestures) {
            Modifier.toolbarGestures(
                top = layout.top,
                onTabs = { viewModel.setTabsSheetVisible(true) },
                onStep = { next -> latestState.adjacentTabId(next)?.let(viewModel::selectTab) },
            )
        } else {
            Modifier
        }
    val actions: @Composable RowScope.() -> Unit = {
        if (layout.expanded) {
            if (layout.shortcut == ToolbarShortcut.BACK && tab.hasPage) {
                NewTabButton(tab, viewModel, highlighted = false)
            } else {
                IconButton(onClick = { viewModel.goBackActiveTab() }, enabled = tab.hasBackAction) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                }
            }
            IconButton(onClick = { viewModel.goForwardActiveTab() }, enabled = tab.canGoForward) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, stringResource(R.string.action_forward))
            }
        }
        ShortcutButton(state, viewModel, onShare) { onInspect(tab.inspectionAddress) }
        TabAndMenuButtons(state, viewModel)
    }
    Surface(
        modifier = Modifier.fillMaxWidth().then(gestures),
        color =
            if (tab.isIncognito) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
    ) {
        Column {
            if (!layout.top) LoadingBar(tab)
            Row(
                modifier = Modifier.padding(horizontal = if (layout.expanded) 12.dp else 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AddressDisplay(
                    tab = tab,
                    engine = state.searchEngine,
                    viewModel = viewModel,
                    onEdit = onEdit,
                    onSite = onSite,
                    onInspect = { onInspect("") },
                    modifier = Modifier.weight(1f),
                )
                if (!layout.expanded) actions()
            }
            if (layout.expanded) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions,
                )
            }
            if (layout.top) LoadingBar(tab)
        }
    }
}

private fun Modifier.toolbarGestures(
    top: Boolean,
    onTabs: () -> Unit,
    onStep: (Boolean) -> Unit,
): Modifier =
    pointerInput(top) {
        val threshold = gestureThreshold.toPx()
        var delta = Offset.Zero
        detectDragGestures(
            onDragStart = { delta = Offset.Zero },
            onDrag = { change, drag ->
                change.consume()
                delta += drag
            },
            onDragEnd = {
                if (abs(delta.x) > abs(delta.y) && abs(delta.x) >= threshold) {
                    onStep(delta.x < 0)
                } else if ((if (top) delta.y else -delta.y) >= threshold && abs(delta.y) > abs(delta.x)) {
                    onTabs()
                }
            },
        )
    }

@Composable
private fun LoadingBar(tab: BrowserTab) {
    val progress by animateFloatAsState(targetValue = tab.progress / PROGRESS_MAX, label = "pageLoadProgress")
    Box(Modifier.fillMaxWidth().height(2.dp)) {
        if (tab.isLoading) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
    }
}

@Composable
private fun AddressDisplay(
    tab: BrowserTab,
    engine: SearchEngine,
    viewModel: BrowserViewModel,
    onEdit: () -> Unit,
    onSite: () -> Unit,
    onInspect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!tab.hasPage) {
            EngineButton(engine, tab.isIncognito) { viewModel.setSearchEngineDialogVisible(true) }
        } else {
            SiteButton(tab, onSite)
        }
        Box(
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable(onClick = onEdit),
            contentAlignment = if (tab.hasPage) Alignment.Center else Alignment.CenterStart,
        ) {
            Text(
                text = if (tab.isStartPage) stringResource(R.string.chrome_search_hint) else tab.addressHost,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                fontWeight = if (tab.isStartPage) FontWeight.Normal else FontWeight.Medium,
                textAlign = if (tab.isStartPage) TextAlign.Start else TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        when {
            tab.isStartPage ->
                IconButton(onClick = onInspect) {
                    Icon(Icons.Default.Link, stringResource(R.string.inspect_title))
                }
            tab.isLoading ->
                IconButton(onClick = viewModel::stopActiveTab) {
                    Icon(Icons.Default.Close, stringResource(R.string.action_stop))
                }
            else ->
                IconButton(onClick = viewModel::reloadActiveTab) {
                    Icon(Icons.Default.Refresh, stringResource(R.string.action_reload))
                }
        }
    }
}

@Composable
private fun EngineButton(
    engine: SearchEngine,
    privateTab: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(R.string.chrome_search_with, engine.displayName)
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!privateTab && engine == SearchEngine.DUCKDUCKGO) {
                Icon(
                    painter = painterResource(R.drawable.browser_engine_duckduckgo),
                    contentDescription = label,
                    modifier = Modifier.size(22.dp),
                    tint = Color.Unspecified,
                )
            } else {
                Icon(
                    if (privateTab) Icons.Outlined.PrivacyTip else Icons.Outlined.Search,
                    label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun SiteButton(
    tab: BrowserTab,
    onClick: () -> Unit,
) {
    val secure = tab.isSecure
    val routed = tab.mappedRedirect != null
    val security = stringResource(if (secure) R.string.browser_secure_connection else R.string.browser_not_secure)
    IconButton(onClick = onClick) {
        Icon(
            imageVector =
                when {
                    !secure -> Icons.Outlined.LockOpen
                    routed -> Icons.Outlined.Shield
                    else -> Icons.Default.Lock
                },
            tint =
                when {
                    !secure -> MaterialTheme.colorScheme.error
                    routed -> MaterialTheme.colorScheme.routingAccent
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
            contentDescription = stringResource(R.string.chrome_site_security, security),
        )
    }
}

@Composable
private fun ShortcutButton(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onShare: () -> Unit,
    onInspect: () -> Unit,
) {
    val tab = state.activeTab ?: return
    val shortcut =
        when {
            !tab.hasPage -> ToolbarShortcut.NEW_TAB
            state.layout.shortcut == ToolbarShortcut.BOOKMARK && tab.isIncognito -> ToolbarShortcut.NEW_TAB
            else -> state.layout.shortcut
        }
    when (shortcut) {
        ToolbarShortcut.NEW_TAB -> NewTabButton(tab, viewModel, highlighted = state.layout.expanded)
        ToolbarShortcut.HOME ->
            IconButton(onClick = viewModel::goHome) {
                Icon(Icons.Outlined.Home, stringResource(R.string.action_home))
            }
        ToolbarShortcut.SHARE ->
            IconButton(onClick = onShare) {
                Icon(Icons.Default.Share, stringResource(R.string.browser_menu_share_page))
            }
        ToolbarShortcut.BOOKMARK ->
            IconButton(onClick = viewModel::toggleBookmarkActivePage) {
                val saved = state.isCurrentPageBookmarked
                Icon(
                    if (saved) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                    stringResource(
                        if (saved) R.string.browser_action_remove_bookmark else R.string.browser_action_bookmark,
                    ),
                )
            }
        ToolbarShortcut.INSPECT ->
            IconButton(onClick = onInspect) {
                Icon(Icons.Default.Link, stringResource(R.string.inspect_title))
            }
        ToolbarShortcut.BACK ->
            IconButton(onClick = { viewModel.goBackActiveTab() }, enabled = tab.hasBackAction) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
            }
    }
}

@Composable
private fun TabAndMenuButtons(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
) {
    val isPrivate = state.activeTab?.isIncognito == true
    val count = state.tabs.count { it.isIncognito == isPrivate }
    val tabsDescription =
        stringResource(if (isPrivate) R.string.chrome_private_tabs else R.string.browser_tabs_fmt, count)
    IconButton(
        onClick = { viewModel.setTabsSheetVisible(true) },
        modifier = Modifier.semantics { contentDescription = tabsDescription },
    ) {
        TabCountBadge(count = count)
    }
    IconButton(onClick = { viewModel.setMenuSheetVisible(true) }) {
        BadgedBox(
            badge = {
                if (state.activeDownloadCount > 0) Badge { Text(state.activeDownloadCount.toString()) }
            },
        ) {
            Icon(Icons.Default.MoreVert, stringResource(R.string.action_menu))
        }
    }
}

@Composable
private fun NewTabButton(
    tab: BrowserTab,
    viewModel: BrowserViewModel,
    highlighted: Boolean,
) {
    IconButton(
        onClick = { if (tab.isIncognito) viewModel.openIncognitoTab() else viewModel.openNewTab() },
        modifier =
            Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (highlighted) {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    } else {
                        Color.Transparent
                    },
                ),
    ) {
        val label =
            if (tab.isIncognito) R.string.browser_menu_new_incognito_tab else R.string.browser_menu_new_tab
        Icon(Icons.Default.Add, stringResource(label))
    }
}
