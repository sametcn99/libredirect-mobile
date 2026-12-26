package dev.libredirect.mobile.settings

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

enum class OpeningScreen { RESUME, NEW_TAB, ROUTING }

@OptIn(ExperimentalSerializationApi::class)
enum class ToolbarShortcut {
    // Preserve the rest of saved layouts and backups with the retired shortcut.
    @JsonNames("INSPECT")
    NEW_TAB,
    HOME,
    SHARE,
    BOOKMARK,
    BACK,
}

@Serializable
data class BrowserLayout(
    val classicNavigation: Boolean = false,
    val top: Boolean = false,
    val expanded: Boolean = true,
    val shortcut: ToolbarShortcut = ToolbarShortcut.NEW_TAB,
    val gestures: Boolean = true,
    val opening: OpeningScreen = OpeningScreen.RESUME,
    val dynamicColors: Boolean = false,
    val wallpaper: Boolean = true,
    val shortcuts: Boolean = true,
    val recent: Boolean = true,
    val metrics: Boolean = true,
    val bookmarks: Boolean = true,
    val frequent: Boolean = true,
    val pinned: List<String> = DEFAULT_START_PINS,
) {
    fun sanitized(): BrowserLayout =
        copy(pinned = pinned.asSequence().mapNotNull(::normalizedStartPin).distinct().take(MAX_START_PINS).toList())
}
