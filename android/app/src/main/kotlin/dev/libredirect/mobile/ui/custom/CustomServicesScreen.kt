@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package dev.libredirect.mobile.ui.custom

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.libredirect.mobile.R
import dev.libredirect.mobile.core.manifest.Frontend
import dev.libredirect.mobile.core.manifest.Manifest
import dev.libredirect.mobile.core.manifest.ManifestValidator
import dev.libredirect.mobile.core.manifest.Route
import dev.libredirect.mobile.core.manifest.Strategy
import dev.libredirect.mobile.core.routing.RoutingContext
import dev.libredirect.mobile.core.routing.RoutingResult
import dev.libredirect.mobile.core.routing.UrlRouter
import dev.libredirect.mobile.core.url.UrlValidation
import dev.libredirect.mobile.ui.components.FormPanel
import dev.libredirect.mobile.ui.components.PageBar
import dev.libredirect.mobile.ui.components.Panel
import dev.libredirect.mobile.ui.components.PanelDivider
import dev.libredirect.mobile.ui.components.PreferenceRow
import dev.libredirect.mobile.ui.components.SectionHeading
import kotlinx.coroutines.launch

private const val MAX_CUSTOM_SLUG_LENGTH = 36

private data class CustomServiceDraft(
    val routeId: String? = null,
    val name: String = "",
    val hosts: String = "",
    val frontendName: String = "",
    val instance: String = "",
    val template: String = "",
)

/** Field-level validation results for a draft; errors render only after a submit attempt. */
private data class DraftValidation(
    val nameError: Boolean,
    val hostsError: Boolean,
    val instanceError: Boolean,
    val templateError: Boolean,
) {
    val isValid: Boolean get() = !nameError && !hostsError && !instanceError && !templateError
}

private fun validateDraft(draft: CustomServiceDraft): DraftValidation {
    val cleanHosts = draft.hosts.split(',', '\n', '\r', ' ', '\t').map(String::trim).filter(String::isNotEmpty)
    val cleanInstance = draft.instance.trim().lowercase()
    val cleanTemplate = draft.template.trim()
    return DraftValidation(
        nameError = draft.name.isBlank(),
        hostsError = cleanHosts.isEmpty(),
        instanceError = !UrlValidation.isValidHttpsOrigin(cleanInstance),
        templateError = cleanTemplate.isNotEmpty() && hasUnsupportedPlaceholders(cleanTemplate),
    )
}

/** Mirrors the manifest validator's template placeholder grammar check. */
private fun hasUnsupportedPlaceholders(template: String): Boolean =
    template
        .replace(Regex("\\{(instance|path|fragment|query:[A-Za-z0-9_]+)\\}"), "")
        .any { it == '{' || it == '}' }

@Composable
fun CustomServicesScreen(
    routes: List<Route>,
    message: String?,
    onBack: () -> Unit,
    onAdd: (Route) -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedDraft by remember { mutableStateOf(CustomServiceDraft()) }
    var formGeneration by remember { mutableStateOf(0) }
    val scrollState = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { PageBar(stringResource(R.string.custom_services_title), onBack) },
        modifier = modifier.fillMaxSize(),
    ) { padding ->
        LazyColumn(
            state = scrollState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                androidx.compose.runtime.key(formGeneration) {
                    CustomServiceForm(selectedDraft, onAdd)
                }
                message?.let { Text(it, modifier = Modifier.padding(horizontal = 16.dp)) }
            }
            if (routes.isNotEmpty()) {
                item { SectionHeading(stringResource(R.string.saved_rules), count = routes.size) }
            }
            items(routes, key = Route::id) { route ->
                val instance = route.frontends.firstOrNull()?.instances?.firstOrNull()
                Panel {
                    PreferenceRow(
                        icon = Icons.AutoMirrored.Filled.AltRoute,
                        title = route.name,
                        subtitle = listOfNotNull(route.hosts.joinToString(", "), instance).joinToString(" → "),
                    ) {
                        IconButton(onClick = { onRemove(route.id) }) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = stringResource(R.string.action_remove),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    PanelDivider()
                    FlowRow(Modifier.padding(horizontal = 12.dp)) {
                        TextButton(onClick = {
                            selectedDraft = route.asDraft(copy = false)
                            formGeneration++
                            scope.launch { scrollState.scrollToItem(0) }
                        }) { Text(stringResource(R.string.custom_rule_edit)) }
                        TextButton(onClick = {
                            selectedDraft = route.asDraft(copy = true)
                            formGeneration++
                            scope.launch { scrollState.scrollToItem(0) }
                        }) { Text(stringResource(R.string.custom_rule_duplicate)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomServiceForm(
    initial: CustomServiceDraft,
    onAdd: (Route) -> Unit,
) {
    var draft by remember { mutableStateOf(initial) }
    var sample by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<String?>(null) }
    var showErrors by remember { mutableStateOf(false) }
    val validation = remember(draft) { validateDraft(draft) }
    val defaultFrontendName = stringResource(R.string.custom_services_default_frontend)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val heading = if (draft.routeId == null) R.string.custom_services_add_header else R.string.custom_rule_edit
        SectionHeading(stringResource(heading))
        Text(
            text = stringResource(R.string.custom_services_instructions),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        CustomServiceFields(
            draft = draft,
            validation = validation,
            showErrors = showErrors,
            onDraftChange = {
                draft = it
                preview = null
            },
        )

        FormPanel(stringResource(R.string.custom_rule_example), Icons.Default.Visibility) {
            OutlinedTextField(
                shape = RoundedCornerShape(14.dp),
                value = sample,
                onValueChange = {
                    sample = it
                    preview = null
                },
                placeholder = { Text("https://example.com/") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            FilledTonalButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = validation.isValid && sample.isNotBlank(),
                onClick = {
                    preview =
                        draft.toRoute(defaultFrontendName)?.let { route ->
                            val manifest =
                                Manifest(
                                    schemaVersion = 1,
                                    revision = 1,
                                    generatedAt = java.time.Instant.now().toString(),
                                    routes = listOf(route),
                                )
                            val errors = ManifestValidator.validate(manifest)
                            if (errors.isNotEmpty()) {
                                errors.joinToString("\n")
                            } else {
                                (
                                    UrlRouter(manifest)
                                        .resolve(sample.trim(), RoutingContext())
                                        as? RoutingResult.Redirect
                                )?.redirectedUrl
                            }
                        }.orEmpty()
                },
            ) { Text(stringResource(R.string.custom_rule_test)) }
            preview?.let { output ->
                Text(output.ifBlank { stringResource(R.string.inspect_no_route) })
            }
        }
        Button(
            onClick = {
                if (validation.isValid) {
                    draft
                        .toRoute(defaultFrontendName = defaultFrontendName)
                        ?.let {
                            onAdd(it)
                            draft = CustomServiceDraft()
                            preview = null
                            showErrors = false
                        }
                } else {
                    showErrors = true
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                stringResource(
                    if (draft.routeId == null) R.string.custom_services_btn_add else R.string.host_link_save,
                ),
            )
        }
    }
}

/**
 * Every field carries a permanent format hint in its supporting text, so the
 * form is understandable without prior knowledge; after a submit attempt an
 * error replaces the hint on the offending fields.
 */
@Composable
private fun CustomServiceFields(
    draft: CustomServiceDraft,
    validation: DraftValidation,
    showErrors: Boolean,
    onDraftChange: (CustomServiceDraft) -> Unit,
) {
    FormPanel(stringResource(R.string.custom_services_section_links), Icons.Default.Link) {
        Field(
            value = draft.name,
            onValueChange = { onDraftChange(draft.copy(name = it)) },
            labelRes = R.string.custom_services_field_name,
            hintRes = R.string.custom_services_hint_name,
            errorRes = R.string.custom_services_error_name,
            isError = showErrors && validation.nameError,
        )
        Field(
            value = draft.hosts,
            onValueChange = { onDraftChange(draft.copy(hosts = it)) },
            labelRes = R.string.custom_services_field_hosts,
            hintRes = R.string.custom_services_hint_hosts,
            errorRes = R.string.custom_services_error_hosts,
            isError = showErrors && validation.hostsError,
            minLines = 2,
        )
    }

    FormPanel(stringResource(R.string.custom_services_section_destination), Icons.AutoMirrored.Filled.AltRoute) {
        Field(
            value = draft.frontendName,
            onValueChange = { onDraftChange(draft.copy(frontendName = it)) },
            labelRes = R.string.custom_services_field_frontend,
            hintRes = R.string.custom_services_hint_frontend,
            errorRes = null,
            isError = false,
        )
        Field(
            value = draft.instance,
            onValueChange = { onDraftChange(draft.copy(instance = it)) },
            labelRes = R.string.custom_services_field_instance,
            hintRes = R.string.custom_services_hint_instance,
            errorRes = R.string.custom_services_error_instance,
            isError = showErrors && validation.instanceError,
        )
    }

    FormPanel(stringResource(R.string.custom_services_section_template), Icons.Default.Code) {
        Field(
            value = draft.template,
            onValueChange = { onDraftChange(draft.copy(template = it)) },
            labelRes = R.string.custom_services_field_template,
            hintRes = R.string.custom_services_hint_template,
            errorRes = R.string.custom_services_error_template,
            isError = showErrors && validation.templateError,
        )
    }
}

@Composable
private fun Field(
    value: String,
    onValueChange: (String) -> Unit,
    labelRes: Int,
    hintRes: Int,
    errorRes: Int?,
    isError: Boolean,
    minLines: Int = 1,
) {
    OutlinedTextField(
        shape = RoundedCornerShape(14.dp),
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(labelRes)) },
        supportingText = {
            val textRes = if (isError && errorRes != null) errorRes else hintRes
            Text(
                text = stringResource(textRes),
                color =
                    if (isError && errorRes != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
        },
        isError = isError,
        singleLine = minLines == 1,
        minLines = minLines,
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun CustomServiceDraft.toRoute(defaultFrontendName: String): Route? {
    val cleanName = name.trim()
    val cleanHosts = hosts.split(',', '\n', '\r', ' ', '\t').map(String::trim).filter(String::isNotEmpty)
    val cleanInstance = instance.trim().lowercase()
    if (cleanName.isEmpty() || cleanHosts.isEmpty() || !UrlValidation.isValidHttpsOrigin(cleanInstance)) {
        return null
    }
    val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
    val strategy = template.trim().takeIf(String::isNotEmpty)?.let(Strategy::Template) ?: Strategy.ReplaceOrigin
    return Route(
        id = routeId ?: "custom-${slug.take(MAX_CUSTOM_SLUG_LENGTH)}-${System.currentTimeMillis()}",
        name = cleanName,
        hosts = cleanHosts.distinct().map(String::lowercase),
        frontends =
            listOf(
                Frontend(
                    id = "custom-frontend",
                    name = frontendName.trim().ifEmpty { defaultFrontendName },
                    strategy = strategy,
                    instances = listOf(cleanInstance),
                ),
            ),
    )
}

private fun Route.asDraft(copy: Boolean): CustomServiceDraft {
    val frontend = frontends.firstOrNull()
    return CustomServiceDraft(
        routeId = id.takeUnless { copy },
        name = name,
        hosts = if (copy) "" else hosts.joinToString(", "),
        frontendName = frontend?.name.orEmpty(),
        instance = frontend?.instances?.firstOrNull().orEmpty(),
        template = (frontend?.strategy as? Strategy.Template)?.output.orEmpty(),
    )
}
