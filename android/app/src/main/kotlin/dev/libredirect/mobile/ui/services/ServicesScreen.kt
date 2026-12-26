@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package dev.libredirect.mobile.ui.services

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.libredirect.mobile.R
import dev.libredirect.mobile.ui.MainUiState
import dev.libredirect.mobile.ui.ServiceUiState
import dev.libredirect.mobile.ui.browser.routingAccent
import dev.libredirect.mobile.ui.components.FilterOption
import dev.libredirect.mobile.ui.components.PageBar
import dev.libredirect.mobile.ui.components.Panel
import dev.libredirect.mobile.ui.components.RowArrow
import dev.libredirect.mobile.ui.components.SearchField
import dev.libredirect.mobile.ui.components.ServiceMonogram
import dev.libredirect.mobile.ui.home.NoMatchingServices
import dev.libredirect.mobile.ui.home.ServiceSort
import dev.libredirect.mobile.ui.home.ServiceSorter

// Relative width of the detail pane in the two-pane layout (5.5).
private const val DETAIL_PANE_WEIGHT = 1.5f
private const val TWO_PANE_MIN_WIDTH_DP = 600

private enum class ServiceFilter(
    @field:StringRes val labelRes: Int,
) {
    ALL(R.string.services_filter_all),
    ENABLED(R.string.services_filter_enabled),
    DISABLED(R.string.services_filter_disabled),
}

// Composition root of the services screen; the filter pipeline reads as
// three named matches, and the two-pane split is structural.
@Suppress("CyclomaticComplexMethod")
@Composable
fun ServicesScreen(
    onBack: () -> Unit,
    state: MainUiState,
    onServiceClick: (String) -> Unit,
    onServiceEnabledChange: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detailPane: (@Composable (String) -> Unit)? = null,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(ServiceFilter.ALL) }
    var selectedSort by rememberSaveable { mutableStateOf(ServiceSort.POPULARITY) }
    // 5.6 category filter + 5.5 two-pane selection (tablets/foldables).
    var selectedCategory by rememberSaveable { mutableStateOf(ServiceCategory.ALL) }
    var selectedRouteId by rememberSaveable { mutableStateOf<String?>(null) }

    val sortedServices = ServiceSorter.sort(state.services, selectedSort)
    val filteredServices =
        sortedServices.filter { service ->
            val matchesSearch =
                searchQuery.isBlank() ||
                    service.name.contains(searchQuery, ignoreCase = true) ||
                    service.routeId.contains(searchQuery, ignoreCase = true)
            val matchesFilter =
                when (selectedFilter) {
                    ServiceFilter.ALL -> true
                    ServiceFilter.ENABLED -> service.enabled
                    ServiceFilter.DISABLED -> !service.enabled
                }
            val matchesCategory =
                selectedCategory == ServiceCategory.ALL || ServiceCategory.of(service.routeId) == selectedCategory
            matchesSearch && matchesFilter && matchesCategory
        }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = { PageBar(stringResource(R.string.services_title), onBack) },
        modifier = modifier.fillMaxSize(),
    ) { padding ->
        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
        ) {
            val isTwoPane = maxWidth >= TWO_PANE_MIN_WIDTH_DP.dp && detailPane != null

            fun openService(routeId: String) {
                if (isTwoPane) {
                    selectedRouteId = routeId
                } else {
                    onServiceClick(routeId)
                }
            }

            val listPane: @Composable (Modifier) -> Unit = { listModifier ->
                Column(modifier = listModifier) {
                    SearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        hint = stringResource(R.string.services_search_placeholder),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(ServiceFilter.entries) { filter ->
                            FilterOption(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = stringResource(filter.labelRes),
                            )
                        }
                        // 5.6: category chips.
                        items(ServiceCategory.DISPLAY) { category ->
                            FilterOption(
                                selected = selectedCategory == category,
                                onClick = {
                                    selectedCategory =
                                        if (selectedCategory == category) ServiceCategory.ALL else category
                                },
                                label = stringResource(category.labelRes),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.services_count_fmt, filteredServices.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        val sortLabelRes =
                            if (selectedSort == ServiceSort.NAME_ASC) {
                                R.string.services_sort_name_asc
                            } else {
                                R.string.services_sort_popularity
                            }
                        FilterOption(
                            selected = selectedSort == ServiceSort.NAME_ASC,
                            onClick = {
                                selectedSort =
                                    if (selectedSort == ServiceSort.NAME_ASC) {
                                        ServiceSort.POPULARITY
                                    } else {
                                        ServiceSort.NAME_ASC
                                    }
                            },
                            label = stringResource(sortLabelRes),
                        )
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                    ) {
                        if (filteredServices.isEmpty() && state.services.isNotEmpty()) {
                            item {
                                NoMatchingServices {
                                    searchQuery = ""
                                    selectedCategory = ServiceCategory.ALL
                                    selectedFilter = ServiceFilter.ALL
                                }
                            }
                        }
                        items(filteredServices, key = ServiceUiState::routeId) { service ->
                            ServiceCard(
                                service = service,
                                onClick = { openService(service.routeId) },
                                onEnabledChange = { enabled -> onServiceEnabledChange(service.routeId, enabled) },
                            )
                        }

                        item {
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }

            if (isTwoPane) {
                Row(modifier = Modifier.fillMaxSize()) {
                    listPane(Modifier.weight(1f))
                    VerticalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                    // 5.5: right detail pane on wide screens.
                    Box(modifier = Modifier.weight(DETAIL_PANE_WEIGHT)) {
                        val selected = selectedRouteId ?: filteredServices.firstOrNull()?.routeId
                        if (selected != null) {
                            detailPane!!(selected)
                        } else {
                            Text(
                                text = stringResource(R.string.services_title),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(24.dp),
                            )
                        }
                    }
                }
            } else {
                listPane(Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
fun ServiceCard(
    service: ServiceUiState,
    onClick: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
) {
    val selectedFrontendName =
        service.frontends.find { it.id == service.selectedFrontendId }?.name ?: service.selectedFrontendId
    Panel {
        Row(
            modifier =
                Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ServiceMonogram(service.name)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(service.name, style = MaterialTheme.typography.titleSmall)
                val status = if (service.enabled) R.string.service_status_active else R.string.service_status_disabled
                Text(
                    listOf(selectedFrontendName, stringResource(status)).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color =
                        if (service.enabled) {
                            MaterialTheme.colorScheme.routingAccent
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                )
            }
            Switch(checked = service.enabled, onCheckedChange = onEnabledChange)
            RowArrow()
        }
    }
}
