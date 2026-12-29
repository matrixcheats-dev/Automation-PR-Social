package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.AssignmentLate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ActivityLog
import com.example.data.local.ActivitySeverity
import com.example.data.local.ApiDiagnosticState
import com.example.data.local.SessionState
import com.example.platform.FormatUtils
import com.example.ui.components.BarActivityChart
import com.example.ui.components.GraphiteCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.LineActivityChart
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.PrSocialThemeTokens
import com.example.ui.viewmodel.WorkspaceUiState

@Composable
fun DashboardScreen(
    state: WorkspaceUiState,
    isExpanded: Boolean,
    onRefresh: () -> Unit,
    onNavigatePortal: () -> Unit,
    onNavigateAccounts: () -> Unit,
    onNavigateTasks: () -> Unit,
    onNavigateEvidence: () -> Unit,
    onNavigateMonitor: () -> Unit,
    onNavigateApi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = PrSocialThemeTokens.semantic
    val telemetry = state.telemetry
    val apiColor = when (state.settings.lastApiStatus) {
        ApiDiagnosticState.CONNECTED -> semantic.success
        ApiDiagnosticState.ERROR -> MaterialTheme.colorScheme.error
        ApiDiagnosticState.OFFLINE -> semantic.warning
        ApiDiagnosticState.NOT_CONFIGURED -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val apiBg = when (state.settings.lastApiStatus) {
        ApiDiagnosticState.CONNECTED -> semantic.successContainer
        ApiDiagnosticState.ERROR -> MaterialTheme.colorScheme.errorContainer
        ApiDiagnosticState.OFFLINE -> semantic.warningContainer
        ApiDiagnosticState.NOT_CONFIGURED -> MaterialTheme.colorScheme.surfaceContainerHigh
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ScreenHeader(
                title = stringResource(R.string.dashboard_title),
                subtitle = stringResource(R.string.dashboard_subtitle),
                trailing = {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("dashboard_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }

        // Hero Banner with real status telemetry
        item {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_portal_banner_1798565307153)
            } else null

            Surface(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.7f)),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = R.drawable.img_portal_banner_1798565307153,
                        contentDescription = stringResource(R.string.cd_portal_banner),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.92f),
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.65f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                label = "HUMAN-CONTROLLED",
                                contentColor = MaterialTheme.colorScheme.secondary,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f)
                            )
                            StatusPill(
                                label = if (state.settings.activeSessionState == SessionState.RUNNING) {
                                    "SESSION LIVE ${FormatUtils.formatDuration(state.liveSessionElapsedMs)}"
                                } else {
                                    state.settings.lastApiStatus.label.uppercase()
                                },
                                contentColor = if (state.settings.activeSessionState == SessionState.RUNNING) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    apiColor
                                },
                                containerColor = if (state.settings.activeSessionState == SessionState.RUNNING) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f)
                                } else {
                                    apiBg.copy(alpha = 0.9f)
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (telemetry.primaryAccount != null) {
                                "@${telemetry.primaryAccount.username}"
                            } else {
                                stringResource(R.string.dashboard_no_primary)
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (telemetry.primaryAccount != null) {
                                "${telemetry.primaryAccount.displayName} • ${if (telemetry.primaryAccount.isActive) "Active profile" else "Inactive profile"}"
                            } else {
                                "Register Instagram metadata to tag tasks and sessions."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onNavigatePortal,
                                modifier = Modifier.testTag("dashboard_import_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddLink,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import Task")
                            }
                            OutlinedButton(
                                onClick = onNavigateAccounts,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier.testTag("dashboard_add_account_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Accounts")
                            }
                        }
                    }
                }
            }
        }

        // KPI Metric Grid (strictly derived from real Room data)
        item {
            if (isExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KpiMetricCard(
                        label = stringResource(R.string.dashboard_kpi_profiles),
                        value = telemetry.totalProfiles.toString(),
                        sublabel = "${telemetry.activeProfiles} active",
                        icon = Icons.Outlined.AccountCircle,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateAccounts
                    )
                    KpiMetricCard(
                        label = stringResource(R.string.dashboard_kpi_pending),
                        value = telemetry.pendingTasks.toString(),
                        sublabel = "${telemetry.awaitingManualAction} awaiting action",
                        icon = Icons.Outlined.PendingActions,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateTasks
                    )
                    KpiMetricCard(
                        label = stringResource(R.string.dashboard_kpi_awaiting_evidence),
                        value = telemetry.evidenceAwaitingSubmission.toString(),
                        sublabel = "Manual proof",
                        icon = Icons.Outlined.ImageSearch,
                        accentColor = semantic.warning,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateEvidence
                    )
                    KpiMetricCard(
                        label = stringResource(R.string.dashboard_kpi_completed),
                        value = telemetry.completedManually.toString(),
                        sublabel = "User confirmed",
                        icon = Icons.Outlined.CheckCircle,
                        accentColor = semantic.success,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateTasks
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KpiMetricCard(
                            label = stringResource(R.string.dashboard_kpi_profiles),
                            value = telemetry.totalProfiles.toString(),
                            sublabel = "${telemetry.activeProfiles} active",
                            icon = Icons.Outlined.AccountCircle,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateAccounts
                        )
                        KpiMetricCard(
                            label = stringResource(R.string.dashboard_kpi_pending),
                            value = telemetry.pendingTasks.toString(),
                            sublabel = "${telemetry.awaitingManualAction} awaiting action",
                            icon = Icons.Outlined.PendingActions,
                            accentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateTasks
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KpiMetricCard(
                            label = stringResource(R.string.dashboard_kpi_awaiting_evidence),
                            value = telemetry.evidenceAwaitingSubmission.toString(),
                            sublabel = "Manual proof",
                            icon = Icons.Outlined.ImageSearch,
                            accentColor = semantic.warning,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateEvidence
                        )
                        KpiMetricCard(
                            label = stringResource(R.string.dashboard_kpi_completed),
                            value = telemetry.completedManually.toString(),
                            sublabel = "User confirmed",
                            icon = Icons.Outlined.CheckCircle,
                            accentColor = semantic.success,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateTasks
                        )
                    }
                }
            }
        }

        // Sync & API Status Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GraphiteCard(
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateApi
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (state.settings.lastApiStatus == ApiDiagnosticState.CONNECTED) {
                                Icons.Rounded.Shield
                            } else {
                                Icons.Outlined.CloudOff
                            },
                            contentDescription = null,
                            tint = apiColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.dashboard_api_status),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.settings.lastApiStatus.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = apiColor
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (state.settings.lastApiBalanceDisplay.isNotBlank()) {
                            "Balance: ${state.settings.lastApiBalanceDisplay}"
                        } else {
                            "Tap to inspect config"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                GraphiteCard(
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateMonitor
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.dashboard_last_sync),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = FormatUtils.formatDateTime(state.settings.lastSyncTimestamp),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Monitor: ${state.settings.activeSessionState.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // Quick Actions Row
        item {
            GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.dashboard_quick_actions),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onNavigatePortal,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_portal_button")
                    ) {
                        Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Portal", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onNavigateTasks,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_tasks_button")
                    ) {
                        Icon(Icons.Outlined.AssignmentLate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Tasks", maxLines = 1)
                    }
                    FilledTonalButton(
                        onClick = onNavigateMonitor,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_monitor_button")
                    ) {
                        Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Monitor", maxLines = 1)
                    }
                }
            }
        }

        // Daily & Weekly Activity Charts (real Room data)
        item {
            if (isExpanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GraphiteCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.dashboard_daily_activity),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Derived from recorded local events",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        BarActivityChart(
                            points = telemetry.dailyActivity,
                            accentColor = MaterialTheme.colorScheme.primary,
                            emptyMessage = "No events in the last 7 days yet."
                        )
                    }
                    GraphiteCard(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.dashboard_weekly_activity),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Rolling 4-week event volume",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LineActivityChart(
                            points = telemetry.weeklyActivity,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            emptyMessage = "No weekly history recorded yet."
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.dashboard_daily_activity),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Derived from recorded local events",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        BarActivityChart(
                            points = telemetry.dailyActivity,
                            accentColor = MaterialTheme.colorScheme.primary,
                            emptyMessage = "No events in the last 7 days yet."
                        )
                    }
                    GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.dashboard_weekly_activity),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Rolling 4-week event volume",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LineActivityChart(
                            points = telemetry.weeklyActivity,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            emptyMessage = "No weekly history recorded yet."
                        )
                    }
                }
            }
        }

        // Recent Activity Feed
        item {
            GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_recent_activity),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${state.activityLogs.size} total",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                val recent = state.activityLogs.take(6)
                if (recent.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.dashboard_no_activity),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        recent.forEach { log ->
                            ActivityLogRow(log = log)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
fun ActivityLogRow(
    log: ActivityLog,
    modifier: Modifier = Modifier
) {
    val semantic = PrSocialThemeTokens.semantic
    val dotColor = when (log.severity) {
        ActivitySeverity.SUCCESS -> semantic.success
        ActivitySeverity.WARNING -> semantic.warning
        ActivitySeverity.ERROR -> MaterialTheme.colorScheme.error
        ActivitySeverity.INFO -> MaterialTheme.colorScheme.secondary
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = log.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = FormatUtils.formatShortTime(log.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (log.detail.isNotBlank()) {
                Text(
                    text = log.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
