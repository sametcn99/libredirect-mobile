@file:OptIn(ExperimentalMaterial3Api::class)

package dev.libredirect.mobile.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import dev.libredirect.mobile.R
import dev.libredirect.mobile.ui.components.PageBar
import dev.libredirect.mobile.ui.components.Panel

/**
 * Local diagnostics (§6): version, routing-data revision, rule counts,
 * WebView version, API level, a URL-free settings summary and the in-memory
 * recent-error ring — copyable, never transmitted anywhere.
 */
@Composable
fun DiagnosticsScreen(
    diagnosticsText: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showReport by remember { mutableStateOf(false) }
    if (showReport) {
        IssueReportDialog(diagnosticsText, onDismiss = { showReport = false })
    }
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { PageBar(stringResource(R.string.diagnostics_title), onBack) },
        modifier = modifier.fillMaxSize(),
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                stringResource(R.string.settings_diagnostics_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Panel {
                SelectionContainer(Modifier.padding(16.dp)) {
                    Text(
                        text = diagnosticsText,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    )
                }
            }
            Button(
                onClick = { context.copyDiagnostics(diagnosticsText) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.diagnostics_copy))
            }
            FilledTonalButton(onClick = { showReport = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.BugReport, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.issue_report_title))
            }
        }
    }
}

private fun Context.copyDiagnostics(text: String) {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("diagnostics", text))
    Toast.makeText(this, R.string.diagnostics_copied, Toast.LENGTH_SHORT).show()
}

@Composable
private fun IssueReportDialog(
    diagnostics: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val labels =
        listOf(
            stringResource(R.string.issue_report_steps),
            stringResource(R.string.issue_report_expected),
            stringResource(R.string.issue_report_actual),
            stringResource(R.string.issue_report_url),
        )
    var fields by remember { mutableStateOf(List(labels.size) { "" }) }
    var preview by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.issue_report_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val body = preview
                if (body != null) {
                    SelectionContainer { Text(body) }
                } else {
                    labels.forEachIndexed { index, label ->
                        OutlinedTextField(
                            shape = RoundedCornerShape(14.dp),
                            value = fields[index],
                            onValueChange = { value -> fields = fields.toMutableList().also { it[index] = value } },
                            label = { Text(label) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            val body = preview
            if (body == null) {
                TextButton(onClick = {
                    preview = labels.zip(fields).filter { it.second.isNotBlank() }
                        .joinToString("\n\n") { (label, value) -> "$label\n$value" } + "\n\n$diagnostics"
                }) { Text(stringResource(R.string.issue_report_preview)) }
            } else {
                TextButton(onClick = {
                    val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, body)
                    context.startActivity(Intent.createChooser(intent, null))
                }) { Text(stringResource(R.string.inspect_share)) }
            }
        },
        dismissButton = {
            TextButton(
                onClick =
                    if (preview == null) {
                        onDismiss
                    } else {
                        { preview = null }
                    },
            ) {
                Text(stringResource(if (preview == null) R.string.action_cancel else R.string.action_back))
            }
        },
    )
}
