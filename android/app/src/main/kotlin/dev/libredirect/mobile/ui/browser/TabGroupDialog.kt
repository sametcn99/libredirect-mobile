package dev.libredirect.mobile.ui.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.libredirect.mobile.R

/** Callers supply only group names from the tab's own browsing profile. */
@Composable
internal fun TabGroupDialog(
    initialGroup: String?,
    groups: List<String>,
    onSave: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(initialGroup) { mutableStateOf(initialGroup.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tab_switcher_group_add)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OutlinedTextField(
                    shape = RoundedCornerShape(14.dp),
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.tab_switcher_group_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (initialGroup != null) {
                    TextButton(onClick = { onSave(null) }) {
                        Text(stringResource(R.string.tab_switcher_group_remove))
                    }
                }
                groups.forEach { group ->
                    FilterChip(
                        selected = name.trim() == group,
                        onClick = { name = group },
                        label = { Text(group, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = name.isNotBlank(), onClick = { onSave(name.trim()) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
