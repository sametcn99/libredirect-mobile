package dev.libredirect.mobile.ui.browser

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.libredirect.mobile.R
import dev.libredirect.mobile.ui.MainUiState
import dev.libredirect.mobile.ui.components.IconTile
import dev.libredirect.mobile.ui.components.Panel
import dev.libredirect.mobile.ui.components.PanelDivider
import dev.libredirect.mobile.ui.components.RowArrow
import dev.libredirect.mobile.ui.components.SectionHeading
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun BrowserAddressEditor(
    state: BrowserUiState,
    viewModel: BrowserViewModel,
    onInspect: (String) -> Unit,
    onClose: () -> Unit,
    main: MainUiState = MainUiState(),
    onService: (String) -> Unit = {},
) {
    val address = state.activeTab?.url.orEmpty()
    var input by remember(state.activeTabId) { mutableStateOf(TextFieldValue(address, TextRange(0, address.length))) }
    val raw = input.text.trim()
    val target = remember(raw) { addressInput(raw) }
    val privateTab = state.activeTab?.isIncognito == true
    val query = if (raw == address) "" else raw
    val pins = state.quickAccess(query)
    val services =
        remember(query, main.services, privateTab, viewModel.addressServices) {
            if (privateTab || query.isEmpty()) emptyList() else viewModel.addressServices.match(target, main.services)
        }
    val list = rememberLazyListState()
    LaunchedEffect(query) { list.scrollToItem(0) }
    val pages by pageSuggestions(state, query, main.historyLimit)

    fun submit(value: AddressInput) {
        if (value.kind == AddressKind.INVALID) return
        onClose()
        viewModel.submitAddress(value)
    }

    fun navigate(value: String) {
        onClose()
        viewModel.navigateActiveTab(value)
    }

    fun openPage(page: PageSuggestion) {
        onClose()
        if (page.tabId != null) viewModel.selectTab(page.tabId) else viewModel.navigateActiveTab(page.url)
    }

    fun fill(value: String) {
        val text = value.removePrefix("https://")
        input = TextFieldValue(text, TextRange(text.length))
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column {
            AddressField(
                input = input,
                target = target,
                engine = state.searchEngine,
                privateTab = privateTab,
                onEdit = { input = it },
                onSubmit = { submit(addressInput(input.text)) },
                onEngine = { viewModel.setSearchEngineDialogVisible(true) },
                onClose = onClose,
            )
            LazyColumn(
                state = list,
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentPadding = PaddingValues(bottom = 20.dp),
            ) {
                if (query.isNotEmpty()) {
                    item {
                        SubmissionPanel(
                            target = target,
                            engine = state.searchEngine,
                            onSubmit = { submit(target) },
                            onSearch = { submit(AddressInput(raw, AddressKind.SEARCH)) },
                            onInspect = {
                                onClose()
                                onInspect(target.value)
                            },
                        )
                    }
                }
                if (pins.isNotEmpty()) {
                    item { QuickAccess(pins, ::navigate) }
                }
                if (services.isNotEmpty()) {
                    item {
                        ServiceMatches(
                            results = services,
                            target = target,
                            onOpen = ::navigate,
                            onFill = ::fill,
                            onService = {
                                onClose()
                                onService(it)
                            },
                        )
                    }
                }
                pageRows(pages, query, privateTab, ::fill, ::openPage)
            }
        }
    }
}

private fun LazyListScope.pageRows(
    pages: List<PageSuggestion>,
    query: String,
    privateTab: Boolean,
    onFill: (String) -> Unit,
    onOpen: (PageSuggestion) -> Unit,
) {
    if (pages.isEmpty()) return
    item {
        val heading = if (privateTab) R.string.address_private else R.string.address_suggestions
        SectionHeading(stringResource(heading), Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
    }
    items(pages, key = { it.tabId ?: it.url }) { page ->
        PageMatch(page, query, onFill) { onOpen(page) }
    }
}

private fun BrowserUiState.quickAccess(query: String): List<String> =
    layout.pinned.takeIf { activeTab?.isIncognito == false && layout.shortcuts && query.isEmpty() }.orEmpty()

@Composable
private fun pageSuggestions(state: BrowserUiState, query: String, historyLimit: Int): State<List<PageSuggestion>> =
    key(state.activeTabId, state.activeTab?.isIncognito, historyLimit, query) {
        produceState(emptyList<PageSuggestion>(), state.tabs, state.bookmarks, state.history) {
            value = withContext(Dispatchers.Default) { state.addressMatches(query, historyLimit).pages(query) }
        }
    }

@Composable
private fun AddressField(
    input: TextFieldValue,
    target: AddressInput,
    engine: SearchEngine,
    privateTab: Boolean,
    onEdit: (TextFieldValue) -> Unit,
    onSubmit: () -> Unit,
    onEngine: () -> Unit,
    onClose: () -> Unit,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onClose) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
        }
        OutlinedTextField(
            value = input,
            onValueChange = onEdit,
            modifier = Modifier.weight(1f).focusRequester(focus),
            singleLine = true,
            keyboardOptions =
                KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go,
                    autoCorrectEnabled = false,
                ),
            keyboardActions = KeyboardActions(onGo = { onSubmit() }),
            shape = RoundedCornerShape(18.dp),
            placeholder = {
                Text(stringResource(R.string.chrome_search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            leadingIcon = { EngineButton(engine, privateTab, onEngine) },
            trailingIcon = {
                if (input.text.isNotEmpty()) {
                    IconButton(onClick = { onEdit(TextFieldValue("")) }) {
                        Icon(Icons.Default.Close, stringResource(R.string.action_clear))
                    }
                }
            },
        )
        IconButton(onClick = onSubmit, enabled = target.kind != AddressKind.INVALID) {
            val search = target.kind == AddressKind.SEARCH
            Icon(
                if (search) Icons.Default.Search else Icons.AutoMirrored.Filled.ArrowForward,
                if (search) stringResource(R.string.chrome_search_with, engine.displayName)
                else stringResource(R.string.chrome_go),
            )
        }
    }
}

@Composable
private fun SubmissionPanel(
    target: AddressInput,
    engine: SearchEngine,
    onSubmit: () -> Unit,
    onSearch: () -> Unit,
    onInspect: () -> Unit,
) {
    val web = target.kind == AddressKind.WEB
    val invalid = target.kind == AddressKind.INVALID
    Panel(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(enabled = !invalid, onClick = onSubmit).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val title =
                when (target.kind) {
                    AddressKind.WEB -> stringResource(R.string.address_visit, BrowserTab.hostOf(target.value))
                    AddressKind.SEARCH -> stringResource(R.string.chrome_search_with, engine.displayName)
                    AddressKind.INVALID -> stringResource(R.string.address_invalid)
                }
            IconTile(if (web) Icons.Outlined.Language else Icons.Default.Search)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (!invalid) {
                    Text(
                        target.value,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (!invalid) RowArrow()
        }
        if (web || target.value.contains("://")) {
            PanelDivider()
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onInspect, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        stringResource(R.string.chrome_inspect_input),
                        modifier = Modifier.weight(1f).padding(start = 10.dp),
                    )
                }
                if (web) {
                    TextButton(onClick = onSearch) {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(R.string.address_search), modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAccess(pins: List<String>, onOpen: (String) -> Unit) {
    SectionHeading(stringResource(R.string.address_quick), Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(pins) { url -> ShortcutTile(url, Modifier.width(76.dp), onOpen) }
    }
}
