package dev.libredirect.mobile.browser

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import dev.libredirect.mobile.R
import dev.libredirect.mobile.redirect.RedirectActivity
import dev.libredirect.mobile.redirect.WebLinkSettings

/**
 * Redirect metadata for links routed to this app's own in-app browser: the
 * pre-redirection link plus the route/frontend/instance that produced the
 * destination, so the browser tab can keep the original link and offer
 * "try another instance" later.
 */
data class InAppRedirectInfo(
    val originalUrl: String,
    val routeId: String,
    val frontendId: String,
    val instance: String?,
)

/**
 * Redirect-loop prevention (project plan §19) lives here: the launch intent
 * always either carries an explicit target package, or — when no preferred
 * or system-default browser is known — an app chooser that has this app's
 * own components excluded via [Intent.EXTRA_EXCLUDE_COMPONENTS], so this
 * app can never end up back in its own hands regardless of what the user
 * or system picks.
 */
class BrowserLauncher(
    private val packageManager: PackageManager,
    private val ownPackageName: String,
    private val inAppBrowserLabel: String = "LibRedirect Browser",
) {
    constructor(context: Context) : this(
        packageManager = context.packageManager,
        ownPackageName = context.packageName,
        inAppBrowserLabel = context.getString(R.string.browser_in_app_label),
    )

    fun installedBrowsers(): List<BrowserInfo> {
        val externalBrowsers =
            packageManager
                .queryIntentActivities(probeIntent(), PackageManager.MATCH_ALL)
                .map { it.activityInfo.packageName }
                .distinct()
                .filterNot { it == ownPackageName }
                .map { pkg ->
                    val label =
                        try {
                            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
                        } catch (_: PackageManager.NameNotFoundException) {
                            pkg
                        }
                    BrowserInfo(packageName = pkg, label = label)
                }
        return listOf(BrowserInfo(packageName = IN_APP_BROWSER_PACKAGE, label = inAppBrowserLabel)) +
            externalBrowsers
    }

    fun isInstalled(packageName: String): Boolean =
        packageName == IN_APP_BROWSER_PACKAGE ||
            (packageName != SYSTEM_DEFAULT_PACKAGE && installedBrowsers().any { it.packageName == packageName })

    /**
     * @param preferredPackage a user-chosen browser (Phase 6 settings). Falls back to the
     * system default browser, then to an exclusion-chooser, if unset or no longer installed.
     * @param redirect original-link metadata, only honored when opening this app's
     * own in-app browser.
     */
    fun launch(
        context: Context,
        url: String,
        preferredPackage: String?,
        redirect: InAppRedirectInfo? = null,
    ): Boolean = launchOutcome(context, url, preferredPackage, redirect) != LaunchOutcome.FAILED

    enum class LaunchOutcome { IN_APP, EXTERNAL, CHOOSER, FAILED }

    fun launchOutcome(
        context: Context,
        url: String,
        preferredPackage: String?,
        redirect: InAppRedirectInfo? = null,
    ): LaunchOutcome {
        if (preferredPackage == IN_APP_BROWSER_PACKAGE) {
            val intent =
                Intent().apply {
                    component = ComponentName(context.packageName, MAIN_ACTIVITY_CLASS_NAME)
                    action = ACTION_OPEN_IN_APP_BROWSER
                    data = Uri.parse(url)
                    // RedirectActivity can sit above the browser. Bring the existing session
                    // back to the top and deliver this link through MainActivity.onNewIntent.
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    redirect?.let {
                        putExtra(EXTRA_ORIGINAL_URL, it.originalUrl)
                        putExtra(EXTRA_ROUTE_ID, it.routeId)
                        putExtra(EXTRA_FRONTEND_ID, it.frontendId)
                        putExtra(EXTRA_INSTANCE, it.instance)
                    }
                }
            return if (tryStart(context, intent)) LaunchOutcome.IN_APP else LaunchOutcome.FAILED
        }

        val target =
            when (preferredPackage) {
                ASK_PACKAGE -> null
                null, SYSTEM_DEFAULT_PACKAGE -> systemDefaultBrowserPackage()
                else -> preferredPackage.takeIf { canHandle(url, it) }
            }
        // NEW_TASK on the VIEW launches: callers may start these from a
        // non-activity context (RedirectActivity routes on the application
        // scope), where starting an activity without a task flag throws.
        val targetIntent =
            if (target != null) {
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    setPackage(target)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                Intent.createChooser(
                    Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    null,
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    putExtra(
                        Intent.EXTRA_EXCLUDE_COMPONENTS,
                        arrayOf(
                            ComponentName(context, RedirectActivity::class.java),
                            WebLinkSettings.browserEntry(context),
                        ),
                    )
                }
            }
        return if (tryStart(context, targetIntent)) {
            if (target == null) LaunchOutcome.CHOOSER else LaunchOutcome.EXTERNAL
        } else if (target != null) {
            launchOutcome(context, url, ASK_PACKAGE, redirect)
        } else {
            LaunchOutcome.FAILED
        }
    }

    private fun canHandle(
        url: String,
        target: String,
    ): Boolean =
        target != ownPackageName &&
            packageManager.resolveActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(target), PackageManager.MATCH_DEFAULT_ONLY,
            ) != null

    fun installedTargets(url: String): List<BrowserInfo> =
        (
            installedBrowsers() +
                packageManager.queryIntentActivities(
                    Intent(Intent.ACTION_VIEW, Uri.parse(url)),
                    PackageManager.MATCH_ALL,
                ).filterNot { it.activityInfo.packageName == ownPackageName }
                    .map { BrowserInfo(it.activityInfo.packageName, it.loadLabel(packageManager).toString()) }
        )
            .distinctBy { it.packageName }

    private fun systemDefaultBrowserPackage(): String? {
        val resolved = packageManager.resolveActivity(probeIntent(), PackageManager.MATCH_DEFAULT_ONLY)
        val pkg = resolved?.activityInfo?.packageName ?: return null
        return pkg.takeUnless { it == ownPackageName }
    }

    private fun tryStart(
        context: Context,
        intent: Intent,
    ): Boolean =
        try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }

    private fun probeIntent(): Intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.org"))

    companion object {
        const val IN_APP_BROWSER_PACKAGE = "dev.libredirect.mobile.inapp"
        const val SYSTEM_DEFAULT_PACKAGE = "system"
        const val ASK_PACKAGE = "ask"
        const val ACTION_OPEN_IN_APP_BROWSER = "dev.libredirect.mobile.ACTION_OPEN_IN_APP_BROWSER"
        const val EXTRA_ORIGINAL_URL = "dev.libredirect.mobile.EXTRA_ORIGINAL_URL"
        const val EXTRA_ROUTE_ID = "dev.libredirect.mobile.EXTRA_ROUTE_ID"
        const val EXTRA_FRONTEND_ID = "dev.libredirect.mobile.EXTRA_FRONTEND_ID"
        const val EXTRA_INSTANCE = "dev.libredirect.mobile.EXTRA_INSTANCE"
        private const val MAIN_ACTIVITY_CLASS_NAME = "dev.libredirect.mobile.MainActivity"
    }
}
