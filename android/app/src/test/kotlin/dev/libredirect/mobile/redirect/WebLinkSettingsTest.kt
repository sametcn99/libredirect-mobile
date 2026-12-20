package dev.libredirect.mobile.redirect

import dev.libredirect.mobile.core.manifest.ManifestJson
import dev.libredirect.mobile.core.routing.InstanceSelection
import dev.libredirect.mobile.core.routing.RoutingContext
import dev.libredirect.mobile.core.routing.RoutingResult
import dev.libredirect.mobile.core.routing.UrlRouter
import dev.libredirect.mobile.ui.home.matchingServices
import dev.libredirect.mobile.ui.services.ServiceCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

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
        val instagram = supportedServices.single { it.id == "instagram" }
        assertEquals(setOf("instagram.com", "www.instagram.com"), instagram.hosts.toSet())
    }

    @Test
    fun setupCoversAllRoutableServicesExceptInfrastructureAndUnboundedWikis() {
        val excluded = setOf("youtube-1", "search", "fandom")
        val expected =
            catalog.routes.filter { route -> route.frontends.any { it.instances.isNotEmpty() } }
                .map { it.id }.toSet() - excluded
        assertEquals(expected.sorted(), supportedServices.map { it.id }.sorted())
        val hosts = supportedServices.flatMap { it.hosts }
        assertEquals(hosts.size, hosts.distinct().size)
        val legacy =
            listOf(
                "youtube.com", "www.youtube.com", "m.youtube.com", "youtu.be",
                "reddit.com", "www.reddit.com", "old.reddit.com",
                "x.com", "www.x.com", "mobile.x.com", "twitter.com", "www.twitter.com", "mobile.twitter.com",
                "instagram.com", "www.instagram.com",
            )
        assertTrue(hosts.containsAll(legacy))
        assertTrue(hosts.containsAll(listOf("www.tiktok.com", "github.com", "medium.com", "tr.wikipedia.org")))
    }

    private fun examplePath(
        serviceId: String,
        host: String,
    ): String =
        when {
            host.endsWith("youtu.be") -> "/abc123"
            host.endsWith("youtube-nocookie.com") -> "/embed/abc123"
            serviceId == "youtube" -> "/watch?v=abc123"
            serviceId == "tiktok" -> "/@sample/video/12345678"
            serviceId == "maps" -> "/?q=Amsterdam"
            serviceId == "wikipedia" -> "/wiki/Ankara"
            else -> "/example"
        }

    @Test
    fun everyOfferedHostActuallyRedirectsWithABundledFrontend() {
        val router = UrlRouter(catalog)
        for (service in supportedServices) {
            for (host in service.hosts) {
                val path = examplePath(service.id, host)
                val url = "https://$host$path"
                val context =
                    if (host.endsWith("youtu.be") || host.endsWith("youtube-nocookie.com")) {
                        RoutingContext(selectedFrontends = mapOf("youtube" to "invidious"))
                    } else {
                        RoutingContext()
                    }
                val result = router.resolve(url, context)
                assertTrue(
                    "No bundled redirect for $url",
                    result is RoutingResult.Redirect && result.routeId == service.id &&
                        result.redirectedUrl.startsWith("https://") && result.redirectedUrl != url,
                )
            }
        }
    }

    @Test
    fun setupSearchCombinesCategoryTitleAndAddress() {
        assertEquals(supportedServices, matchingServices("", ServiceCategory.ALL))
        assertEquals("github", matchingServices(" GIST.GITHUB ", ServiceCategory.DEV).single().id)
        assertEquals("twitter", matchingServices("X / Twitter", ServiceCategory.SOCIAL).single().id)
        assertTrue(matchingServices("github", ServiceCategory.SOCIAL).isEmpty())
        assertTrue(matchingServices("l.instagram.com", ServiceCategory.ALL).isEmpty())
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
