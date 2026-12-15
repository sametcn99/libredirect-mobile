package dev.libredirect.mobile.redirect

import android.app.Activity
import android.app.Instrumentation
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.libredirect.mobile.MainActivity
import dev.libredirect.mobile.browser.BrowserLauncher
import dev.libredirect.mobile.core.routing.InstanceSelection
import dev.libredirect.mobile.settings.AppSettings
import dev.libredirect.mobile.settings.SettingsRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * End-to-end intent tests for the redirect entry point (§6). These need a
 * device/emulator (`connectedDebugAndroidTest`); they verify that a routed
 * ACTION_VIEW lands in the in-app browser with the redirect metadata intact.
 */
@RunWith(AndroidJUnit4::class)
class RedirectRoutingTest {
    @Test
    fun routedLinkOpensInAppBrowserWithMetadata() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val settings = SettingsRepository(context)
        val previous = runBlocking { settings.current() }
        val original = "https://youtu.be/f-o_o?t=30&si=share"
        val launches = LinkedBlockingQueue<Intent>()
        // Capture the real outgoing intent without loading a remote page.
        val monitor =
            object : Instrumentation.ActivityMonitor() {
                override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
                    if (intent.action != BrowserLauncher.ACTION_OPEN_IN_APP_BROWSER) return null
                    launches.add(intent)
                    return Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null)
                }
            }
        instrumentation.addMonitor(monitor)
        try {
            val testSettings =
                AppSettings(
                    selectedFrontends = mapOf("youtube" to "invidious"),
                    instanceSelections =
                        mapOf("youtube/invidious" to InstanceSelection.Custom("https://video.example")),
                )
            runBlocking { settings.importAll(testSettings) }
            val intent =
                Intent(context, RedirectActivity::class.java).apply {
                    action = Intent.ACTION_VIEW
                    data = Uri.parse(original)
                }
            ActivityScenario.launch<RedirectActivity>(intent).use { it.awaitDestroyed() }
            val browserIntent = requireNotNull(launches.poll(HANDOFF_TIMEOUT_SECONDS, TimeUnit.SECONDS))
            assertEquals(ComponentName(context, MainActivity::class.java), browserIntent.component)
            val reuse = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            assertEquals(reuse, browserIntent.flags and reuse)
            assertEquals("https://video.example/watch?v=f-o_o&t=30", browserIntent.dataString)
            assertEquals(original, browserIntent.getStringExtra(BrowserLauncher.EXTRA_ORIGINAL_URL))
            assertEquals("youtube", browserIntent.getStringExtra(BrowserLauncher.EXTRA_ROUTE_ID))
            assertEquals("invidious", browserIntent.getStringExtra(BrowserLauncher.EXTRA_FRONTEND_ID))
            assertEquals(0, launches.size)
        } finally {
            instrumentation.removeMonitor(monitor)
            runBlocking { settings.importAll(previous) }
        }
    }

    @Test
    fun malformedViewIsDroppedWithoutSearchingOrLaunchingABrowser() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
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
            for (input in listOf("javascript:alert(1)", "https:///missing-host")) {
                val intent =
                    Intent(context, RedirectActivity::class.java).apply {
                        action = Intent.ACTION_VIEW
                        data = Uri.parse(input)
                    }
                ActivityScenario.launch<RedirectActivity>(intent).use { it.awaitDestroyed() }
            }
            assertEquals(0, launches.size)
        } finally {
            instrumentation.removeMonitor(monitor)
        }
    }
}

private const val HANDOFF_TIMEOUT_SECONDS = 10L
