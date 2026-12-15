@file:OptIn(ExperimentalMaterial3Api::class)

package dev.libredirect.mobile.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import dev.libredirect.mobile.R
import dev.libredirect.mobile.settings.RouteLinkPolicy
import dev.libredirect.mobile.ui.browser.BrowserDestinations
import dev.libredirect.mobile.ui.browser.BrowserPickerScreen
import dev.libredirect.mobile.ui.browser.BrowserStartPage
import dev.libredirect.mobile.ui.browser.BrowserViewModel
import dev.libredirect.mobile.ui.browser.InAppBrowserScreen
import dev.libredirect.mobile.ui.browser.StartPageActions
import dev.libredirect.mobile.ui.custom.CustomServicesScreen
import dev.libredirect.mobile.ui.exceptions.ExceptionsScreen
import dev.libredirect.mobile.ui.home.HomeActions
import dev.libredirect.mobile.ui.home.HomeScreen
import dev.libredirect.mobile.ui.home.LinkInspectionScreen
import dev.libredirect.mobile.ui.home.RoutingSetupScreen
import dev.libredirect.mobile.ui.service.ServiceDetailScreen
import dev.libredirect.mobile.ui.services.ServicesScreen
import dev.libredirect.mobile.ui.settings.BrowserLayoutScreen
import dev.libredirect.mobile.ui.settings.DiagnosticsScreen
import dev.libredirect.mobile.ui.settings.SettingsActions
import dev.libredirect.mobile.ui.settings.SettingsScreen

internal const val ROUTE_INSPECT_LINK = "inspect-link"
private const val ROUTE_SETUP = "routing-setup"
private const val ROUTE_HOME = "home"
private const val ROUTE_BROWSER = "browser"

/** Public so launcher shortcuts (MainActivity) can request this tab. */
const val ROUTE_SERVICES = "services"

private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_BROWSERS = "browsers"
private const val ROUTE_EXCEPTIONS = "exceptions"
private const val ROUTE_SERVICE = "service/{routeId}"
private const val ROUTE_CUSTOM_SERVICES = "custom-services"
private const val ROUTE_DIAGNOSTICS = "diagnostics"

private const val ROUTE_LAYOUT = "browser-layout"

private data class NavItem(
    val route: String,
    @field:StringRes val labelRes: Int,
    val icon: ImageVector,
)

private val NAV_ITEMS =
    listOf(
        NavItem(ROUTE_HOME, R.string.nav_home, Icons.Default.Home),
        NavItem(ROUTE_BROWSER, R.string.nav_browser, Icons.Default.Public),
        NavItem(ROUTE_SERVICES, R.string.nav_services, Icons.Default.Tune),
        NavItem(ROUTE_SETTINGS, R.string.nav_settings, Icons.Default.Settings),
    )

// Debug-only fallback for migration checks. Keep a single browser entry and WebView pool.
@Composable
private fun ClassicNavigation(navController: NavHostController) {
    val entry by navController.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    if (NAV_ITEMS.none { it.route == current }) return
    NavigationBar {
        NAV_ITEMS.forEach { item ->
            NavigationBarItem(
                selected = current == item.route,
                onClick = {
                    if (current != item.route) {
                        navController.navigate(item.route) {
                            popUpTo(ROUTE_BROWSER) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                },
                icon = { Icon(item.icon, contentDescription = null) },
                label = { Text(stringResource(item.labelRes)) },
            )
        }
    }
}

@Composable
fun AppNavHost(
    browserViewModel: BrowserViewModel = viewModel(),
    mainViewModel: MainViewModel = viewModel(),
    navController: NavHostController = rememberNavController(),
) {
    val state by mainViewModel.uiState.collectAsState()
    val context = LocalContext.current
    val classic by browserViewModel.classicNavigation.collectAsState(initial = false)
    val currentState by rememberUpdatedState(state)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(browserViewModel, navController) {
        browserViewModel.browserFocusRequested.collect { requested ->
            if (requested) {
                if (navController.currentDestination?.route != ROUTE_BROWSER) {
                    navController.popBackStack(ROUTE_BROWSER, inclusive = false)
                }
                browserViewModel.consumeBrowserFocusRequest()
            }
        }
    }

    LaunchedEffect(browserViewModel, navController) {
        browserViewModel.openRouting.collect { requested ->
            if (requested) {
                navController.navigate(ROUTE_HOME) { launchSingleTop = true }
                browserViewModel.consumeRoutingStart()
            }
        }
    }

    LaunchedEffect(state.errorMessage) {
        val message = state.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        mainViewModel.errorShown()
    }

    LaunchedEffect(Unit) {
        mainViewModel.shortcutRoute.collect { route ->
            if (route != null) {
                navController.navigate(route) {
                    popUpTo(ROUTE_BROWSER) { inclusive = false }
                    launchSingleTop = true
                }
                mainViewModel.consumeShortcutRoute()
            }
        }
    }

    val browserDestinations =
        remember(navController, mainViewModel) {
            BrowserDestinations(
                onServices = { navController.navigate(ROUTE_SERVICES) },
                onService = { navController.navigate("service/${android.net.Uri.encode(it)}") },
                onSettings = { navController.navigate(ROUTE_SETTINGS) },
                onRouting = { navController.navigate(ROUTE_HOME) },
                onInspect = mainViewModel::inspectLinks,
                inspect = mainViewModel::inspectLink,
                onCustomize = { navController.navigate(ROUTE_LAYOUT) },
            )
        }

    // The service detail screen is shared by the narrow-screen route and the
    // two-pane Services layout (5.5).
    val serviceDetail: @Composable (String) -> Unit = { routeId ->
        val service = currentState.services.find { it.routeId == routeId }
        if (service != null) {
            ServiceDetailScreen(
                service = service,
                onBack = navController::popBackStack,
                onFrontendSelected = { frontendId ->
                    mainViewModel.setSelectedFrontend(service.routeId, frontendId)
                },
                onInstanceSelectionChange = { frontendId, selection ->
                    mainViewModel.setInstanceSelection(service.routeId, frontendId, selection)
                },
                redirectCount = currentState.redirectStats[service.routeId] ?: 0,
                onPinShortcut = { mainViewModel.pinServiceShortcut(service.routeId) },
                routeMode = service.routeMode,
                linkPolicy =
                    currentState.linkPolicies.routes[routeId]
                        ?: RouteLinkPolicy(fallback = currentState.linkPolicies.defaultFallback),
                onTargetChange = { target ->
                    mainViewModel.updateServiceLinkPolicy(routeId) { it.copy(targetPackage = target) }
                },
                onFallbackChange = { fallback ->
                    mainViewModel.updateServiceLinkPolicy(routeId) { it.copy(fallback = fallback) }
                },
                onRouteModeChange = { mode -> mainViewModel.setRouteMode(service.routeId, mode) },
                instanceHealth = currentState.instanceHealth,
                isMeasuringHealth = currentState.isMeasuringHealth,
                onMeasureHealth = { mainViewModel.measureInstancesFor(service.selectedFrontendId) },
            )
        } else {
            ServiceUnavailableScreen(onBack = navController::popBackStack)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = { if (classic) ClassicNavigation(navController) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(bottom = padding.calculateBottomPadding()),
        ) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_BROWSER,
            ) {
                composable(ROUTE_HOME) {
                    HomeScreen(
                        onBack = navController::popBackStack,
                        state = currentState,
                        actions =
                            HomeActions(
                                onRoutingEnabledChange = mainViewModel::setRoutingEnabled,
                                onBrowserClick = { navController.navigate(ROUTE_BROWSERS) },
                                onServiceClick = { routeId -> navController.navigate("service/$routeId") },
                                onServiceEnabledChange = mainViewModel::setRouteEnabled,
                                onExceptionsClick = { navController.navigate(ROUTE_EXCEPTIONS) },
                                onRefreshClick = mainViewModel::refreshManifest,
                                onCustomServicesClick = { navController.navigate(ROUTE_CUSTOM_SERVICES) },
                                onOpenInAppBrowser = { url ->
                                    if (url != null) {
                                        browserViewModel.openExternalLinkInNewTab(url)
                                    } else {
                                        browserViewModel.openNewTab()
                                    }
                                },
                                onNavigateToServices = browserDestinations.onServices,
                                onNavigateToSettings = browserDestinations.onSettings,
                                onCheckClipboard = mainViewModel::checkClipboardForLinkOffer,
                                onDismissClipboardOffer = mainViewModel::dismissClipboardOffer,
                                onPauseRouting = mainViewModel::pauseRouting,
                                onResumeRouting = mainViewModel::resumeRouting,
                                onResetPrivacyStats = mainViewModel::resetPrivacyStats,
                                onInspectLinks = mainViewModel::inspectLinks,
                                onOpenSetup = { navController.navigate(ROUTE_SETUP) },
                            ),
                    )
                }

                composable(ROUTE_SETUP) {
                    RoutingSetupScreen(
                        browserLabel = currentState.selectedBrowserLabel,
                        onBrowserClick = { navController.navigate(ROUTE_BROWSERS) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(ROUTE_INSPECT_LINK) {
                    val input by mainViewModel.inspectionText.collectAsState()
                    LinkInspectionScreen(
                        initialText = input,
                        inspect = mainViewModel::inspectLink,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(ROUTE_BROWSER) {
                    val browser by browserViewModel.uiState.collectAsState()
                    if (browser.ready) {
                        InAppBrowserScreen(
                            viewModel = browserViewModel,
                            destinations = browserDestinations,
                            startPage = {
                                BrowserStartPage(
                                    state = browser,
                                    main = currentState,
                                    options = browser.layout,
                                    actions =
                                        StartPageActions(
                                            onOpen = browserViewModel::navigateActiveTab,
                                            onSelectTab = browserViewModel::selectTab,
                                            onNewPrivateTab = browserViewModel::openIncognitoTab,
                                            onShowTabs = { browserViewModel.setTabsSheetVisible(true) },
                                            onRouting = browserDestinations.onRouting,
                                            onCustomize = browserDestinations.onCustomize,
                                            onPinsChange = { pins ->
                                                browserViewModel.changeLayout { it.copy(pinned = pins) }
                                            },
                                        ),
                                )
                            },
                        )
                    }
                }

                composable(ROUTE_LAYOUT) {
                    val browser by browserViewModel.uiState.collectAsState()
                    BrowserLayoutScreen(
                        layout = browser.layout,
                        change = browserViewModel::changeLayout,
                        onBack = navController::popBackStack,
                    )
                }

                composable(ROUTE_SERVICES) {
                    ServicesScreen(
                        onBack = navController::popBackStack,
                        state = currentState,
                        onServiceClick = { routeId -> navController.navigate("service/$routeId") },
                        onServiceEnabledChange = mainViewModel::setRouteEnabled,
                        detailPane = serviceDetail,
                    )
                }

                composable(ROUTE_SETTINGS) {
                    SettingsScreen(
                        onBack = navController::popBackStack,
                        onLayout = browserDestinations.onCustomize,
                        state = currentState,
                        actions =
                            SettingsActions(
                                onOpenSetup = { navController.navigate(ROUTE_SETUP) },
                                onBrowserClick = { navController.navigate(ROUTE_BROWSERS) },
                                onExceptionsClick = { navController.navigate(ROUTE_EXCEPTIONS) },
                                onCustomServicesClick = { navController.navigate(ROUTE_CUSTOM_SERVICES) },
                                onRefreshManifest = mainViewModel::refreshManifest,
                                onSearchEngineSelect = { engine -> mainViewModel.setSearchEngine(engine.id) },
                                onSaveCustomSearchEngine = { name, template ->
                                    mainViewModel.setCustomSearchEngine(name, template)
                                },
                                onCheckForUpdates = mainViewModel::checkForUpdates,
                                onClipboardOfferChange = mainViewModel::setClipboardOfferEnabled,
                                onAutoInstanceRefreshChange = mainViewModel::setAutoInstanceRefreshEnabled,
                                onAppLockChange = mainViewModel::setAppLockEnabled,
                                onUnwrapWrappersChange = mainViewModel::setUnwrapWrappersEnabled,
                                onShortLinkResolveChange = mainViewModel::setShortLinkResolveEnabled,
                                onQueryParamStripChange = mainViewModel::setQueryParamStripEnabled,
                                onCustomTrackingParamsChange = { params ->
                                    mainViewModel.setCustomTrackingParams(params)
                                },
                                onContentBlockerChange = mainViewModel::setContentBlockerEnabled,
                                onUpdateBlocklist = mainViewModel::updateBlocklistNow,
                                onAutoFailoverChange = mainViewModel::setAutoFailoverEnabled,
                                onBackgroundLatencyChange = mainViewModel::setBackgroundLatencyMeasureEnabled,
                                onMeasureAllServices = mainViewModel::measureAllServicesNow,
                                onClearLatencyMeasurements = mainViewModel::clearLatencyMeasurements,
                                onBackgroundAudioChange = mainViewModel::setBackgroundAudioEnabled,
                                onAskBeforeDownloadChange = mainViewModel::setAskBeforeDownload,
                                onDownloadWifiOnlyChange = mainViewModel::setDownloadWifiOnly,
                                onClearIncognitoDownloadsChange = mainViewModel::setClearIncognitoDownloads,
                                onCloseIncognitoChange = mainViewModel::setCloseIncognitoOnExit,
                                onRoutingPreset = mainViewModel::applyRoutingPreset,
                                onHostLinkPolicyChange = mainViewModel::updateHostLinkPolicy,
                                onHistoryLimitChange = mainViewModel::setHistoryLimit,
                                onAutoCloseTabsChange = mainViewModel::setAutoCloseTabs,
                                onAutoHideToolbarChange = mainViewModel::setAutoHideToolbar,
                                onExportSettings = mainViewModel::exportSettingsTo,
                                onImportSettings = mainViewModel::importSettingsFrom,
                                onApplyImport = mainViewModel::applyPendingImport,
                                onDismissImport = mainViewModel::dismissPendingImport,
                                onOpenRelease = { url -> context.openReleaseUrl(url) },
                                onOpenDiagnostics = { navController.navigate(ROUTE_DIAGNOSTICS) },
                            ),
                    )
                }

                composable(ROUTE_DIAGNOSTICS) {
                    DiagnosticsScreen(
                        diagnosticsText = mainViewModel.diagnosticsText(),
                        onBack = navController::popBackStack,
                    )
                }

                composable(ROUTE_BROWSERS) {
                    BrowserPickerScreen(
                        browsers = mainViewModel.installedBrowsers(),
                        selectedPackageName = currentState.selectedBrowserPackage,
                        onBack = navController::popBackStack,
                        onBrowserSelected = { packageName ->
                            mainViewModel.setSelectedBrowser(packageName)
                            navController.popBackStack()
                        },
                    )
                }

                composable(ROUTE_EXCEPTIONS) {
                    ExceptionsScreen(
                        exceptions = currentState.exceptions,
                        onBack = navController::popBackStack,
                        onExceptionsChange = mainViewModel::setExceptions,
                    )
                }

                composable(ROUTE_CUSTOM_SERVICES) {
                    CustomServicesScreen(
                        routes = currentState.customRoutes,
                        message = currentState.customServiceMessage,
                        onBack = navController::popBackStack,
                        onAdd = mainViewModel::addCustomRoute,
                        onRemove = mainViewModel::removeCustomRoute,
                    )
                }

                composable(ROUTE_SERVICE) { backStackEntry ->
                    val routeId = backStackEntry.arguments?.getString("routeId")
                    val service = currentState.services.find { it.routeId == routeId }
                    if (service != null) {
                        LaunchedEffect(service.routeId) { mainViewModel.loadInstanceHealth() }
                        serviceDetail(service.routeId)
                    } else {
                        // The route vanished from the manifest (e.g. after a
                        // data refresh); show a navigable fallback instead of
                        // a blank screen.
                        ServiceUnavailableScreen(onBack = navController::popBackStack)
                    }
                }
            }
        }
    }
}

/** Opens a release page in the system browser (5.4). */
private fun android.content.Context.openReleaseUrl(url: String) {
    try {
        startActivity(
            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (_: Exception) {
    }
}

@Composable
private fun ServiceUnavailableScreen(onBack: () -> Unit) {
    Scaffold(
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
        modifier = Modifier.fillMaxSize(),
    ) { padding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.service_detail_unavailable),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun BrowserBackButton(onBack: () -> Unit) {
    IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
    }
}
