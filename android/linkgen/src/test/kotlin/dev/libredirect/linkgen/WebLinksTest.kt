package dev.libredirect.linkgen

import dev.libredirect.mobile.core.manifest.Frontend
import dev.libredirect.mobile.core.manifest.Manifest
import dev.libredirect.mobile.core.manifest.Route
import dev.libredirect.mobile.core.manifest.Strategy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

class WebLinksTest {
    private val frontend = Frontend("reader", "Reader", Strategy.ReplaceOrigin, listOf("https://reader.example"))
    private val route = Route("example", "Example", listOf("news.example", "example.org"), listOf(frontend))
    private val catalog = Manifest(1, 1, "2026-01-01T00:00:00Z", listOf(route))

    @Test
    fun newServiceNeedsNoRegistrationAndProducesStableFiles() {
        val extra = route.copy(id = "extra-site", name = "Another", hosts = listOf("another.example"))
        val entries = services(catalog.copy(routes = listOf(route, extra)))
        val reordered = services(catalog.copy(routes = listOf(extra, route.copy(hosts = route.hosts.reversed()))))
        assertEquals(listOf("extra-site", "example"), entries.map { it.id })
        assertEquals(overlay(entries), overlay(reordered))
        assertEquals(setup(entries), setup(reordered))
        assertTrue(setup(entries).contains("another.example"))
        val xml =
            DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(overlay(entries).byteInputStream())
        val filters = xml.getElementsByTagName("intent-filter")
        assertEquals(entries.size, filters.length)
        entries.forEachIndexed { index, service ->
            val filter = filters.item(index) as Element
            val activity = filter.parentNode as Element
            assertEquals(".redirect.RedirectActivity", activity.getAttribute("android:name"))
            assertEquals("true", activity.getAttribute("android:exported"))
            assertEquals("false", filter.getAttribute("android:autoVerify"))
            val data = filter.getElementsByTagName("data")
            val elements = (0 until data.length).map { data.item(it) as Element }
            assertEquals(service.hosts, elements.map { it.getAttribute("android:host") }.filter { it.isNotEmpty() })
            val schemes = elements.map { it.getAttribute("android:scheme") }.filter { it.isNotEmpty() }
            assertEquals(listOf("http", "https"), schemes)
        }
    }

    @Test
    fun excludesInfrastructureAndDestinations() {
        val hosts =
            listOf("reader.example", "t.co", "cdn.example.org", "pbs.twimg.com", "google.com", "l.instagram.com")
        assertTrue(services(catalog.copy(routes = listOf(route.copy(hosts = hosts)))).isEmpty())
    }

    @Test
    fun unsupportedFrontendsDoNotClaimTheirHosts() {
        val original = Frontend("original", "Original", Strategy.Passthrough)
        val unsupported = listOf(original, frontend.copy(instances = emptyList()))
        assertTrue(services(catalog.copy(routes = listOf(route.copy(frontends = unsupported)))).isEmpty())
    }

    @Test
    fun regexCandidatesMustStillMatchAndRespectExactRoutePriority() {
        val medium = route.copy(id = "medium", hosts = emptyList(), hostPatterns = listOf("^medium\\.com$"))
        val exact = route.copy(hosts = listOf("medium.com"))
        assertEquals(listOf("medium.com"), services(catalog.copy(routes = listOf(medium))).single().hosts)
        val entries = services(catalog.copy(routes = listOf(medium, exact)))
        assertEquals("example", entries.single().id)
        assertFalse(overlay(entries).contains("www.medium.com"))
    }

    @Test
    fun invalidAndDuplicateHostsFailTheBuild() {
        for (hosts in listOf(listOf("*.example.org"), listOf("example.org", "example.org"), listOf("a.com/path"))) {
            assertThrows(IllegalArgumentException::class.java) {
                services(catalog.copy(routes = listOf(route.copy(hosts = hosts))))
            }
        }
    }

    @Test
    fun serviceNamesAreEscapedInGeneratedCode() {
        val title = "Reader \"test\" \$name\n"
        val code = setup(services(catalog.copy(routes = listOf(route.copy(name = title)))))
        assertTrue(code.contains("Reader \\\"test\\\" \\\$name\\n"))
    }
}
