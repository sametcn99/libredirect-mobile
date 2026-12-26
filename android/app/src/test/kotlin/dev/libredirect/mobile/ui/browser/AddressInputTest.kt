package dev.libredirect.mobile.ui.browser

import dev.libredirect.mobile.ui.ServiceUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AddressInputTest {
    @Test
    fun bareHostsUseHttpsWithoutChangingPathsOrSearchParameters() {
        val examples =
            mapOf(
                " x.com " to "https://x.com",
                "X.COM/SomeUser/status/1?s=a+b&t=%2F#test" to "https://x.com/SomeUser/status/1?s=a+b&t=%2F#test",
                "www.example.co.uk:8090/tea time" to "https://www.example.co.uk:8090/tea%20time",
                "http://example.org" to "http://example.org",
                "//EXAMPLE.org?a=3" to "https://example.org?a=3",
                "bücher.de" to "https://xn--bcher-kva.de",
                "localhost:8000" to "https://localhost:8000",
                "192.168.0.1:9000/foo" to "https://192.168.0.1:9000/foo",
                "[::1]:8443" to "https://[::1]:8443",
            )
        examples.forEach { (value, expected) ->
            val input = addressInput(value)
            assertEquals(value, AddressKind.WEB, input.kind)
            assertEquals(value, expected, input.target(SearchEngine.BRAVE))
        }
    }

    @Test
    fun queriesUseTheSelectedEngineAndDoNotRequireASpace() {
        listOf("x", "x.com neden açılmıyor", "1.25", "3.14.15", "hava durumu", "kotlin 2.0", "C++", "a@b.com")
            .forEach {
                val input = addressInput(it)
                assertEquals(it, AddressKind.SEARCH, input.kind)
                assertEquals(it, SearchEngine.GOOGLE.buildSearchUrl(it), input.target(SearchEngine.GOOGLE))
            }
    }

    @Test
    fun malformedAndNonWebLinksNeverLoad() {
        listOf("", "   ", "javascript:alert(1)", "data:text/html,test", "https://", "file:///test", "https://a@b.com")
            .forEach { assertNull(it, addressInput(it).target(SearchEngine.DEFAULT)) }
    }

    @Test
    fun serviceAliasesMatchByFullDomainIncludingWhenAPathIsPresent() {
        val service =
            ServiceUiState(
                routeId = "twitter",
                name = "Twitter",
                sampleHost = "twitter.com",
                enabled = true,
                frontends = emptyList(),
                selectedFrontendId = "nitter",
                hosts = listOf("twitter.com", "www.x.com", "x.com"),
            )
        val unrelated = service.copy(routeId = "other", name = "Other", hosts = listOf("firefox.com"))
        val index = AddressServices()
        fun matches(text: String) = index.match(addressInput(text), listOf(service, unrelated))
        listOf("x", "X.COM", "https://x.com/user").forEach {
            assertEquals("x.com", matches(it).single().host)
        }
        assertEquals("twitter.com", matches("twi").single().host)
        assertTrue(matches("").isEmpty())
    }

    @Test
    fun exactAndPrefixMatchesOutrankRecentSubstringHits() {
        val exact = BrowserHistoryItem(title = "İstanbul", url = "https://maps.example", visitedAtEpochMillis = 1)
        val prefix =
            BrowserHistoryItem(title = "İstanbul rehberi", url = "https://city.example", visitedAtEpochMillis = 2)
        val recent = BrowserHistoryItem(title = "Yeni İstanbul", url = "https://blog.example", visitedAtEpochMillis = 3)
        val state = BrowserUiState(history = listOf(recent, prefix, exact))
        assertEquals(listOf(exact, prefix, recent), state.addressMatches("istanbul").history)
        assertEquals(listOf(prefix), state.addressMatches("rehber istanbul").history)
        assertTrue(state.addressMatches("", historyLimit = 0).history.isEmpty())
    }

    @Test
    fun suggestionsPreferSwitchingOverReopening() {
        val url = "https://example.com/page"
        val state =
            BrowserUiState(
                tabs = listOf(BrowserTab(id = "open", url = url)),
                bookmarks = listOf(BrowserBookmark(title = "Saved", url = url)),
                history = listOf(BrowserHistoryItem(title = "Visit", url = url)),
            )
        assertEquals("open", state.addressMatches("example").pages("example").single().tabId)
        val saved = state.copy(tabs = emptyList()).addressMatches("").pages("").single()
        assertEquals(SuggestionSource.BOOKMARK, saved.source)
    }
}
