package dev.libredirect.mobile.ui.browser

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Tab
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.libredirect.mobile.R

@Composable
internal fun BrowserAddressEditor(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onInspect: (String) -> Unit,
    onClose: () -> Unit,
) {
    val address = state.activeTab?.url.orEmpty()
    var input by remember(state.activeTabId) { mutableStateOf(TextFieldValue(address, TextRange(0, address.length))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(state.activeTabId) { focus.requestFocus() }

    fun navigate(url: String) {
        if (url.isNotBlank()) {
            onClose()
            viewModel.navigateActiveTab(url)
        }
    }

    val query = input.text
    val matches =
        remember(query, state.activeTabId, state.tabs, state.bookmarks, state.history) {
            state.addressMatches(query)
        }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                }
                TextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f).focusRequester(focus),
                    singleLine = true,
                    keyboardOptions =
                        KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go,
                            autoCorrectEnabled = false,
                        ),
                    keyboardActions = KeyboardActions(onGo = { navigate(input.text) }),
                    shape = RoundedCornerShape(16.dp),
                    placeholder = {
                        Text(
                            stringResource(R.string.chrome_search_hint),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { input = TextFieldValue("") }) {
                                Icon(Icons.Default.Close, stringResource(R.string.action_clear))
                            }
                        }
                    },
                )
                IconButton(onClick = { navigate(query) }, enabled = query.isNotBlank()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, stringResource(R.string.chrome_go))
                }
            }
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                item {
                    AddressRow(
                        icon = Icons.Default.Search,
                        title = stringResource(R.string.chrome_search_with, state.searchEngine.displayName),
                        subtitle = stringResource(R.string.browser_menu_search_engine),
                        onClick = { viewModel.setSearchEngineDialogVisible(true) },
                    )
                    AddressRow(
                        icon = Icons.Default.Link,
                        title = stringResource(R.string.chrome_inspect_input),
                        onClick = {
                            onClose()
                            onInspect(query.trim())
                        },
                    )
                }
                if (matches.tabs.isNotEmpty()) {
                    item { SectionLabel(stringResource(R.string.tab_switcher_title)) }
                    items(matches.tabs) { tab ->
                        AddressRow(
                            icon = Icons.Outlined.Tab,
                            title = tab.title.ifBlank { tab.displayHost },
                            subtitle = tab.url,
                            onClick = {
                                onClose()
                                viewModel.selectTab(tab.id)
                            },
                        )
                    }
                }
                if (matches.bookmarks.isNotEmpty()) {
                    item { SectionLabel(stringResource(R.string.browser_bookmarks_title)) }
                    items(matches.bookmarks) { item ->
                        AddressRow(
                            icon = Icons.Default.Bookmark,
                            title = item.title.ifBlank { BrowserTab.hostOf(item.openUrl) },
                            subtitle = item.openUrl,
                            onClick = { navigate(item.openUrl) },
                        )
                    }
                }
                if (matches.history.isNotEmpty()) {
                    item { SectionLabel(stringResource(R.string.browser_history_title)) }
                    items(matches.history) { item ->
                        AddressRow(
                            icon = Icons.Outlined.History,
                            title = item.title.ifBlank { BrowserTab.hostOf(item.url) },
                            subtitle = item.url,
                            onClick = { navigate(item.url) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(label: String) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun AddressRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
