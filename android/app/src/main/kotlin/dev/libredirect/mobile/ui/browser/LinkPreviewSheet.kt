@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package dev.libredirect.mobile.ui.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.libredirect.mobile.R
import dev.libredirect.mobile.core.url.UrlCandidate
import dev.libredirect.mobile.redirect.LinkInspection

/** Shared text and unvisited addresses have no site permissions or connection state. */
@Composable
internal fun LinkPreviewSheet(
    input: String,
    inspect: suspend (String) -> LinkInspection,
    viewModel: BrowserViewModel,
    privateTab: Boolean,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Text(
            stringResource(if (privateTab) R.string.tab_switcher_incognito_badge else R.string.inspect_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        val preview = remember(input) { LinkPreviewState(input) }
        LinkPreviewContent(preview, inspect, viewModel, privateTab, onDismiss)
    }
}

// Keep edits while switching the two tabs, but never save private text to an activity bundle.
internal class LinkPreviewState(input: String) {
    var draft by mutableStateOf(input)
    var submitted by mutableStateOf(input)
    var excluded by mutableStateOf(emptySet<Int>())
}

@Composable
internal fun LinkPreviewContent(
    preview: LinkPreviewState,
    inspect: suspend (String) -> LinkInspection,
    viewModel: BrowserViewModel,
    privateTab: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val draft = preview.draft
    val text = preview.submitted.takeIf { it == draft }.orEmpty()
    val matches = remember(text) { UrlCandidate.matches(text).toList() }
    var results by remember(text) { mutableStateOf<List<LinkInspection>>(emptyList()) }
    val excluded = preview.excluded
    LaunchedEffect(text) {
        results = matches.map { inspect(it.url) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            if (text.isBlank()) {
                Text(
                    stringResource(R.string.chrome_preview_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }
            OutlinedTextField(
                value = draft,
                onValueChange = { preview.draft = it },
                label = { Text(stringResource(R.string.layout_link)) },
                minLines = if (text.isBlank()) 3 else 1,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            if (text.isBlank()) {
                FilledTonalButton(
                    onClick = {
                        focus.clearFocus()
                        preview.excluded = emptySet()
                        preview.submitted = draft
                    },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                ) { Text(stringResource(R.string.chrome_inspect)) }
            } else if (results.isEmpty()) {
                Text(
                    stringResource(if (matches.isEmpty()) R.string.home_quick_link_error else R.string.inspect_loading),
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        itemsIndexed(results) { index, result ->
            if (results.size == 1) {
                LinkDetails(result, viewModel, privateTab, onDismiss)
            } else {
                ListItem(
                    headlineContent = { Text(result.original, maxLines = 2) },
                    supportingContent = { Text(result.cleaned, maxLines = 2) },
                    leadingContent = { Checkbox(checked = index !in excluded, onCheckedChange = null) },
                    modifier =
                        Modifier.toggleable(index !in excluded, role = Role.Checkbox) { checked ->
                            preview.excluded = if (checked) excluded - index else excluded + index
                        },
                )
            }
        }
        if (results.size > 1) {
            item {
                fun cleanedText(): String =
                    matches.indices.reversed().fold(text) { value, index ->
                        val result = results[index]
                        if (index in excluded || result.cleaned == result.original) {
                            value
                        } else {
                            value.replaceRange(matches[index].range, result.cleaned)
                        }
                    }

                FlowRow(Modifier.padding(horizontal = 12.dp)) {
                    TextButton(onClick = { viewModel.copyLinkToClipboard(cleanedText()) }) {
                        Text(stringResource(R.string.inspect_copy))
                    }
                    if (!privateTab) {
                        TextButton(onClick = {
                            context.shareUrl(cleanedText(), context.getString(R.string.browser_share_link_title))
                        }) { Text(stringResource(R.string.inspect_share)) }
                    }
                }
            }
        }
    }
}
