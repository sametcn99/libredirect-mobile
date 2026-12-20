package dev.libredirect.linkgen

import dev.libredirect.mobile.core.manifest.Manifest
import dev.libredirect.mobile.core.manifest.ManifestJson
import dev.libredirect.mobile.core.manifest.ManifestValidator
import dev.libredirect.mobile.core.manifest.Strategy
import dev.libredirect.mobile.core.routing.RouteMatcher
import dev.libredirect.mobile.core.url.ShortLinkPolicy
import kotlinx.serialization.json.JsonPrimitive
import java.io.File
import java.net.URI

internal data class Service(val id: String, val title: String, val hosts: List<String>)

// A pattern can cover unrelated sites or arbitrary user subdomains. Only propose concrete,
// reviewed addresses, and let the bundled router decide whether they still belong to the service.
private val patternHosts =
    mapOf(
        "reddit" to listOf("redd.it"),
        "tumblr" to listOf("www.tumblr.com"),
        "imgur" to listOf("imgur.com", "m.imgur.com", "imgur.io", "m.imgur.io"),
        "pinterest" to listOf("pinterest.com", "www.pinterest.com"),
        "bandcamp" to listOf("bandcamp.com", "www.bandcamp.com"),
        "medium" to listOf("medium.com", "www.medium.com"),
        "quora" to listOf("quora.com", "www.quora.com"),
        "stack-overflow" to
            listOf(
                "stackoverflow.com", "www.stackoverflow.com", "stackexchange.com", "askubuntu.com",
                "mathoverflow.net", "serverfault.com", "stackapps.com", "superuser.com",
            ),
        "wikipedia" to listOf("en.wikipedia.org", "en.m.wikipedia.org", "tr.wikipedia.org", "tr.m.wikipedia.org"),
        "translate" to listOf("translate.google.com"),
        "maps" to listOf("maps.google.com"),
    )

// Infrastructure, redirect wrappers, placeholder search origin and broad Google entry points.
private val excluded =
    setOf(
        "platform.x.com", "platform.twitter.com", "raw.githubusercontent.com", "libredirect.github.io",
        "google.com", "www.google.com", "l.instagram.com", "l.facebook.com", "lm.facebook.com",
    )
private val assetDomains = setOf("ytimg.com", "twimg.com", "pinimg.com", "bcbits.com")
private val assetLabels = setOf("api", "img", "images", "media", "assets", "static", "cdn", "video", "preview")

private fun isPageHost(host: String): Boolean =
    host !in excluded && !ShortLinkPolicy.isAllowed(host) &&
        host.substringBefore('.') !in assetLabels &&
        assetDomains.none { host == it || host.endsWith(".$it") } &&
        host.substringAfterLast('.').any { it in 'a'..'z' }

internal fun services(manifest: Manifest): List<Service> {
    ManifestValidator.requireValid(manifest)
    val matcher = RouteMatcher(manifest)
    val destinations =
        manifest.routes.flatMap { it.frontends }.flatMap { it.instances }.map { URI(it).host }.toSet()
    return manifest.routes.mapNotNull { route ->
        val routable = route.frontends.any { it.strategy != Strategy.Passthrough && it.instances.isNotEmpty() }
        if (!routable) return@mapNotNull null
        val hosts =
            (route.hosts + patternHosts[route.id].orEmpty())
                .filter { isPageHost(it) && it !in destinations && matcher.match(it)?.id == route.id }
                .distinct()
                .sorted()
        if (hosts.isEmpty()) return@mapNotNull null
        Service(route.id, if (route.id == "twitter") "X / Twitter" else route.name, hosts)
    }.sortedBy { it.title.lowercase() }
}

internal fun overlay(services: List<Service>): String =
    buildString {
        appendLine("""<manifest xmlns:android="http://schemas.android.com/apk/res/android">""")
        appendLine("  <application>")
        appendLine("""    <activity android:name=".redirect.RedirectActivity" android:exported="true">""")
        for (service in services) {
            appendLine("""      <intent-filter android:autoVerify="false">""")
            appendLine("""        <action android:name="android.intent.action.VIEW" />""")
            appendLine("""        <category android:name="android.intent.category.DEFAULT" />""")
            appendLine("""        <category android:name="android.intent.category.BROWSABLE" />""")
            appendLine("""        <data android:scheme="http" />""")
            appendLine("""        <data android:scheme="https" />""")
            service.hosts.forEach { appendLine("""        <data android:host="$it" />""") }
            appendLine("      </intent-filter>")
        }
        appendLine("    </activity>")
        appendLine("  </application>")
        appendLine("</manifest>")
    }

private fun literal(value: String): String = JsonPrimitive(value).toString().replace("$", "\\$")

internal fun setup(services: List<Service>): String =
    buildString {
        appendLine("package dev.libredirect.mobile.redirect")
        appendLine("internal val supportedServices = listOf(")
        for (service in services) {
            val hosts = service.hosts.joinToString { literal(it) }
            appendLine("    SupportedService(${literal(service.id)}, ${literal(service.title)}, listOf($hosts)),")
        }
        appendLine(")")
    }

fun main(args: Array<String>) {
    val (catalog, manifest, kotlinDir) = args
    val entries = services(ManifestJson.decode(File(catalog).readText()))
    require(entries.isNotEmpty()) { "No supported web links" }
    File(manifest).apply {
        parentFile.mkdirs()
        writeText(overlay(entries))
    }
    File(kotlinDir, "SupportedServices.kt").apply {
        parentFile.mkdirs()
        writeText(setup(entries))
    }
    println("Generated ${entries.size} web services with ${entries.sumOf { it.hosts.size }} hosts")
}
