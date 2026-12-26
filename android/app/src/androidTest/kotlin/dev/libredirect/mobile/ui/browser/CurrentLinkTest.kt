package dev.libredirect.mobile.ui.browser

import android.content.res.Configuration
import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.libredirect.mobile.MainActivity
import dev.libredirect.mobile.R
import java.util.concurrent.ConcurrentLinkedQueue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Real WebView URL normalization and app routing callbacks, with every response served locally. */
@RunWith(AndroidJUnit4::class)
class CurrentLinkTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val completed = ConcurrentLinkedQueue<String>()

    private fun useLocalPages(model: BrowserViewModel, id: String) {
        val activity = compose.activity
        val night = activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val dark = model.uiState.value.pageTheme.isDark(night == Configuration.UI_MODE_NIGHT_YES)
        val view = model.getOrCreateWebView(id, activity, dark)
        val delegate = view.webViewClient
        view.settings.blockNetworkLoads = true
        view.webViewClient =
            object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) =
                    WebResourceResponse("text/html", "UTF-8", "<title>Local page</title>".byteInputStream())

                override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                    delegate.onPageStarted(view, url, favicon)
                }

                override fun onPageFinished(view: WebView, url: String) {
                    delegate.onPageFinished(view, url)
                    completed.add(url)
                }
            }
    }

    private fun openPanel() {
        val activity = compose.activity
        val secure = activity.getString(R.string.browser_secure_connection)
        compose.onNodeWithContentDescription(activity.getString(R.string.chrome_site_security, secure)).performClick()
    }

    @Test
    fun switchInstanceThenOpenUnmodifiedInTheSameTab() {
        val model = compose.runOnIdle { ViewModelProvider(compose.activity)[BrowserViewModel::class.java] }
        compose.waitUntil(TIMEOUT) { model.uiState.value.ready }
        val id =
            compose.runOnIdle {
                model.openNewTab()
                val id = model.uiState.value.activeTabId
                useLocalPages(model, id)
                model.navigateActiveTab("x.com")
                id
            }
        try {
            compose.waitUntil(TIMEOUT) {
                val current = model.uiState.value.activeTab
                current?.routeSourceUrl == "https://x.com" && completed.contains(current.url)
            }
            val options = requireNotNull(model.uiState.value.activeTab?.let { model.currentInstanceOptions(it) })
            assertTrue(options.currentIndex >= 0)
            val next = options.instances.first { it != options.instances[options.currentIndex] }
            openPanel()
            compose.onNodeWithText(compose.activity.getString(R.string.chrome_instance))
                .performScrollTo().performClick()
            compose.onNodeWithText(next).performScrollTo().assertIsDisplayed()
            compose.waitForIdle()
            compose.onNodeWithText(next).performClick()
            compose.runOnIdle {
                assertEquals(next, model.uiState.value.activeTab?.lastRedirect?.instance)
            }
            compose.waitUntil(TIMEOUT) { completed.any { it.sameWebAddress(next) } }
            assertEquals("https://x.com", model.uiState.value.activeTab?.routeSourceUrl)
            openPanel()
            compose.onNodeWithText(compose.activity.getString(R.string.inspect_unmodified))
                .performScrollTo().performClick()
            compose.waitUntil(TIMEOUT) { "https://x.com/" in completed }
            val active = requireNotNull(model.uiState.value.activeTab)
            assertEquals(id, active.id)
            assertEquals("https://x.com/", active.url)
            assertNull(active.lastRedirect)
            compose.runOnIdle { model.navigateActiveTab("x.com") }
            compose.waitUntil(TIMEOUT) { model.uiState.value.activeTab?.routeSourceUrl == "https://x.com" }
        } finally {
            compose.runOnIdle { model.closeTab(id) }
        }
    }

    private companion object {
        const val TIMEOUT = 15000L
    }
}
