package dev.libredirect.mobile.core.routing

import dev.libredirect.mobile.core.manifest.Frontend
import dev.libredirect.mobile.core.manifest.Manifest
import dev.libredirect.mobile.core.manifest.Route
import dev.libredirect.mobile.core.manifest.Strategy
import org.junit.Assert.assertEquals
import org.junit.Test

class FrontendSelectionTest {
    private val empty = Frontend("empty", "Empty", Strategy.ReplaceOrigin)
    private val available = Frontend("proxi-tok", "ProxiTok", Strategy.ReplaceOrigin, listOf("https://tok.example"))
    private val route = Route("tiktok", "TikTok", listOf("www.tiktok.com"), listOf(empty, available))
    private val router = UrlRouter(Manifest(1, 1, "2026-01-01T00:00:00Z", listOf(route)))
    private val link = "https://www.tiktok.com/@sample/video/12345678"

    @Test
    fun automaticSelectionSkipsEmptyFrontendsAfterRefresh() {
        val expected = "https://tok.example/@sample/video/12345678"
        for (choice in listOf(emptyMap(), mapOf(route.id to "removed"))) {
            val result = router.resolve(link, RoutingContext(selectedFrontends = choice)) as RoutingResult.Redirect
            assertEquals(available.id, result.frontendId)
            assertEquals(expected, result.redirectedUrl)
        }
    }

    @Test
    fun explicitChoiceNeverSilentlySwitchesProvider() {
        val context = RoutingContext(selectedFrontends = mapOf(route.id to empty.id))
        assertEquals(RoutingResult.Failure(link, RoutingFailure.NO_INSTANCE_AVAILABLE), router.resolve(link, context))
        val pinned = mapOf("tiktok/empty" to InstanceSelection.Pinned("https://former.example"))
        assertEquals(empty, route.resolveFrontend(emptyMap(), pinned))
    }

    @Test
    fun privateServerStillWorksWithNoPublicInstances() {
        val custom = mapOf("tiktok/empty" to InstanceSelection.Custom("https://private.example"))
        val result = router.resolve(link, RoutingContext(instanceSelections = custom)) as RoutingResult.Redirect
        assertEquals("https://private.example/@sample/video/12345678", result.redirectedUrl)
    }

    @Test
    fun preservesNonHostedDefaultsAndEmptyCatalogFallback() {
        for (strategy in listOf(Strategy.Passthrough, Strategy.CustomScheme("player"))) {
            val first = empty.copy(strategy = strategy)
            val mixed = route.copy(frontends = listOf(first, available))
            assertEquals(first, mixed.resolveFrontend(emptyMap(), emptyMap()))
        }
        val unavailable = route.copy(frontends = listOf(empty))
        assertEquals(empty, unavailable.resolveFrontend(emptyMap(), emptyMap()))
    }
}
