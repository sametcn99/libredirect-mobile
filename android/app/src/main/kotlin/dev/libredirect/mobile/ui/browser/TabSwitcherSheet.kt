@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)

package dev.libredirect.mobile.ui.browser

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.libredirect.mobile.R

private const val LARGE_FONT_SCALE = 1.4f

data class TabSwitcherActions(
    val onTabSelect: (String) -> Unit,
    val onTabClose: (String) -> Unit,
    val onNewTab: () -> Unit,
    val onNewIncognitoTab: () -> Unit,
    val onCloseTabs: (Set<String>) -> Unit,
    val onAssignGroup: (String, String?) -> Unit,
    val onDismiss: () -> Unit,
)

private data class CloseRequest(
    val title: Int,
    val ids: Set<String>,
)

@Composable
internal fun SecureBrowserWindow() {
    val window = (LocalContext.current as? Activity)?.window ?: return
    DisposableEffect(window) {
        val flag = WindowManager.LayoutParams.FLAG_SECURE
        val alreadySecure = window.attributes.flags and flag != 0
        if (!alreadySecure) window.addFlags(flag)
        onDispose { if (!alreadySecure) window.clearFlags(flag) }
    }
}

@Composable
fun TabSwitcherSheet(
    tabs: List<BrowserTab>,
    activeTabId: String,
    actions: TabSwitcherActions,
) {
    var privateMode by remember { mutableStateOf(tabs.firstOrNull { it.id == activeTabId }?.isIncognito == true) }
    val privateCount = tabs.count { it.isIncognito }
    val tray = remember(tabs, privateMode) { TabTray(tabs, privateMode) }
    // Queries, group names and private UI state must not enter saved instance state.
    key(privateMode) {
        var query by remember { mutableStateOf<String?>(null) }
        var order by remember { mutableStateOf(TabOrder.RECENT) }
        var group by remember { mutableStateOf<String?>(null) }
        var editId by remember { mutableStateOf<String?>(null) }
        var request by remember { mutableStateOf<CloseRequest?>(null) }
        val activeGroup = group?.takeIf { it in tray.groups }
        val visible = remember(tray, order, activeGroup, query) { tray.visible(order, activeGroup, query.orEmpty()) }
        val dismiss: () -> Unit = { if (query == null) actions.onDismiss() else query = null }
        val closeOthers: (String) -> Unit = { keepId ->
            request = CloseRequest(R.string.tab_switcher_close_others, tray.closeTargets(keepId))
        }
        val closeAllTitle = if (privateMode) R.string.tray_close_private else R.string.tray_close_normal

        BackHandler(onBack = dismiss)
        if (privateMode && tabs.none { it.id == activeTabId && it.isIncognito }) SecureBrowserWindow()
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.safeDrawingPadding().padding(horizontal = 16.dp)) {
                TrayHeader(
                    query = query,
                    onQuery = { query = it },
                    activeId = activeTabId.takeIf { id -> visible.any { it.id == id } },
                    canCloseOthers = tray.profile.size > 1,
                    canCloseAll = tray.profile.isNotEmpty(),
                    closeAllTitle = closeAllTitle,
                    onCloseAll = { request = CloseRequest(closeAllTitle, tray.closeTargets()) },
                    onCloseOthers = closeOthers,
                    onGroup = { editId = it },
                )
                val largeFont = LocalDensity.current.fontScale > LARGE_FONT_SCALE
                key(activeGroup, order) {
                    LazyVerticalGrid(
                        modifier = Modifier.weight(1f),
                        columns = GridCells.Adaptive(if (largeFont) 216.dp else 136.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 8.dp),
                    ) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ProfileSelector(
                                privateMode = privateMode,
                                normalCount = tabs.size - privateCount,
                                privateCount = privateCount,
                                onChange = { privateMode = it },
                            )
                        }
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            TrayFilters(
                                groups = tray.groups,
                                activeGroup = activeGroup,
                                order = order,
                                onGroup = { group = it },
                                onOrder = { order = it },
                            )
                        }
                        if (visible.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                val empty =
                                    if (tray.profile.isEmpty()) R.string.tray_empty else R.string.tray_no_matches
                                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                                    Text(stringResource(empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        items(visible, key = BrowserTab::id) { tab ->
                            SwipeableTabCard(
                                tab = tab,
                                isActive = tab.id == activeTabId,
                                canCloseOthers = tray.profile.size > 1,
                                onSelect = { actions.onTabSelect(tab.id) },
                                onClose = { actions.onTabClose(tab.id) },
                                onGroup = { editId = tab.id },
                                onCloseOthers = { closeOthers(tab.id) },
                            )
                        }
                    }
                }
                if (query == null) TrayFooter(privateMode, actions)
            }
        }
        tray.profile.firstOrNull { it.id == editId }?.let { target ->
            TabGroupDialog(
                initialGroup = target.group,
                groups = tray.groups,
                onSave = {
                    actions.onAssignGroup(target.id, it)
                    editId = null
                },
                onDismiss = { editId = null },
            )
        }
        request?.let { pending ->
            CloseTabsDialog(
                request = pending,
                privateMode = privateMode,
                onConfirm = {
                    request = null
                    actions.onCloseTabs(pending.ids)
                },
                onDismiss = { request = null },
            )
        }
    }
}

@Composable
private fun TrayHeader(
    query: String?,
    onQuery: (String?) -> Unit,
    activeId: String?,
    canCloseOthers: Boolean,
    canCloseAll: Boolean,
    closeAllTitle: Int,
    onCloseAll: () -> Unit,
    onCloseOthers: (String) -> Unit,
    onGroup: (String) -> Unit,
) {
    if (query != null) {
        val requester = remember { FocusRequester() }
        OutlinedTextField(
            value = query,
            shape = RoundedCornerShape(16.dp),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            onValueChange = onQuery,
            singleLine = true,
            label = { Text(stringResource(R.string.tray_search)) },
            modifier = Modifier.fillMaxWidth().focusRequester(requester),
            trailingIcon = {
                IconButton(onClick = { onQuery(null) }) {
                    Icon(Icons.Default.Close, stringResource(R.string.action_close))
                }
            },
        )
        LaunchedEffect(Unit) { requester.requestFocus() }
        return
    }
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.tray_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onQuery("") }) {
            Icon(Icons.Default.Search, stringResource(R.string.tray_search))
        }
        if (canCloseAll) {
            TabOptions(
                onGroup = activeId?.let { { onGroup(it) } },
                onCloseOthers = activeId?.takeIf { canCloseOthers }?.let { { onCloseOthers(it) } },
                onCloseAll = onCloseAll,
                closeAllTitle = closeAllTitle,
            )
        }
    }
}

@Composable
private fun TabOptions(
    onGroup: (() -> Unit)?,
    onCloseOthers: (() -> Unit)?,
    onCloseAll: (() -> Unit)? = null,
    closeAllTitle: Int = R.string.tab_switcher_close_all,
    label: String? = null,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = {
                if (onGroup != null && onCloseOthers == null && onCloseAll == null) onGroup() else open = true
            },
        ) {
            if (label == null) {
                Icon(Icons.Default.MoreVert, stringResource(R.string.tray_options))
            } else {
                Icon(
                    imageVector = Icons.Outlined.Folder,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier =
                        Modifier
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp))
                            .padding(8.dp)
                            .size(18.dp),
                )
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            listOf(
                R.string.tab_switcher_group_add to onGroup,
                R.string.tab_switcher_close_others to onCloseOthers,
                closeAllTitle to onCloseAll,
            ).forEach { (title, callback) ->
                if (callback != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(title)) },
                        onClick = {
                            open = false
                            callback()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileSelector(
    privateMode: Boolean,
    normalCount: Int,
    privateCount: Int,
    onChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(colors.surfaceContainerHigh, RoundedCornerShape(16.dp))
                .padding(4.dp)
                .selectableGroup(),
    ) {
        listOf(false, true).forEach { isPrivate ->
            val chosen = isPrivate == privateMode
            val label =
                if (isPrivate) {
                    stringResource(R.string.tray_private, privateCount)
                } else {
                    stringResource(R.string.tray_normal, normalCount)
                }
            Row(
                modifier =
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (chosen) colors.primaryContainer else colors.surfaceContainerHigh)
                        .selectable(selected = chosen, onClick = { onChange(isPrivate) }, role = Role.Tab)
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                val tint = if (chosen) colors.onPrimaryContainer else colors.onSurfaceVariant
                if (LocalDensity.current.fontScale <= LARGE_FONT_SCALE) {
                    if (isPrivate) {
                        Icon(painterResource(R.drawable.browser_start_private), null, Modifier.size(18.dp), tint)
                    } else {
                        Icon(Icons.Outlined.Tab, null, Modifier.size(18.dp), tint)
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Text(label, color = tint, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun TrayFilters(
    groups: List<String>,
    activeGroup: String?,
    order: TabOrder,
    onGroup: (String?) -> Unit,
    onOrder: (TabOrder) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (groups.isEmpty()) {
            Text(
                stringResource(R.string.tab_switcher_title),
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge,
            )
        } else {
            val allGroups = stringResource(R.string.tray_all_groups)
            Box(Modifier.weight(1f)) {
                FilterMenu(
                    icon = Icons.Default.ExpandMore,
                    label = activeGroup ?: allGroups,
                    options = listOf(null to allGroups) + groups.map { it to it },
                    onSelect = onGroup,
                )
            }
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            val options =
                listOf(
                    TabOrder.RECENT to stringResource(R.string.tab_switcher_sort_recent),
                    TabOrder.OPENED to stringResource(R.string.tab_switcher_sort_order),
                    TabOrder.GROUP to stringResource(R.string.tray_groups),
                )
            FilterMenu(
                icon = Icons.AutoMirrored.Filled.Sort,
                label = options.first { it.first == order }.second,
                options = options,
                onSelect = onOrder,
            )
        }
    }
}

@Composable
private fun <T> FilterMenu(
    icon: ImageVector,
    label: String,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }, contentPadding = PaddingValues(horizontal = 4.dp)) {
        Icon(icon, null, Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        options.forEach { (value, title) ->
            DropdownMenuItem(
                text = { Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                onClick = {
                    open = false
                    onSelect(value)
                },
            )
        }
    }
}

@Composable
private fun TrayFooter(
    privateMode: Boolean,
    actions: TabSwitcherActions,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = actions.onDismiss) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
        }
        Button(
            onClick = if (privateMode) actions.onNewIncognitoTab else actions.onNewTab,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.Default.Add, null)
            Spacer(Modifier.width(6.dp))
            val title = if (privateMode) R.string.tab_switcher_new_incognito_tab else R.string.tab_switcher_new_tab
            Text(stringResource(title))
        }
    }
}

@Composable
private fun CloseTabsDialog(
    request: CloseRequest,
    privateMode: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(request.title)) },
        text = {
            val message = if (privateMode) R.string.tray_confirm_private else R.string.tray_confirm_normal
            Text(stringResource(message, request.ids.size))
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.action_close), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun SwipeableTabCard(
    tab: BrowserTab,
    isActive: Boolean,
    canCloseOthers: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    onGroup: () -> Unit,
    onCloseOthers: () -> Unit,
) {
    val dismissState =
        rememberSwipeToDismissBoxState(
            confirmValueChange = { value ->
                if (value != SwipeToDismissBoxValue.Settled) onClose()
                true
            },
        )
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val title =
        tab.title.ifBlank {
            tab.displayHost.ifBlank { stringResource(R.string.tab_switcher_new_tab) }
        }
    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            Box(
                modifier = Modifier.fillMaxSize().clip(shape).background(colors.errorContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Close, contentDescription = null, tint = colors.onErrorContainer)
            }
        },
    ) {
        val groupLabel = stringResource(R.string.tray_group_tab, title)
        val container = if (isActive) colors.primaryContainer else colors.surfaceContainerHighest
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(if (isActive) colors.primary else container)
                    .padding(2.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(container)
                    .semantics { selected = isActive }
                    .combinedClickable(
                        onClick = onSelect,
                        onLongClickLabel = groupLabel,
                        onLongClick = onGroup,
                        role = Role.Button,
                    ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    tab.isIncognito ->
                        Icon(painterResource(R.drawable.browser_start_private), null, Modifier.size(18.dp))
                    tab.isStartPage -> Icon(Icons.Outlined.Home, null, Modifier.size(18.dp))
                    tab.isDeferred -> Icon(Icons.Outlined.WatchLater, null, Modifier.size(18.dp))
                    else -> SiteIcon(tab, size = 18.dp)
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isActive) colors.onPrimaryContainer else colors.onSurface,
                    maxLines = if (LocalDensity.current.fontScale > LARGE_FONT_SCALE) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, stringResource(R.string.tray_close_tab, title), Modifier.size(18.dp))
                }
            }
            TabPreview(tab, groupLabel, onGroup, onCloseOthers.takeIf { canCloseOthers })
        }
    }
}

@Composable
private fun TabPreview(
    tab: BrowserTab,
    label: String,
    onGroup: () -> Unit,
    onCloseOthers: (() -> Unit)?,
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceContainerLowest),
        contentAlignment = Alignment.Center,
    ) {
        val thumbnail = tab.thumbnail
        when {
            tab.isIncognito ->
                Icon(painterResource(R.drawable.browser_start_private), null, Modifier.size(44.dp), colors.primary)
            tab.isStartPage -> Icon(Icons.Outlined.Home, null, Modifier.size(44.dp), tint = colors.primary)
            tab.isDeferred ->
                Text(
                    stringResource(R.string.tray_deferred),
                    modifier = Modifier.padding(horizontal = 12.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            thumbnail != null ->
                Image(
                    bitmap = thumbnail.asImageBitmap(),
                    contentDescription = null,
                    alignment = Alignment.TopCenter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            else -> SiteIcon(tab, size = 40.dp)
        }
        Row(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f).padding(start = 6.dp)) {
                tab.group?.let { name ->
                    Text(
                        text = name,
                        color = colors.onSecondaryContainer,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                            Modifier
                                .background(colors.secondaryContainer, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
            TabOptions(onGroup, onCloseOthers, label = label)
        }
    }
}
