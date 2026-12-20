package dev.libredirect.mobile.redirect

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.verify.domain.DomainVerificationManager
import android.content.pm.verify.domain.DomainVerificationUserState
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi

/** Static APK entry points, independent of the user's live service and instance catalog. */
internal enum class SupportedService(
    val title: String,
    val hosts: List<String>,
) {
    YOUTUBE("YouTube", listOf("youtube.com", "www.youtube.com", "m.youtube.com", "youtu.be")),
    REDDIT("Reddit", listOf("reddit.com", "www.reddit.com", "old.reddit.com")),
    TWITTER(
        "X / Twitter",
        listOf("x.com", "www.x.com", "mobile.x.com", "twitter.com", "www.twitter.com", "mobile.twitter.com"),
    ),
    INSTAGRAM("Instagram", listOf("instagram.com", "www.instagram.com")),
}

internal enum class HostStatus { SELECTED, VERIFIED, UNSELECTED, UNKNOWN }

internal data class WebLinkState(
    val defaultBrowser: Boolean,
    val supportedOnly: Boolean,
    val allowed: Boolean?,
    val domains: Map<String, HostStatus>,
) {
    fun active(host: String): Boolean =
        allowed == true && (domains[host] == HostStatus.SELECTED || domains[host] == HostStatus.VERIFIED)
}

internal object WebLinkSettings {
    fun browserEntry(context: Context) =
        ComponentName(context.packageName, "dev.libredirect.mobile.redirect.BrowserEntry")

    fun read(context: Context): WebLinkState {
        val supportedOnly =
            context.packageManager.getComponentEnabledSetting(browserEntry(context)) ==
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        val state = WebLinkState(isDefaultBrowser(context), supportedOnly, null, emptyMap())
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) withDomains(context, state) else state
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun withDomains(
        context: Context,
        state: WebLinkState,
    ): WebLinkState {
        val verification =
            runCatching {
                context.getSystemService(DomainVerificationManager::class.java)
                    ?.getDomainVerificationUserState(context.packageName)
            }.getOrNull() ?: return state
        val domains =
            verification.hostToStateMap.mapValues { (_, value) ->
                when (value) {
                    DomainVerificationUserState.DOMAIN_STATE_SELECTED -> HostStatus.SELECTED
                    DomainVerificationUserState.DOMAIN_STATE_VERIFIED -> HostStatus.VERIFIED
                    DomainVerificationUserState.DOMAIN_STATE_NONE -> HostStatus.UNSELECTED
                    else -> HostStatus.UNKNOWN
                }
            }
        return state.copy(allowed = verification.isLinkHandlingAllowed, domains = domains)
    }

    private fun isDefaultBrowser(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.getSystemService(RoleManager::class.java)?.isRoleHeld(RoleManager.ROLE_BROWSER) == true
        } else {
            context.packageManager.resolveActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(SetupCheck.SAMPLE_URL)),
                PackageManager.MATCH_DEFAULT_ONLY,
            )?.activityInfo?.packageName == context.packageName
        }

    // Component state persists across process death and upgrades. Avoid a second, stale preference.
    fun setSupportedOnly(
        context: Context,
        enabled: Boolean,
    ): Boolean {
        if (enabled && isDefaultBrowser(context)) return false
        val setting =
            if (enabled) {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            }
        return runCatching {
            context.packageManager.setComponentEnabledSetting(
                browserEntry(context),
                setting,
                PackageManager.DONT_KILL_APP,
            )
        }.isSuccess
    }

    fun openSettings(context: Context): Boolean {
        val uri = Uri.fromParts("package", context.packageName, null)
        val options =
            buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    add(Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, uri))
                }
                add(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
                add(Intent(Settings.ACTION_APPLICATION_SETTINGS))
            }
        return options.any { intent -> runCatching { context.startActivity(intent) }.isSuccess }
    }
}
