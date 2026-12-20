package dev.libredirect.mobile.core.routing

import dev.libredirect.mobile.core.manifest.Frontend
import dev.libredirect.mobile.core.manifest.Route
import dev.libredirect.mobile.core.manifest.Strategy

/** Live catalogs can list an empty frontend first. Only move past it for an automatic choice. */
fun Route.resolveFrontend(
    selectedFrontends: Map<String, String>,
    instanceSelections: Map<String, InstanceSelection>,
): Frontend {
    val selected = selectedFrontends[id]
    val explicit = frontends.find { it.id == selected }
    val first = frontends.first()
    val mode = instanceSelections["$id/${first.id}"]
    val automatic = mode == null || mode is InstanceSelection.Automatic || mode is InstanceSelection.Fastest
    return when {
        explicit != null -> explicit
        !automatic || !Strategy.requiresInstances(first.strategy) -> first
        else -> frontends.firstOrNull { it.instances.isNotEmpty() } ?: first
    }
}
