package dev.libredirect.mobile.ui.browser

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.libredirect.mobile.R
import dev.libredirect.mobile.settings.DEFAULT_START_PINS
import dev.libredirect.mobile.settings.MAX_START_PINS
import dev.libredirect.mobile.settings.normalizedStartPin

private data class ShortcutBrand(
    val title: String,
    @param:DrawableRes val logo: Int,
)

private val brands =
    mapOf(
        "youtube.com" to ShortcutBrand("YouTube", R.drawable.browser_start_youtube),
        "reddit.com" to ShortcutBrand("Reddit", R.drawable.browser_start_reddit),
        "github.com" to ShortcutBrand("GitHub", R.drawable.browser_start_github),
        "wikipedia.org" to ShortcutBrand("Wikipedia", R.drawable.browser_start_wikipedia),
        "x.com" to ShortcutBrand("X", R.drawable.browser_start_x),
        "medium.com" to ShortcutBrand("Medium", R.drawable.browser_start_medium),
        "twitch.tv" to ShortcutBrand("Twitch", R.drawable.browser_start_twitch),
    )

private const val MAX_COLUMNS = 4
private const val TILE_BACKGROUND = 0xFF343440
private val lightThemeTile = Color(TILE_BACKGROUND)

@Composable
internal fun StartShortcuts(
    pins: List<String>,
    onOpen: (String) -> Unit,
    onEdit: () -> Unit,
) {
    if (pins.isEmpty()) {
        TextButton(onClick = onEdit) { Text(stringResource(R.string.start_add_shortcut)) }
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val minWidth = 68.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
        val columns = (maxWidth / minWidth).toInt().coerceIn(1, MAX_COLUMNS)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            pins.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { url -> ShortcutTile(url, Modifier.weight(1f), onOpen) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
internal fun ShortcutTile(
    url: String,
    modifier: Modifier,
    onOpen: (String) -> Unit,
) {
    val host = BrowserTab.hostOf(url)
    val brand =
        if (host == "maps.google.com") {
            ShortcutBrand(stringResource(R.string.start_maps), R.drawable.browser_start_openstreetmap)
        } else {
            brands[host]
        }
    val title = brand?.title ?: host
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val surface =
        if (colors.surface.luminance() < DARK_SURFACE_THRESHOLD) colors.surfaceContainerHighest else lightThemeTile
    Column(
        modifier =
            modifier
                .clip(shape)
                .clickable { onOpen(url) }
                .semantics { contentDescription = url }
                .padding(vertical = 2.dp, horizontal = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.size(56.dp).background(surface, shape),
            contentAlignment = Alignment.Center,
        ) {
            if (brand != null) {
                Image(painterResource(brand.logo), contentDescription = null)
            } else {
                Text(host.take(1).uppercase(), fontSize = 22.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
        Text(title, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun StartShortcutDialog(
    pins: List<String>,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember(pins) { mutableStateOf(pins) }
    var input by remember { mutableStateOf("") }
    val normalized = remember(input) { normalizedStartPin(input) }
    val error =
        when {
            input.isBlank() -> null
            normalized == null -> R.string.start_invalid_shortcut
            normalized in draft -> R.string.start_duplicate_shortcut
            else -> null
        }
    val valid = normalized != null && error == null && draft.size < MAX_START_PINS
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.start_edit_shortcuts)) },
        text = {
            Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                if (draft.size < MAX_START_PINS) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        singleLine = true,
                        isError = error != null,
                        label = { Text(stringResource(R.string.start_url)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        trailingIcon = {
                            IconButton(
                                enabled = valid,
                                onClick = {
                                    draft = draft + checkNotNull(normalized)
                                    input = ""
                                },
                            ) {
                                Icon(Icons.Outlined.Add, stringResource(R.string.start_add_shortcut))
                            }
                        },
                    )
                    if (error != null) Text(stringResource(error), color = MaterialTheme.colorScheme.error)
                }
                draft.forEachIndexed { index, url ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(url, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        IconButton(
                            enabled = index > 0,
                            onClick = {
                                draft = draft.toMutableList().apply { add(index - 1, removeAt(index)) }
                            },
                        ) {
                            Icon(Icons.Outlined.ArrowUpward, stringResource(R.string.start_move_up, url))
                        }
                        IconButton(onClick = { draft = draft - url }) {
                            Icon(Icons.Outlined.Close, stringResource(R.string.start_remove, url))
                        }
                    }
                }
                TextButton(
                    onClick = {
                        draft = DEFAULT_START_PINS
                        input = ""
                    },
                ) {
                    Text(stringResource(R.string.start_reset_shortcuts))
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = input.isBlank() || valid,
                onClick = {
                    onSave(if (valid) draft + checkNotNull(normalized) else draft)
                    onDismiss()
                },
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
