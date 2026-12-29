package com.example.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.ApiSecurityScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.EvidenceScreen
import com.example.ui.screens.PortalScreen
import com.example.ui.screens.RunMonitorScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TaskQueueScreen
import com.example.ui.viewmodel.WorkspaceUiState
import com.example.ui.viewmodel.WorkspaceViewModel
import kotlinx.coroutines.flow.collectLatest

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_PORTAL = "portal"
const val ROUTE_ACCOUNTS = "accounts"
const val ROUTE_TASKS = "tasks"
const val ROUTE_MONITOR = "monitor"
const val ROUTE_EVIDENCE = "evidence"
const val ROUTE_API_SECURITY = "api_security"
const val ROUTE_SETTINGS = "settings"

enum class AppDestination(
    val route: String,
    @StringRes val labelRes: Int,
    @StringRes val fullLabelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD(
        route = ROUTE_DASHBOARD,
        labelRes = R.string.nav_dashboard,
        fullLabelRes = R.string.nav_dashboard,
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard"
    ),
    PORTAL(
        route = ROUTE_PORTAL,
        labelRes = R.string.nav_portal,
        fullLabelRes = R.string.nav_portal_full,
        selectedIcon = Icons.Filled.Language,
        unselectedIcon = Icons.Outlined.Language,
        testTag = "nav_portal"
    ),
    TASKS(
        route = ROUTE_TASKS,
        labelRes = R.string.nav_tasks,
        fullLabelRes = R.string.nav_tasks_full,
        selectedIcon = Icons.Filled.ViewList,
        unselectedIcon = Icons.AutoMirrored.Outlined.FormatListBulleted,
        testTag = "nav_tasks"
    ),
    MONITOR(
        route = ROUTE_MONITOR,
        labelRes = R.string.nav_monitor,
        fullLabelRes = R.string.nav_monitor_full,
        selectedIcon = Icons.Filled.PlayCircle,
        unselectedIcon = Icons.Outlined.PlayCircle,
        testTag = "nav_monitor"
    ),
    ACCOUNTS(
        route = ROUTE_ACCOUNTS,
        labelRes = R.string.nav_accounts,
        fullLabelRes = R.string.nav_accounts,
        selectedIcon = Icons.Filled.AccountCircle,
        unselectedIcon = Icons.Outlined.AccountCircle,
        testTag = "nav_accounts"
    ),
    EVIDENCE(
        route = ROUTE_EVIDENCE,
        labelRes = R.string.nav_evidence,
        fullLabelRes = R.string.nav_evidence,
        selectedIcon = Icons.Filled.Image,
        unselectedIcon = Icons.Outlined.Image,
        testTag = "nav_evidence"
    ),
    API_SECURITY(
        route = ROUTE_API_SECURITY,
        labelRes = R.string.nav_api_security,
        fullLabelRes = R.string.nav_api_security,
        selectedIcon = Icons.Filled.Security,
        unselectedIcon = Icons.Outlined.Security,
        testTag = "nav_api_security"
    ),
    SETTINGS(
        route = ROUTE_SETTINGS,
        labelRes = R.string.nav_settings,
        fullLabelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
}

private val phonePrimaryDestinations = listOf(
    AppDestination.DASHBOARD,
    AppDestination.PORTAL,
    AppDestination.TASKS,
    AppDestination.MONITOR
)

private val phoneMoreDestinations = listOf(
    AppDestination.ACCOUNTS,
    AppDestination.EVIDENCE,
    AppDestination.API_SECURITY,
    AppDestination.SETTINGS
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrSocialAppShell(
    viewModel: WorkspaceViewModel,
    state: WorkspaceUiState,
    navController: NavHostController = rememberNavController()
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD
    var showMoreSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(state.pendingSharedUrl) {
        if (!state.pendingSharedUrl.isNullOrBlank()) {
            navController.navigateSingleTop(ROUTE_PORTAL)
        }
    }

    val navigateTo: (String) -> Unit = { route ->
        showMoreSheet = false
        navController.navigateSingleTop(route)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isExpanded = maxWidth >= 840.dp
        val isMedium = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isMedium) {
                    PhoneBottomNavigationBar(
                        currentRoute = currentRoute,
                        pendingTasks = state.telemetry.pendingTasks,
                        evidenceCount = state.evidence.size,
                        onNavigate = navigateTo,
                        onOpenMore = { showMoreSheet = true }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isMedium) {
                    TabletNavigationRail(
                        currentRoute = currentRoute,
                        pendingTasks = state.telemetry.pendingTasks,
                        accountCount = state.accounts.size,
                        evidenceCount = state.evidence.size,
                        onNavigate = navigateTo
                    )
                    VerticalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = if (isExpanded) 1180.dp else 800.dp)
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                state = state,
                                isExpanded = isExpanded,
                                onRefresh = viewModel::logDashboardRefresh,
                                onNavigatePortal = { navigateTo(ROUTE_PORTAL) },
                                onNavigateAccounts = { navigateTo(ROUTE_ACCOUNTS) },
                                onNavigateTasks = { navigateTo(ROUTE_TASKS) },
                                onNavigateEvidence = { navigateTo(ROUTE_EVIDENCE) },
                                onNavigateMonitor = { navigateTo(ROUTE_MONITOR) },
                                onNavigateApi = { navigateTo(ROUTE_API_SECURITY) }
                            )
                        }
                        composable(ROUTE_PORTAL) {
                            PortalScreen(
                                state = state,
                                onPortalOpened = viewModel::logPortalOpened,
                                onImportTask = viewModel::importTask,
                                onConsumeSharedUrl = viewModel::consumeSharedUrl,
                                onShowMessage = viewModel::emitMessage,
                                onOpenTaskQueue = { navigateTo(ROUTE_TASKS) }
                            )
                        }
                        composable(ROUTE_ACCOUNTS) {
                            AccountsScreen(
                                state = state,
                                onAddAccount = viewModel::addAccount,
                                onUpdateAccount = viewModel::updateAccount,
                                onSetPrimary = viewModel::setPrimaryAccount,
                                onDeleteAccount = viewModel::deleteAccount
                            )
                        }
                        composable(ROUTE_TASKS) {
                            TaskQueueScreen(
                                state = state,
                                onNavigatePortal = { navigateTo(ROUTE_PORTAL) },
                                onAttachEvidenceClick = { taskId ->
                                    viewModel.prepareEvidenceAttachmentForTask(taskId)
                                    navigateTo(ROUTE_EVIDENCE)
                                },
                                onUpdateStatus = viewModel::updateTaskStatus,
                                onUpdateDetails = viewModel::updateTaskDetails,
                                onDeleteTask = viewModel::deleteTask,
                                onShowMessage = viewModel::emitMessage
                            )
                        }
                        composable(ROUTE_MONITOR) {
                            RunMonitorScreen(
                                state = state,
                                onStartSession = viewModel::startSession,
                                onPauseSession = viewModel::pauseSession,
                                onResumeSession = viewModel::resumeSession,
                                onEndSession = viewModel::endSession
                            )
                        }
                        composable(ROUTE_EVIDENCE) {
                            EvidenceScreen(
                                state = state,
                                onAttachEvidence = viewModel::attachEvidence,
                                onUpdateEvidenceStatus = viewModel::updateEvidenceStatus,
                                onReassignEvidence = viewModel::reassignEvidence,
                                onDeleteEvidence = viewModel::deleteEvidence,
                                onClearPreselectedTask = { viewModel.prepareEvidenceAttachmentForTask(null) },
                                onShowMessage = viewModel::emitMessage
                            )
                        }
                        composable(ROUTE_API_SECURITY) {
                            ApiSecurityScreen(
                                state = state,
                                onSaveProxyUrl = viewModel::saveBackendProxyUrl,
                                onTestConnection = viewModel::testPartnerApiConnection
                            )
                        }
                        composable(ROUTE_SETTINGS) {
                            SettingsScreen(
                                state = state,
                                onSelectTheme = viewModel::setThemeMode,
                                onToggleNotifications = viewModel::setNotificationsEnabled,
                                onToggleConfirmStatus = viewModel::setConfirmBeforeStatusChange,
                                onBuildJsonExport = viewModel::buildJsonExport,
                                onBuildCsvExport = viewModel::buildCsvExport,
                                onClearLogs = viewModel::clearLogs,
                                onResetAllData = viewModel::resetAllData,
                                onShowMessage = viewModel::emitMessage
                            )
                        }
                    }
                }
            }
        }
    }

    if (showMoreSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.nav_more_sheet_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                phoneMoreDestinations.forEach { dest ->
                    val selected = currentRoute == dest.route
                    val badgeCount = when (dest) {
                        AppDestination.ACCOUNTS -> state.accounts.size
                        AppDestination.EVIDENCE -> state.evidence.size
                        else -> 0
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { navigateTo(dest.route) }
                            .testTag("more_${dest.testTag}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(dest.fullLabelRes),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            if (badgeCount > 0) {
                                Badge(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = Color.White
                                ) {
                                    Text(badgeCount.toString())
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun PhoneBottomNavigationBar(
    currentRoute: String,
    pendingTasks: Int,
    evidenceCount: Int,
    onNavigate: (String) -> Unit,
    onOpenMore: () -> Unit
) {
    val isInMore = phoneMoreDestinations.any { it.route == currentRoute }
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        phonePrimaryDestinations.forEach { dest ->
            val selected = currentRoute == dest.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(dest.route) },
                modifier = Modifier.testTag(dest.testTag),
                icon = {
                    if (dest == AppDestination.TASKS && pendingTasks > 0) {
                        BadgedBox(
                            badge = {
                                Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                    Text(pendingTasks.toString())
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = stringResource(dest.fullLabelRes)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                            contentDescription = stringResource(dest.fullLabelRes)
                        )
                    }
                },
                label = {
                    Text(
                        text = stringResource(dest.labelRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
        NavigationBarItem(
            selected = isInMore,
            onClick = onOpenMore,
            modifier = Modifier.testTag("nav_more"),
            icon = {
                if (evidenceCount > 0 && !isInMore) {
                    BadgedBox(
                        badge = {
                            Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                                Text(evidenceCount.toString())
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (isInMore) Icons.Filled.MoreHoriz else Icons.Outlined.MoreHoriz,
                            contentDescription = stringResource(R.string.nav_more)
                        )
                    }
                } else {
                    Icon(
                        imageVector = if (isInMore) Icons.Filled.MoreHoriz else Icons.Outlined.MoreHoriz,
                        contentDescription = stringResource(R.string.nav_more)
                    )
                }
            },
            label = { Text(stringResource(R.string.nav_more), maxLines = 1) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.secondary,
                selectedTextColor = MaterialTheme.colorScheme.secondary,
                indicatorColor = MaterialTheme.colorScheme.secondaryContainer
            )
        )
    }
}

@Composable
private fun TabletNavigationRail(
    currentRoute: String,
    pendingTasks: Int,
    accountCount: Int,
    evidenceCount: Int,
    onNavigate: (String) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        header = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "PR",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            AppDestination.entries.forEach { dest ->
                val selected = currentRoute == dest.route
                val badge = when (dest) {
                    AppDestination.TASKS -> pendingTasks
                    AppDestination.ACCOUNTS -> accountCount
                    AppDestination.EVIDENCE -> evidenceCount
                    else -> 0
                }
                NavigationRailItem(
                    selected = selected,
                    onClick = { onNavigate(dest.route) },
                    modifier = Modifier.testTag("rail_${dest.testTag}"),
                    icon = {
                        if (badge > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                        Text(badge.toString())
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.fullLabelRes)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = stringResource(dest.fullLabelRes)
                            )
                        }
                    },
                    label = {
                        Text(
                            text = stringResource(dest.labelRes),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }
    }
}

private fun NavHostController.navigateSingleTop(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}
