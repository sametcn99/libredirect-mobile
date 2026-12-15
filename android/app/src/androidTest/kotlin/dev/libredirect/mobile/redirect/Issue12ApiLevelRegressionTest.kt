package dev.libredirect.mobile.redirect

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.libredirect.mobile.browser.BrowserLauncher
import dev.libredirect.mobile.core.manifest.ManifestJson
import dev.libredirect.mobile.core.routing.InstanceSelection
import dev.libredirect.mobile.core.routing.RoutingContext
import dev.libredirect.mobile.core.routing.RoutingResult
import dev.libredirect.mobile.core.routing.UrlRouter
import dev.libredirect.mobile.core.url.QueryParams
import dev.libredirect.mobile.core.url.QueryString
import dev.libredirect.mobile.core.url.TrackingParams
import dev.libredirect.mobile.core.url.UrlParser
import dev.libredirect.mobile.core.url.UrlUnwrapper
import dev.libredirect.mobile.settings.AppSettings
import dev.libredirect.mobile.settings.SettingsRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.LinkedBlockingQueue

/**
 * Issue #12 regression coverage on a REAL Android runtime
 * (`connectedDebugAndroidTest`). JVM unit tests cannot catch this bug class:
 * the desktop JDK ships the Java 10 `URLDecoder.decode(String, Charset)`
 * overload, so the old code passed every JVM test while throwing
 * `NoSuchMethodError` on devices below API 33. Run this suite against an
 * API 26-32 emulator (e.g. the libredirect-api28 AVD) to exercise the older runtime.
 */
@RunWith(AndroidJUnit4::class)
class Issue12ApiLevelRegressionTest {
    private val instagramHlLink = "https://www.instagram.com/reel/DTqr4mTElos/?hl=en"

    @Test
    fun queryParamStrippingWorksOnDeviceRuntime() {
        val parsed = UrlParser.parse(instagramHlLink)!!
        val stripped = QueryParams.stripShareTags(instagramHlLink, parsed)
        assertEquals("https://www.instagram.com/reel/DTqr4mTElos/", stripped.url)
        assertEquals(1, stripped.removedCount)
    }

    @Test
    fun trackingParamDecodingWorksOnDeviceRuntime() {
        // The percent-encoded name exercises URLDecoder through the legacy
        // String overload — the exact call that used to throw NoSuchMethodError.
        assertEquals("id=7", TrackingParams.cleanQuery("utm%5Fsource=x&id=7", "example.org"))
    }

    @Test
    fun wrapperUnwrappingWorksOnDeviceRuntime() {
        assertEquals(
            "https://www.instagram.com/reel/DTqr4mTElos/?hl=en",
            UrlUnwrapper.unwrapOnce(
                "https://www.google.com/url?q=https%3A%2F%2Fwww.instagram.com%2Freel%2FDTqr4mTElos%2F%3Fhl%3Den",
            ),
        )
    }

    @Test
    fun queryStringFindAndEncodeRoundTripOnDeviceRuntime() {
        val encoded = QueryString.encode("çift güven")
        assertEquals("çift güven", QueryString.find("k=$encoded", "k"))
    }

    @Test
    fun bundledManifestRedirectsInstagramHlLinkOnDeviceRuntime() {
        val targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        val manifest =
            targetContext.assets.open("routes.json").bufferedReader().use { reader ->
                ManifestJson.decode(reader.readText())
            }
        val result = UrlRouter(manifest).resolve(instagramHlLink, RoutingContext())
        assertTrue("Expected a redirect, got $result", result is RoutingResult.Redirect)
        assertEquals("instagram", (result as RoutingResult.Redirect).routeId)
    }

    @Test
    fun reportedLinksReachExternalBrowserWithPostIdsIntact() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val external =
            BrowserLauncher(context).installedBrowsers()
                .firstOrNull { it.packageName != BrowserLauncher.IN_APP_BROWSER_PACKAGE }
                ?.packageName
        val links =
            listOf(
                instagramHlLink,
                "https://instagram.com/p/Da_2rc7CNeT/?hl=en",
                "https://www.instagram.com/reel/Dc9VSQ2NpCp/?hl=en",
                instagramHlLink.substringBefore('?'),
                "$instagramHlLink&igsh=share&utm%5Fsource=test",
                "$instagramHlLink&xtok=1&dlrf=2&srtk=3",
            )
        withHandoff(external ?: BrowserLauncher.ASK_PACKAGE) { launch ->
            for (link in links) {
                val outgoing = launch(link)
                val view =
                    if (external == null) {
                        assertEquals(Intent.ACTION_CHOOSER, outgoing.action)
                        @Suppress("DEPRECATION")
                        requireNotNull(outgoing.getParcelableExtra<Intent>(Intent.EXTRA_INTENT))
                    } else {
                        assertEquals(external, outgoing.`package`)
                        outgoing
                    }
                assertEquals(Intent.ACTION_VIEW, view.action)
                val target = requireNotNull(view.data)
                assertEquals("https", target.scheme)
                assertEquals("photos.example", target.host)
                assertEquals(Uri.parse(link).encodedPath, target.encodedPath)
                assertTrue(target.queryParameterNames.intersect(setOf("hl", "igsh", "utm_source")).isEmpty())
            }
        }
    }

    @Test
    fun reportedLinkReachesBuiltInBrowserWithOriginalAndCleanTarget() {
        withHandoff(BrowserLauncher.IN_APP_BROWSER_PACKAGE) { launch ->
            val outgoing = launch(instagramHlLink)
            assertEquals(BrowserLauncher.ACTION_OPEN_IN_APP_BROWSER, outgoing.action)
            assertEquals("https://photos.example/reel/DTqr4mTElos/", outgoing.dataString)
            assertEquals(instagramHlLink, outgoing.getStringExtra(BrowserLauncher.EXTRA_ORIGINAL_URL))
            assertEquals("instagram", outgoing.getStringExtra(BrowserLauncher.EXTRA_ROUTE_ID))
        }
    }

    // A caught linkage error also finishes RedirectActivity. Require the outgoing intent
    // and intercept it before it can load a remote page or open the system chooser.
    private fun withHandoff(
        browser: String,
        verify: ((String) -> Intent) -> Unit,
    ) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val settings = SettingsRepository(context)
        val previous = runBlocking { settings.current() }
        val configured =
            AppSettings(
                selectedBrowserPackage = browser,
                selectedFrontends = mapOf("instagram" to "kittygram"),
                instanceSelections =
                    mapOf("instagram/kittygram" to InstanceSelection.Custom("https://photos.example")),
                shortLinkResolveEnabled = true,
                queryParamStripEnabled = true,
                autoFailoverEnabled = false,
            )
        val launches = LinkedBlockingQueue<Intent>()
        val monitor =
            object : Instrumentation.ActivityMonitor() {
                override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
                    if (intent.component?.className == RedirectActivity::class.java.name) return null
                    launches.add(intent)
                    return Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null)
                }
            }
        instrumentation.addMonitor(monitor)
        try {
            runBlocking { settings.importAll(configured) }
            verify { link ->
                val incoming =
                    Intent(context, RedirectActivity::class.java).apply {
                        action = Intent.ACTION_VIEW
                        data = Uri.parse(link)
                        putExtra(Intent.EXTRA_REFERRER, Uri.parse("android-app://com.whatsapp"))
                    }
                ActivityScenario.launch<RedirectActivity>(incoming).use { scenario ->
                    scenario.awaitDestroyed()
                    assertEquals(Lifecycle.State.DESTROYED, scenario.state)
                }
                assertEquals("Expected one browser handoff for $link", 1, launches.size)
                launches.remove()
            }
        } finally {
            instrumentation.removeMonitor(monitor)
            runBlocking { settings.importAll(previous) }
        }
    }
}
