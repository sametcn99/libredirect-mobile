package dev.libredirect.mobile.ui.browser

import android.content.pm.PackageManager
import android.net.Uri
import android.os.SystemClock
import android.util.Base64
import android.view.MotionEvent
import android.webkit.WebView
import androidx.core.view.allViews
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import dev.libredirect.mobile.MainActivity
import dev.libredirect.mobile.downloads.DownloadStatus
import dev.libredirect.mobile.settings.BackupOptions
import dev.libredirect.mobile.settings.SettingsRepository
import dev.libredirect.mobile.ui.MainViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Exercise the actual browser surface with local content. No public server or user file is needed. */
@RunWith(AndroidJUnit4::class)
class BrowserRecoveryTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val settings = SettingsRepository(context)

    private fun await(
        description: String,
        condition: () -> Boolean,
    ) {
        val deadline = SystemClock.elapsedRealtime() + TIMEOUT
        while (!condition()) {
            check(SystemClock.elapsedRealtime() < deadline) { "Timed out waiting for $description" }
            SystemClock.sleep(INTERVAL)
        }
    }

    private fun withPage(test: (MainActivity, BrowserViewModel, WebView) -> Unit) {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var activity: MainActivity
            lateinit var model: BrowserViewModel
            scenario.onActivity {
                activity = it
                model = ViewModelProvider(it)[BrowserViewModel::class.java]
            }
            await("session") { model.uiState.value.ready }
            // A restored WebView may still be attached until Compose applies the new tab.
            // Wait for the local start page to displace it before creating our offline page.
            scenario.onActivity { model.openNewTab() }
            val local = model.uiState.value.activeTabId
            await("native start page") {
                var empty = false
                scenario.onActivity { empty = it.window.decorView.allViews.none { node -> node is WebView } }
                empty
            }
            scenario.onActivity { model.openNewTab("about:blank") }
            val id = model.uiState.value.activeTabId
            try {
                var view: WebView? = null
                await("attached WebView") {
                    scenario.onActivity {
                        view =
                            it.window.decorView.allViews.filterIsInstance<WebView>().firstOrNull { page ->
                                page.isShown && page.url == "about:blank" && page.progress == 100
                            }
                    }
                    view != null
                }
                test(activity, model, requireNotNull(view))
            } finally {
                instrumentation.runOnMainSync { model.closeTabs(setOf(local, id)) }
            }
        }
    }

    @Test
    fun fullBackupPreviewsAndRestoresLayoutAndBookmarkWithoutReplacingTabs() {
        val previous = runBlocking { settings.current() }
        val data = BrowserDataRepository(context)
        val file = File.createTempFile("browser-backup", ".json", context.cacheDir)
        val url = "https://example.org/${file.name}"
        val layout = previous.browserLayout.copy(top = !previous.browserLayout.top, pinned = listOf(url))
        val uri = Uri.fromFile(file)
        try {
            runBlocking {
                settings.updateBrowserLayout { layout }
                data.addBookmark("Offline test", url)
            }
            withPage { activity, model, _ ->
                val id = model.uiState.value.activeTabId
                lateinit var main: MainViewModel
                instrumentation.runOnMainSync { main = ViewModelProvider(activity)[MainViewModel::class.java] }
                instrumentation.runOnMainSync { main.exportSettingsTo(uri, BackupOptions(bookmarks = true)) }
                await("backup file") { file.length() > 0 && file.readText().endsWith("}") }
                runBlocking {
                    settings.updateBrowserLayout { previous.browserLayout }
                    data.removeBookmarkByUrl(url)
                }
                await("reset") { model.uiState.value.layout == previous.browserLayout }
                instrumentation.runOnMainSync { main.importSettingsFrom(uri) }
                await("import preview") { main.uiState.value.pendingSettingsImport != null }
                assertEquals(previous.browserLayout, model.uiState.value.layout)
                instrumentation.runOnMainSync { main.applyPendingImport(replaceConflicts = false) }
                await("restored preferences and bookmark") {
                    model.uiState.value.let { state -> state.layout == layout && state.bookmarks.any { it.url == url } }
                }
                assertEquals(id, model.uiState.value.activeTabId)
            }
        } finally {
            file.delete()
            runBlocking {
                data.removeBookmarkByUrl(url)
                settings.updateBrowserLayout { previous.browserLayout }
            }
        }
    }

    @Test
    fun dataDownloadWaitsForConfirmationAndSavesChosenName() {
        val previous = runBlocking { settings.current().askBeforeDownload }
        val name = "browser-${SystemClock.elapsedRealtime()}.txt"
        try {
            runBlocking { settings.setAskBeforeDownload(true) }
            withPage { _, model, web ->
                instrumentation.runOnMainSync {
                    web.evaluateJavascript(
                        "const a=document.createElement('a');a.href='data:text/plain,offline';" +
                            "a.download='test.txt';document.body.appendChild(a);a.click()",
                        null,
                    )
                }
                await("download confirmation") { model.uiState.value.pendingDownloadRequest != null }
                assertFalse(model.uiState.value.downloads.any { it.fileName == name })
                instrumentation.runOnMainSync { model.confirmPendingDownload(name, wifiOnly = false) }
                try {
                    await("published file") {
                        model.uiState.value.downloads.any {
                            it.fileName == name && it.status == DownloadStatus.COMPLETED
                        }
                    }
                } finally {
                    model.uiState.value.downloads.find { it.fileName == name }?.let { item ->
                        instrumentation.runOnMainSync { model.removeDownload(item.id, deleteFile = true) }
                    }
                }
            }
        } finally {
            runBlocking { settings.setAskBeforeDownload(previous) }
        }
    }

    @Test
    @SdkSuppress(minSdkVersion = 29)
    fun rendererExitCanRetryInTheSameTab() {
        withPage { activity, model, web ->
            val id = model.uiState.value.activeTabId
            await("running renderer") {
                var started = false
                instrumentation.runOnMainSync { started = web.webViewRenderProcess?.terminate() == true }
                started
            }
            await("recoverable error") { model.uiState.value.activeTab?.rendererLost == true }
            assertTrue(requireNotNull(model.uiState.value.activeTab).pageError)
            instrumentation.waitForIdleSync()
            instrumentation.runOnMainSync { model.reloadActiveTab() }
            await("new WebView") {
                var replaced = false
                instrumentation.runOnMainSync {
                    replaced = activity.window.decorView.allViews.any { it is WebView && it !== web }
                }
                replaced
            }
            assertEquals(id, model.uiState.value.activeTabId)
            assertFalse(requireNotNull(model.uiState.value.activeTab).pageError)
        }
    }

    @Test
    fun localVideoGoesFullscreenAndEntersPictureInPicture() {
        assumeTrue(context.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE))
        val clip = instrumentation.context.assets.open("browser-offline.webm").use { it.readBytes() }
        val source = "data:video/webm;base64," + Base64.encodeToString(clip, Base64.NO_WRAP)
        withPage { activity, model, web ->
            instrumentation.runOnMainSync {
                web.evaluateJavascript(
                    "const v=document.createElement('video');v.loop=true;v.muted=true;v.src='$source';" +
                        // Android 9's stock WebView 66 exposes only the prefixed fullscreen API.
                        "document.onclick=()=>(v.requestFullscreen || v.webkitRequestFullscreen).call(v);" +
                        "document.body.appendChild(v);v.play().then(()=>document.title='playing')",
                    null,
                )
            }
            await("video playback") { model.uiState.value.activeTab?.title == "playing" }
            instrumentation.runOnMainSync {
                val now = SystemClock.uptimeMillis()
                for (event in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
                    val touch = MotionEvent.obtain(now, now, event, web.width / 2f, web.height / 2f, 0)
                    web.dispatchTouchEvent(touch)
                    touch.recycle()
                }
            }
            await("fullscreen") { model.shouldEnterPictureInPicture() }
            instrumentation.waitForIdleSync()
            instrumentation.runOnMainSync { instrumentation.callActivityOnUserLeaving(activity) }
            await("picture in picture") { model.uiState.value.isInPipMode }
            assertTrue(activity.isInPictureInPictureMode)
            instrumentation.runOnMainSync { model.exitFullscreenVideo() }
            assertFalse(model.shouldEnterPictureInPicture())
        }
    }

    private companion object {
        const val INTERVAL = 100L
        const val TIMEOUT = 12000L
    }
}
