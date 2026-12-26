package dev.libredirect.mobile.ui.browser

import dev.libredirect.mobile.core.manifest.Frontend
import dev.libredirect.mobile.core.manifest.Manifest
import dev.libredirect.mobile.core.manifest.Route
import dev.libredirect.mobile.core.manifest.Strategy
import dev.libredirect.mobile.settings.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InstancePageTest {
    private val one = "https://one.example.org"
    private val two = "https://two.example.org"
    private val source = "https://source.example.org"
    private val path = "/u/a%20b?sort=new&x=a+b&x=%2F#comments"
    private val frontend = Frontend("reader", "Reader", Strategy.ReplaceOrigin, listOf(one, two))
    private val route = Route("sample", "Sample", listOf("source.example.org"), listOf(frontend))
    private val manifest = Manifest(1, 1, "2026-01-01T00:00:00Z", listOf(route))
    private val settings = AppSettings()

    @Test
    fun directInstanceSwitchKeepsTheDisplayedPathAndOnlyOffersOtherOrigins() {
        val tab = BrowserTab(url = one + path)
        val options = requireNotNull(instanceOptions(tab, manifest, settings))
        assertEquals(0, options.currentIndex)
        assertNull(options.destination(one, manifest, settings))
        assertNull(options.destination("https://unknown.example.org", manifest, settings))
        val next = requireNotNull(options.destination(null, manifest, settings))
        assertEquals(two + path, next.redirectedUrl)
        assertEquals(tab.url, next.originalUrl)
    }

    @Test
    fun changingServersKeepsTheIncomingLinkEvenWhenItsPathWasTransformed() {
        val original = "$source/short?id=1&utm_source=mail"
        val notice = RedirectNotice(original, one + path, "Sample", "Reader", route.id, frontend.id, one)
        val tab = BrowserTab(url = one + path, lastRedirect = notice)
        val next = requireNotNull(instanceOptions(tab, manifest, settings)?.destination(two, manifest, settings))
        assertEquals(two + path, next.redirectedUrl)
        assertEquals(original, next.originalUrl)
        val moved = tab.navigatedTo("$one/new?test=1")
        val after = instanceOptions(moved, manifest, settings)?.destination(two, manifest, settings)
        assertEquals("$two/new?test=1", after?.redirectedUrl)
    }

    @Test
    fun sourcePageCanBeRoutedAgainWithoutChangingSavedSettings() {
        val tab = BrowserTab(url = source + path)
        val options = requireNotNull(instanceOptions(tab, manifest, settings))
        assertEquals(-1, options.currentIndex)
        assertEquals(two + path, options.destination(two, manifest, settings)?.redirectedUrl)
        assertTrue(settings.instanceSelections.isEmpty())
        assertNull(instanceOptions(tab, manifest, settings.copy(disabledRoutes = setOf(route.id))))
        assertNull(instanceOptions(tab, manifest, settings.copy(routingEnabled = false)))
    }

    @Test
    fun noPickerForAnUnrelatedHostOrWhenThereIsNoOtherServer() {
        val only = route.copy(frontends = listOf(frontend.copy(instances = listOf(one))))
        assertNull(instanceOptions(BrowserTab(url = one), manifest.copy(routes = listOf(only)), settings))
        assertNull(instanceOptions(BrowserTab(url = "https://unrelated.org"), manifest, settings))
        assertNull(instanceOptions(BrowserTab(url = "https://one.example.org.fake.org"), manifest, settings))
    }

    @Test
    fun pickerAcceptsARefreshedListButNeverTargetsAnotherPageOrTab() {
        val tab = BrowserTab(url = one)
        val options = requireNotNull(instanceOptions(tab, manifest, settings))
        val changed = options.copy(instances = listOf(two, one), currentIndex = 1)
        assertTrue(options.samePageAs(changed))
        val page = requireNotNull(options.page)
        assertTrue(options.samePageAs(changed.copy(page = page.copy(url = "$one/"))))
        assertFalse(options.samePageAs(changed.copy(page = page.copy(url = "$one/elsewhere"))))
        assertFalse(options.samePageAs(changed.copy(page = page.copy(tabId = "other"))))
    }

    @Test
    fun browserNormalizationDoesNotDiscardTheRealOriginalOrChangeQuerySemantics() {
        val notice = RedirectNotice(source, one, "Sample", "Reader")
        val tab = BrowserTab(url = one, lastRedirect = notice).navigatedTo("$one/")
        assertEquals(source, tab.routeSourceUrl)
        assertNull(tab.navigatedTo("$one/?other").routeSourceUrl)
        assertTrue("https://SOURCE.example.org:443".sameWebAddress("$source/"))
        assertFalse("$one/a?x=1".sameWebAddress("$one/a?x=2"))
        assertFalse("$one/a".sameWebAddress("$one/a/"))
    }

    @Test
    fun unchangedFollowsOnlyTheCurrentMainFrameRedirectChain() {
        val loads = PendingPageLoads()
        loads.start("a", source, unchanged = true)
        assertTrue(loads.shouldSkipRouting("a", "$source/", false))
        assertFalse(loads.shouldSkipRouting("b", "$source/", false))
        assertTrue(loads.shouldSkipRouting("a", "$source/home", true))
        assertTrue(loads.shouldSkipRouting("a", "$source/home", false))
        assertFalse(loads.shouldSkipRouting("a", "$source/article", false))
        assertFalse(loads.shouldSkipRouting("a", "$source/home", false))
        loads.start("a", source)
        assertFalse(loads.shouldSkipRouting("a", "$source/other", true))
        loads.start("a", source, unchanged = true)
        loads.remove("a")
        assertFalse(loads.shouldSkipRouting("a", source, false))
    }
}
