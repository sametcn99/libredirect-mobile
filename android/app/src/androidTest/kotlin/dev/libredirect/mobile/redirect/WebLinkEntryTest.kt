package dev.libredirect.mobile.redirect

import android.app.Activity
import android.app.Instrumentation
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.libredirect.mobile.browser.BrowserLauncher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WebLinkEntryTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val manager = context.packageManager
    private val router = ComponentName(context, RedirectActivity::class.java)
    private val browser = WebLinkSettings.browserEntry(context)

    @Test
    fun installedPackageOffersExactlyTheSetupHosts() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val state = WebLinkSettings.read(context)
            assertEquals(supportedServices.flatMap { it.hosts }.toSet(), state.domains.keys)
        }
        val fallback = manager.getActivityInfo(ComponentName(context, AskFallbackActivity::class.java), 0)
        assertFalse(fallback.exported)
    }

    @Test
    fun supportedOnlyModeKeepsSharingAndSpecificFiltersAndRestoresBrowserEligibility() {
        val initial = WebLinkSettings.read(context)
        assumeFalse(initial.defaultBrowser)
        try {
            assertTrue(WebLinkSettings.setSupportedOnly(context, true))
            assertTrue(WebLinkSettings.read(context).supportedOnly)
            assertTrue(handlers(webLink("https://example.org/")).isEmpty())
            assertTrue(handlers(webLink("https://youtube.com.example.org/")).isEmpty())
            assertTrue(handlers(webLink("https://instagram.com.example.org/")).isEmpty())
            assertTrue(handlers(webLink("https://m.instagram.com/")).isEmpty())
            assertTrue(handlers(webLink("https://l.instagram.com/")).isEmpty())
            val excluded =
                listOf(
                    "google.com", "www.google.com", "t.co", "pbs.twimg.com", "i.ytimg.com", "i.pinimg.com",
                    "raw.githubusercontent.com", "chatgpt.com", "random.medium.com", "api.pinterest.com",
                )
            excluded.forEach { host -> assertTrue(host, handlers(webLink("https://$host/")).isEmpty()) }
            supportedServices.flatMap { it.hosts }.forEach { host ->
                assertEquals(host, setOf(router), handlers(webLink("http://$host/")))
                assertEquals(host, setOf(router), handlers(webLink("https://$host/some/path?q=1#fragment")))
            }
            assertTrue(router in handlers(Intent(Intent.ACTION_SEND).setType("text/plain")))
            assertTrue(router in handlers(Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain")))
            assertTrue(WebLinkSettings.setSupportedOnly(context, false))
            assertEquals(setOf(browser), handlers(webLink("https://example.org/")))
        } finally {
            WebLinkSettings.setSupportedOnly(context, initial.supportedOnly)
        }
    }

    @Test
    fun chooserExcludesBothEntryPointsForAnOriginalUrl() {
        var chooser: Intent? = null
        val monitor =
            object : Instrumentation.ActivityMonitor() {
                override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
                    if (intent.action != Intent.ACTION_CHOOSER) return null
                    chooser = intent
                    return Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null)
                }
            }
        instrumentation.addMonitor(monitor)
        try {
            BrowserLauncher(context).launch(context, "https://www.reddit.com/", BrowserLauncher.ASK_PACKAGE)
            @Suppress("DEPRECATION")
            val excluded = requireNotNull(chooser).getParcelableArrayExtra(Intent.EXTRA_EXCLUDE_COMPONENTS)
            assertEquals(setOf(router, browser), excluded?.toSet())
        } finally {
            instrumentation.removeMonitor(monitor)
        }
    }

    private fun webLink(url: String) = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)

    // Limit this query to our package to inspect the installed APK independently of user defaults.
    private fun handlers(intent: Intent): Set<ComponentName> =
        manager.queryIntentActivities(intent.setPackage(context.packageName), PackageManager.MATCH_ALL)
            .map { ComponentName(it.activityInfo.packageName, it.activityInfo.name) }.toSet()
}
