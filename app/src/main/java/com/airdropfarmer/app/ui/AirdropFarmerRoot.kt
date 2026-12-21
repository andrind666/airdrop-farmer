package com.airdropfarmer.app.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.airdropfarmer.app.ui.navigation.AppRoute
import com.airdropfarmer.app.ui.screens.AIProviderSettingsScreen
import com.airdropfarmer.app.ui.screens.AnalysisDetailScreen
import com.airdropfarmer.app.ui.screens.AnalystDashboardScreen
import com.airdropfarmer.app.ui.screens.DashboardScreen
import com.airdropfarmer.app.ui.screens.HunterScreen
import com.airdropfarmer.app.ui.screens.MoreScreen
import com.airdropfarmer.app.ui.screens.ProjectComparisonScreen
import com.airdropfarmer.app.ui.screens.ScannerScreen
import com.airdropfarmer.app.ui.screens.SourceManagementScreen
import com.airdropfarmer.app.ui.screens.TasksScreen
import com.airdropfarmer.app.ui.screens.TrackerScreen
import com.airdropfarmer.app.ui.theme.AirdropFarmerTheme
import com.airdropfarmer.app.ui.theme.SignalEmerald
import com.airdropfarmer.app.ui.viewmodel.AnalystViewModel
import com.airdropfarmer.app.ui.viewmodel.DashboardViewModel
import com.airdropfarmer.app.ui.viewmodel.HunterViewModel
import com.airdropfarmer.app.ui.viewmodel.ScannerViewModel
import com.airdropfarmer.app.ui.viewmodel.SettingsViewModel
import com.airdropfarmer.app.ui.viewmodel.TasksViewModel
import com.airdropfarmer.app.ui.viewmodel.TrackerViewModel

private data class NavDestinationItem(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    NavDestinationItem(AppRoute.Dashboard, "Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    NavDestinationItem(AppRoute.Hunter, "Hunter", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_hunter"),
    NavDestinationItem(AppRoute.Tasks, "Tasks", Icons.Filled.TaskAlt, Icons.Outlined.TaskAlt, "nav_tasks"),
    NavDestinationItem(AppRoute.Tracker, "Tracker", Icons.AutoMirrored.Filled.ShowChart, Icons.AutoMirrored.Outlined.ShowChart, "nav_tracker"),
    NavDestinationItem(AppRoute.More, "More", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_more")
)

@Composable
fun AirdropFarmerRoot() {
    val settingsViewModel: SettingsViewModel = hiltViewModel()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    AirdropFarmerTheme(darkTheme = settingsState.settings.darkThemeEnabled) {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination

        fun navigateTopLevel(route: AppRoute) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp
                        ) {
                            topLevelDestinations.forEach { dest ->
                                val selected = currentDestination?.hasRoute(dest.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = SignalEmerald,
                                        selectedTextColor = SignalEmerald,
                                        indicatorColor = SignalEmerald.copy(alpha = 0.16f)
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            topLevelDestinations.forEach { dest ->
                                val selected = currentDestination?.hasRoute(dest.route::class) == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = AppRoute.Dashboard,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable<AppRoute.Dashboard> {
                            val vm: DashboardViewModel = hiltViewModel()
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            DashboardScreen(
                                state = state,
                                onRefreshPrices = vm::refreshReferencePrices,
                                onQuickCheckIn = vm::completeQuickCheckIn,
                                onNavigateHunter = { navigateTopLevel(AppRoute.Hunter) },
                                onNavigateTasks = { navigateTopLevel(AppRoute.Tasks) },
                                onNavigateTracker = { navigateTopLevel(AppRoute.Tracker) },
                                onNavigateScanner = { navController.navigate(AppRoute.Scanner) },
                                onNavigateAnalyst = { navController.navigate(AppRoute.Analyst) }
                            )
                        }
                        composable<AppRoute.Hunter> {
                            val vm: HunterViewModel = hiltViewModel()
                            val analystVm: AnalystViewModel = hiltViewModel()
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            HunterScreen(
                                state = state,
                                onQueryChange = vm::setQuery,
                                onToggleBlockchain = vm::toggleBlockchain,
                                onToggleRisk = vm::toggleRisk,
                                onToggleFollowedOnly = vm::toggleFollowedOnly,
                                onClearFilters = vm::clearFilters,
                                onSaveProject = vm::saveProject,
                                onUpdateProject = vm::updateProject,
                                onDeleteProject = vm::deleteProject,
                                onToggleFollowed = vm::toggleFollowed,
                                onToggleActive = vm::toggleActiveFarming,
                                onOpenScanner = { navController.navigate(AppRoute.Scanner) },
                                onAnalyzeProject = { projectId ->
                                    analystVm.analyzeProject(projectId) { analysisId ->
                                        navController.navigate(AppRoute.AnalysisDetail(analysisId))
                                    }
                                }
                            )
                        }
                        composable<AppRoute.Tasks> {
                            val vm: TasksViewModel = hiltViewModel()
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            TasksScreen(
                                state = state,
                                onSelectMethod = vm::setMethodFilter,
                                onToggleShowCompleted = vm::toggleShowCompleted,
                                onSaveTask = vm::saveTask,
                                onToggleTaskCompleted = vm::toggleTaskCompleted,
                                onCycleTaskStatus = vm::cycleTaskStatus,
                                onDeleteTask = vm::deleteTask,
                                onSaveSchedule = vm::saveSchedule,
                                onToggleScheduleEnabled = vm::toggleScheduleEnabled,
                                onCompleteCheckIn = vm::completeCheckIn,
                                onDeleteSchedule = vm::deleteSchedule
                            )
                        }
                        composable<AppRoute.Tracker> {
                            val vm: TrackerViewModel = hiltViewModel()
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            TrackerScreen(
                                state = state,
                                onSaveReward = vm::saveReward,
                                onDeleteReward = vm::deleteReward,
                                onSaveExpense = vm::saveExpense,
                                onDeleteExpense = vm::deleteExpense
                            )
                        }
                        composable<AppRoute.More> {
                            MoreScreen(
                                state = settingsState,
                                onSetDarkTheme = settingsViewModel::setDarkTheme,
                                onSetNotifications = settingsViewModel::setNotificationsEnabled,
                                onSetDeadlineAlerts = settingsViewModel::setDeadlineAlertsEnabled,
                                onSetCurrency = settingsViewModel::setCurrency,
                                onSaveWallet = settingsViewModel::saveWallet,
                                onDeleteWallet = settingsViewModel::deleteWallet,
                                onExportJson = settingsViewModel::exportData,
                                onReloadStarterData = settingsViewModel::reloadStarterData,
                                onClearAllData = settingsViewModel::clearAllData,
                                onConsumeMessage = settingsViewModel::consumeMessage
                            )
                        }
                        composable<AppRoute.Scanner> {
                            val vm: ScannerViewModel = hiltViewModel()
                            val analystVm: AnalystViewModel = hiltViewModel()
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            ScannerScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onOpenSources = { navController.navigate(AppRoute.SourceManager) },
                                onStartScanner = vm::startScanner,
                                onStopScanner = vm::stopScanner,
                                onScanNow = vm::scanNow,
                                onTogglePlatformFilter = vm::togglePlatformFilter,
                                onToggleTypeFilter = vm::toggleCampaignTypeFilter,
                                onAddToFarming = vm::addToFarming,
                                onDeleteDiscovery = vm::deleteDiscovery,
                                onAnalyzeDiscovery = { discoveryId ->
                                    analystVm.analyzeDiscovery(discoveryId) { analysisId ->
                                        navController.navigate(AppRoute.AnalysisDetail(analysisId))
                                    }
                                },
                                onConsumeBanner = vm::consumeBanner
                            )
                        }
                        composable<AppRoute.SourceManager> {
                            val vm: ScannerViewModel = hiltViewModel()
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            SourceManagementScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onSaveSource = vm::saveSource,
                                onScanSingleSource = vm::scanSingleSource,
                                onSaveKeywords = vm::saveKeywords,
                                onResetKeywords = vm::resetKeywords,
                                onSaveInterval = vm::saveInterval,
                                onConsumeBanner = vm::consumeBanner
                            )
                        }
                        composable<AppRoute.Analyst> {
                            val vm: AnalystViewModel = hiltViewModel()
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            AnalystDashboardScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onOpenDetail = { id -> navController.navigate(AppRoute.AnalysisDetail(id)) },
                                onOpenComparison = { navController.navigate(AppRoute.ProjectComparison) },
                                onOpenProviderSettings = { navController.navigate(AppRoute.AIProviderSettings) },
                                onAnalyzeProject = { projectId ->
                                    vm.analyzeProject(projectId) { analysisId ->
                                        navController.navigate(AppRoute.AnalysisDetail(analysisId))
                                    }
                                },
                                onAnalyzePendingDiscoveries = vm::analyzePendingDiscoveries,
                                onToggleCompare = vm::toggleComparisonSelection,
                                onRiskFilterChange = vm::setRiskFilter,
                                onDeleteAnalysis = vm::deleteAnalysis,
                                onConsumeBanner = vm::consumeBanner
                            )
                        }
                        composable<AppRoute.AnalysisDetail> { backStackEntry ->
                            val route = backStackEntry.toRoute<AppRoute.AnalysisDetail>()
                            val vm: AnalystViewModel = hiltViewModel()
                            val detail by vm.observeDetail(route.analysisId).collectAsStateWithLifecycle()
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            AnalysisDetailScreen(
                                detail = detail,
                                isRefreshing = state.isAnalyzing,
                                onBack = { navController.popBackStack() },
                                onRefresh = { existing ->
                                    vm.refreshAnalysis(existing) { newId ->
                                        navController.navigate(AppRoute.AnalysisDetail(newId)) {
                                            popUpTo(route) { inclusive = true }
                                        }
                                    }
                                },
                                onSelectHistoryEntry = { historyId ->
                                    if (historyId != route.analysisId) {
                                        navController.navigate(AppRoute.AnalysisDetail(historyId)) {
                                            popUpTo(route) { inclusive = true }
                                        }
                                    }
                                }
                            )
                        }
                        composable<AppRoute.ProjectComparison> {
                            val vm: AnalystViewModel = hiltViewModel()
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            ProjectComparisonScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onToggleSelection = vm::toggleComparisonSelection,
                                onClearSelection = vm::clearComparisonSelection
                            )
                        }
                        composable<AppRoute.AIProviderSettings> {
                            val vm: AnalystViewModel = hiltViewModel()
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            AIProviderSettingsScreen(
                                state = state,
                                hasKeyFor = vm::hasKeyFor,
                                onBack = { navController.popBackStack() },
                                onSaveProvider = vm::saveProviderConfig,
                                onToggleAutoAnalyze = vm::setAutoAnalyzeNewDiscoveries,
                                onConsumeBanner = vm::consumeBanner
                            )
                        }
                    }
                }
            }
        }
    }
}
