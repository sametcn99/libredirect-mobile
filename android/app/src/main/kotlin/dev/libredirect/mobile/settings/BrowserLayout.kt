package dev.libredirect.mobile.settings

import kotlinx.serialization.Serializable

enum class OpeningScreen { RESUME, NEW_TAB, ROUTING }

enum class ToolbarShortcut { NEW_TAB, HOME, SHARE, BOOKMARK, INSPECT, BACK }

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
