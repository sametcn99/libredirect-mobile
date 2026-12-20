package dev.libredirect.mobile.redirect

import dev.libredirect.mobile.core.manifest.ManifestJson
import dev.libredirect.mobile.core.routing.InstanceSelection
import dev.libredirect.mobile.core.routing.RoutingContext
import dev.libredirect.mobile.core.routing.UrlRouter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class WebLinkSettingsTest {
    private val source = File("src/main")
    private val catalog = ManifestJson.decode(source.resolve("assets/routes.json").readText())

    @Test
    fun activeDomainsRequireBothPermissionAndSelection() {
        val domains = HostStatus.entries.associateBy { it.name }
        val state = WebLinkState(defaultBrowser = false, supportedOnly = true, allowed = true, domains = domains)
        assertTrue(state.active("SELECTED"))
        assertTrue(state.active("VERIFIED"))
        assertFalse(state.active("UNSELECTED"))
        assertFalse(state.active("UNKNOWN"))
        assertFalse(state.active("missing"))
        assertFalse(state.copy(allowed = false).active("SELECTED"))
        assertFalse(state.copy(allowed = null).active("VERIFIED"))
    }

    @Test
    fun instagramOffersBothDirectDomains() {
        val instagram = SupportedService.entries.singleOrNull { it.name == "INSTAGRAM" }
        assertEquals(setOf("instagram.com", "www.instagram.com"), instagram?.hosts?.toSet())
    }

    @Test
    fun declaredWebHostsMatchSetupAndBundledRoutes() {
        val manifest =
            DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(source.resolve("AndroidManifest.xml"))
        val filters = manifest.getElementsByTagName("intent-filter")
        val hosts = mutableListOf<String>()
        for (index in 0 until filters.length) {
            val filter = filters.item(index) as Element
            val data = filter.getElementsByTagName("data")
            val entries = (0 until data.length).map { data.item(it) as Element }
            val group = entries.map { it.getAttribute("android:host") }.filter(String::isNotEmpty)
            if (group.isEmpty()) continue
            assertEquals(".redirect.RedirectActivity", (filter.parentNode as Element).getAttribute("android:name"))
            assertFalse(filter.getAttribute("android:autoVerify").toBoolean())
            val schemes = entries.map { it.getAttribute("android:scheme") }.filter(String::isNotEmpty)
            assertEquals(setOf("http", "https"), schemes.toSet())
            val service = SupportedService.entries.single { it.hosts.toSet() == group.toSet() }
            val route = catalog.routes.single { it.id == service.name.lowercase() }
            assertTrue(route.hosts.containsAll(group))
            hosts.addAll(group)
        }
        assertEquals(SupportedService.entries.flatMap { it.hosts }.sorted(), hosts.sorted())
    }

    @Test
    fun supportedExamplesKeepContentAndRemoveTracking() {
        val router = UrlRouter(catalog)
        val frontends =
            mapOf(
                "youtube" to "invidious",
                "reddit" to "redlib",
                "twitter" to "nitter",
                "instagram" to "kittygram",
            )
        val context =
            RoutingContext(
                selectedFrontends = frontends,
                instanceSelections =
                    frontends.entries.associate { (service, frontend) ->
                        "$service/$frontend" to InstanceSelection.Custom("https://$frontend.example")
                    },
            )
        val examples =
            mapOf(
                "https://youtu.be/f-o_o?t=30&si=share" to "https://invidious.example/watch?v=f-o_o&t=30",
                "https://www.reddit.com/r/android/?utm_source=test" to "https://redlib.example/r/android/",
                "https://x.com/android/status/42?s=20" to "https://nitter.example/android/status/42",
                "https://instagram.com/p/Da_2rc7CNeT/?igsh=abc" to "https://kittygram.example/p/Da_2rc7CNeT/",
                "https://www.instagram.com/reel/DTqr4mTElos/?utm_source=test" to
                    "https://kittygram.example/reel/DTqr4mTElos/",
            )
        examples.forEach { (source, expected) ->
            assertEquals(source, expected, router.explain(source, context).resultUrl)
        }
    }
}
