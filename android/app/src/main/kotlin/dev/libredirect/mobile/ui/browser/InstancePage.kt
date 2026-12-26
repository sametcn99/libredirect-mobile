package dev.libredirect.mobile.ui.browser

import dev.libredirect.mobile.core.manifest.Frontend
import dev.libredirect.mobile.core.manifest.Manifest
import dev.libredirect.mobile.core.manifest.Route
import dev.libredirect.mobile.core.routing.InstanceSelection
import dev.libredirect.mobile.core.routing.RoutingResult
import dev.libredirect.mobile.core.routing.UrlRouter
import dev.libredirect.mobile.core.url.UrlParser
import dev.libredirect.mobile.settings.AppSettings
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** The picker must not navigate a different page if the tab changes underneath it. */
data class InstancePage(val tabId: String, val url: String, val original: String, val onFrontend: Boolean) {
    internal fun matches(other: InstancePage): Boolean {
        val sameTab = tabId == other.tabId && onFrontend == other.onFrontend
        return sameTab && url.sameWebAddress(other.url) && original.sameWebAddress(other.original)
    }
}

/** A refreshed server list may be reordered while the picker is open. Validate against the live list. */
internal fun InstanceAlternatives.samePageAs(other: InstanceAlternatives): Boolean {
    val sameFrontend = routeId == other.routeId && frontendId == other.frontendId
    return sameFrontend && other.page?.let { page?.matches(it) } == true
}

private data class ServingFrontend(val route: Route, val frontend: Frontend)

internal fun pageOrigin(url: String): String? {
    val parsed = url.toHttpUrlOrNull()?.takeIf { it.username.isEmpty() && it.password.isEmpty() } ?: return null
    return parsed.scheme + "://" + parsed.toString().substringAfter("://").substringBefore('/')
}

/** Recognize a frontend even after following an internal link or opening an instance URL directly. */
private fun Manifest.servingFrontend(
    tab: BrowserTab,
    origin: String,
    settings: AppSettings,
): ServingFrontend? {
    val notice = tab.lastRedirect?.takeIf { tab.routeSourceUrl != null }
    val matches =
        routes.flatMap { route ->
            route.frontends.mapNotNull { frontend ->
                val selection = settings.instanceSelections["${route.id}/${frontend.id}"]
                val custom = (selection as? InstanceSelection.Custom)?.instance
                if (origin in frontend.instances || origin == custom) ServingFrontend(route, frontend) else null
            }
        }
    return matches.singleOrNull { it.route.id == notice?.routeId && it.frontend.id == notice.frontendId }
        ?: matches.singleOrNull()
}

internal fun instanceOptions(
    tab: BrowserTab,
    manifest: Manifest,
    settings: AppSettings,
): InstanceAlternatives? {
    val origin = pageOrigin(tab.url)
    if (origin == null || !settings.routingEnabled || settings.isRoutingPaused()) return null
    val serving = manifest.servingFrontend(tab, origin, settings)
    val target = serving ?: sourceFrontend(tab, manifest, settings)
    return target
        ?.takeIf { settings.isRouteEnabled(it.route.id) && it.frontend.instances.any { host -> host != origin } }
        ?.optionsFor(tab, origin, serving != null)
}

private fun ServingFrontend.optionsFor(tab: BrowserTab, origin: String, onFrontend: Boolean): InstanceAlternatives {
    val instances = frontend.instances.distinct()
    return InstanceAlternatives(
        routeId = route.id,
        routeName = route.name,
        frontendId = frontend.id,
        frontendName = frontend.name,
        instances = instances,
        currentIndex = instances.indexOf(origin),
        page = InstancePage(tab.id, tab.url, tab.inspectionAddress, onFrontend),
    )
}

private fun sourceFrontend(tab: BrowserTab, manifest: Manifest, settings: AppSettings): ServingFrontend? {
    val decision = UrlRouter(manifest).resolve(tab.inspectionAddress, settings.routingContext())
    if (decision !is RoutingResult.Redirect) return null
    val route = manifest.routes.first { it.id == decision.routeId }
    return ServingFrontend(route, route.frontends.first { it.id == decision.frontendId })
}

/** Switch the origin of a live frontend page without re-running a lossy template on its source. */
internal fun InstanceAlternatives.destination(
    selected: String?,
    manifest: Manifest,
    settings: AppSettings,
): RedirectNotice? {
    val choices = instances.filterIndexed { index, _ -> index != currentIndex }
    val instance = if (selected == null) choices.randomOrNull() else selected.takeIf { it in choices }
    val snapshot = page
    if (instance == null || snapshot == null) return null
    val destination =
        if (snapshot.onFrontend) {
            replaceInstance(snapshot.url, instance)
        } else {
            val context = settings.routingContext().copy(instanceOverrides = mapOf("$routeId/$frontendId" to instance))
            val decision = UrlRouter(manifest).resolve(snapshot.original, context)
            (decision as? RoutingResult.Redirect)?.takeIf { it.instance == instance }?.redirectedUrl
        }
    return destination?.let {
        RedirectNotice(snapshot.original, it, routeName, frontendName, routeId, frontendId, instance)
    }
}

private fun replaceInstance(url: String, instance: String): String? {
    val address = UrlParser.parse(url) ?: return null
    val query = address.rawQuery?.let { "?$it" }.orEmpty()
    val fragment = address.rawFragment?.let { "#$it" }.orEmpty()
    return instance + address.rawPath + query + fragment
}
