package dev.libredirect.mobile.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StartPinsTest {
    @Test
    fun `shortcut edits preserve routing input and support bare domains`() {
        val address = "example.org/a%20b?q=this%20one#here"
        assertEquals("https://$address", normalizedStartPin("  $address "))
        assertEquals("http://$address", normalizedStartPin("http://$address"))
        assertEquals(DEFAULT_START_PINS, DEFAULT_START_PINS.mapNotNull(::normalizedStartPin))
    }

    @Test
    fun `shortcut editor rejects unsupported schemes credentials private targets and malformed addresses`() {
        listOf(
            "",
            "search query",
            "javascript:alert(0)",
            "file:///tmp/example.org",
            "https://user@example.org",
            "https://localhost",
            "http://127.0.0.1",
            "https://example.org:65536",
            "https://example.org/path with spaces",
        ).forEach { assertNull(it, normalizedStartPin(it)) }
    }

    @Test
    fun `restored shortcuts keep order and respect removal of all pins`() {
        val entries = (1..MAX_START_PINS + 1).map { "https://example.org/$it" }
        val restored = BrowserLayout(pinned = listOf("invalid", entries.first()) + entries).sanitized()
        assertEquals(entries.take(MAX_START_PINS), restored.pinned)
        assertEquals(emptyList<String>(), BrowserLayout(pinned = emptyList()).sanitized().pinned)
    }
}
