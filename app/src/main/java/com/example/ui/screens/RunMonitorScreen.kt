package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.SessionState
import com.example.platform.FormatUtils
import com.example.ui.components.GraphiteCard
import com.example.ui.components.SafetyNoticeBanner
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.PrSocialThemeTokens
import com.example.ui.viewmodel.WorkspaceUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RunMonitorScreen(
    state: WorkspaceUiState,
    onStartSession: (taskId: Long?, accountId: Long?) -> Unit,
    onPauseSession: () -> Unit,
    onResumeSession: () -> Unit,
    onEndSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = PrSocialThemeTokens.semantic
    val sessionState = state.settings.activeSessionState

    var selectedAccountId by remember {
        mutableStateOf(state.settings.activeSessionAccountId ?: state.telemetry.primaryAccount?.id)
    }
    var selectedTaskId by remember {
        mutableStateOf(state.settings.activeSessionTaskId ?: state.tasks.firstOrNull { !it.status.isTerminal }?.id)
    }
    var accountExpanded by remember { mutableStateOf(false) }
    var taskExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(state.settings.activeSessionAccountId, state.settings.activeSessionTaskId) {
        if (sessionState != SessionState.IDLE) {
            selectedAccountId = state.settings.activeSessionAccountId
            selectedTaskId = state.settings.activeSessionTaskId
        }
    }

    val currentAccount = state.accounts.firstOrNull { it.id == selectedAccountId }
    val currentTask = state.tasks.firstOrNull { it.id == selectedTaskId }
    val evidenceForTask = currentTask?.let { t -> state.evidence.filter { it.taskId == t.id } }.orEmpty()

    val accentColor by animateColorAsState(
        targetValue = when (sessionState) {
            SessionState.RUNNING -> MaterialTheme.colorScheme.primary
            SessionState.PAUSED -> semantic.warning
            SessionState.IDLE -> MaterialTheme.colorScheme.secondary
        },
        animationSpec = spring(),
        label = "session_accent"
    )
    val badgeBg = when (sessionState) {
        SessionState.RUNNING -> MaterialTheme.colorScheme.primaryContainer
        SessionState.PAUSED -> semantic.warningContainer
        SessionState.IDLE -> MaterialTheme.colorScheme.secondaryContainer
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("monitor_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                title = stringResource(R.string.monitor_title),
                subtitle = stringResource(R.string.monitor_subtitle)
            )
        }

        item {
            SafetyNoticeBanner(
                text = stringResource(R.string.monitor_notice),
                icon = Icons.Outlined.Security,
                accentColor = MaterialTheme.colorScheme.secondary
            )
        }

        // Live Session Timer & Controls
        item {
            GraphiteCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = accentColor.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Workflow Session",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StatusPill(
                        label = sessionState.label.uppercase(),
                        contentColor = accentColor,
                        containerColor = badgeBg
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = FormatUtils.formatDuration(state.liveSessionElapsedMs),
                    style = MaterialTheme.typography.displayLarge,
                    color = accentColor,
                    modifier = Modifier.testTag("monitor_timer_text")
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (state.settings.activeSessionStartMs != null) {
                        "Started: ${FormatUtils.formatFullDateTime(state.settings.activeSessionStartMs)}"
                    } else {
                        "Ready to track a manual review session."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (sessionState) {
                        SessionState.IDLE -> {
                            Button(
                                onClick = { onStartSession(selectedTaskId, selectedAccountId) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("monitor_start_button")
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.monitor_start))
                            }
                        }
                        SessionState.RUNNING -> {
                            FilledTonalButton(
                                onClick = onPauseSession,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("monitor_pause_button")
                            ) {
                                Icon(Icons.Outlined.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.monitor_pause))
                            }
                            OutlinedButton(
                                onClick = onEndSession,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("monitor_end_button")
                            ) {
                                Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.monitor_end))
                            }
                        }
                        SessionState.PAUSED -> {
                            Button(
                                onClick = onResumeSession,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("monitor_resume_button")
                            ) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.monitor_resume))
                            }
                            OutlinedButton(
                                onClick = onEndSession,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("monitor_end_button")
                            ) {
                                Icon(Icons.Outlined.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.monitor_end))
                            }
                        }
                    }
                }
            }
        }

        // Session Context Selectors & Status
        item {
            GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Tracked Context",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))

                ExposedDropdownMenuBox(
                    expanded = accountExpanded && sessionState == SessionState.IDLE,
                    onExpandedChange = { if (sessionState == SessionState.IDLE) accountExpanded = it }
                ) {
                    OutlinedTextField(
                        value = currentAccount?.let { "@${it.username} (${it.displayName})" } ?: "No account selected",
                        onValueChange = {},
                        readOnly = true,
                        enabled = sessionState == SessionState.IDLE,
                        label = { Text("Selected Account") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = accountExpanded && sessionState == SessionState.IDLE,
                        onDismissRequest = { accountExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("None") },
                            onClick = { selectedAccountId = null; accountExpanded = false }
                        )
                        state.accounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text("@${acc.username}") },
                                onClick = { selectedAccountId = acc.id; accountExpanded = false }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                ExposedDropdownMenuBox(
                    expanded = taskExpanded && sessionState == SessionState.IDLE,
                    onExpandedChange = { if (sessionState == SessionState.IDLE) taskExpanded = it }
                ) {
                    OutlinedTextField(
                        value = currentTask?.let { "${it.taskCode} • ${it.category.label}" } ?: "No task selected",
                        onValueChange = {},
                        readOnly = true,
                        enabled = sessionState == SessionState.IDLE,
                        label = { Text("Current Task") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = taskExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = taskExpanded && sessionState == SessionState.IDLE,
                        onDismissRequest = { taskExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("None") },
                            onClick = { selectedTaskId = null; taskExpanded = false }
                        )
                        state.tasks.forEach { t ->
                            DropdownMenuItem(
                                text = { Text("${t.taskCode} (${t.status.label})") },
                                onClick = { selectedTaskId = t.id; taskExpanded = false }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Task Status",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = currentTask?.status?.label ?: "—",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Evidence Status",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (evidenceForTask.isEmpty()) {
                                "None attached"
                            } else {
                                "${evidenceForTask.size} attached (${evidenceForTask.first().submissionStatus.label})"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (evidenceForTask.isEmpty()) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                semantic.success
                            }
                        )
                    }
                }
            }
        }

        // Recent Events & Activity History
        item {
            Text(
                text = "Application Event Stream",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (state.activityLogs.isEmpty()) {
            item {
                GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No events recorded yet. Start a session or perform task actions to view real-time entries.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.activityLogs.take(40), key = { it.id }) { log ->
                GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                    ActivityLogRow(log = log)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
