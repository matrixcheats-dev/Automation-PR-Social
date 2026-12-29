package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PlaylistAddCheck
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.InstagramAccount
import com.example.data.local.TaskCategory
import com.example.data.local.TaskRecord
import com.example.data.local.TaskStatus
import com.example.data.remote.PartnerApiDiagnosticClient
import com.example.platform.BrowserLaunchResult
import com.example.platform.FormatUtils
import com.example.platform.SafeBrowserHelper
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GraphiteCard
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.PrSocialThemeTokens
import com.example.ui.viewmodel.WorkspaceUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskQueueScreen(
    state: WorkspaceUiState,
    onNavigatePortal: () -> Unit,
    onAttachEvidenceClick: (Long) -> Unit,
    onUpdateStatus: (Long, TaskStatus) -> Unit,
    onUpdateDetails: (
        taskId: Long,
        category: TaskCategory,
        targetUrl: String,
        description: String,
        requiredComment: String,
        submissionUrl: String,
        assignedAccountId: Long?,
        userNotes: String,
        onResult: (String?) -> Unit
    ) -> Unit,
    onDeleteTask: (TaskRecord) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val toolbarColor = MaterialTheme.colorScheme.surface.toArgb()

    var searchQuery by remember { mutableStateOf("") }
    var selectedStatusFilter by remember { mutableStateOf<TaskStatus?>(null) }
    var selectedCategoryFilter by remember { mutableStateOf<TaskCategory?>(null) }
    var inspectedTask by remember { mutableStateOf<TaskRecord?>(null) }
    var pendingCompleteTask by remember { mutableStateOf<TaskRecord?>(null) }
    var pendingDeleteTask by remember { mutableStateOf<TaskRecord?>(null) }

    val accountsById = remember(state.accounts) { state.accounts.associateBy { it.id } }

    val filtered = remember(state.tasks, searchQuery, selectedStatusFilter, selectedCategoryFilter) {
        val q = searchQuery.trim().lowercase()
        state.tasks.filter { task ->
            val matchStatus = selectedStatusFilter == null || task.status == selectedStatusFilter
            val matchCat = selectedCategoryFilter == null || task.category == selectedCategoryFilter
            val matchQuery = q.isEmpty() ||
                task.taskCode.lowercase().contains(q) ||
                task.description.lowercase().contains(q) ||
                task.targetUrl.lowercase().contains(q)
            matchStatus && matchCat && matchQuery
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigatePortal,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("tasks_fab_import")
            ) {
                Icon(Icons.Outlined.AddLink, contentDescription = stringResource(R.string.tasks_import))
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("tasks_screen"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ScreenHeader(
                    title = stringResource(R.string.tasks_title),
                    subtitle = stringResource(R.string.tasks_subtitle)
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text("Search Task ID, description, or URL") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tasks_search_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategoryFilter == null,
                        onClick = { selectedCategoryFilter = null },
                        label = { Text("All Types") }
                    )
                    TaskCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategoryFilter == cat,
                            onClick = { selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedStatusFilter == null,
                        onClick = { selectedStatusFilter = null },
                        label = { Text("All Statuses") }
                    )
                    TaskStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatusFilter == st,
                            onClick = { selectedStatusFilter = if (selectedStatusFilter == st) null else st },
                            label = { Text(st.label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.PlaylistAddCheck,
                        title = if (state.tasks.isEmpty()) {
                            stringResource(R.string.tasks_empty_title)
                        } else {
                            "No Matching Tasks"
                        },
                        body = if (state.tasks.isEmpty()) {
                            stringResource(R.string.tasks_empty_body)
                        } else {
                            "Adjust your search or status filter chips to view other tasks."
                        },
                        actionLabel = if (state.tasks.isEmpty()) stringResource(R.string.tasks_import) else null,
                        onAction = onNavigatePortal
                    )
                }
            } else {
                items(filtered, key = { it.id }) { task ->
                    val account = task.assignedAccountId?.let { accountsById[it] }
                    val evidenceCount = state.evidence.count { it.taskId == task.id }
                    TaskCard(
                        task = task,
                        account = account,
                        evidenceCount = evidenceCount,
                        onView = { inspectedTask = task },
                        onOpenTarget = {
                            when (val res = SafeBrowserHelper.openUrl(context, task.targetUrl, toolbarColor)) {
                                is BrowserLaunchResult.Launched -> {
                                    if (task.status == TaskStatus.IMPORTED || task.status == TaskStatus.READY_FOR_REVIEW) {
                                        onUpdateStatus(task.id, TaskStatus.OPENED)
                                    }
                                    onShowMessage("Target link opened in browser.")
                                }
                                is BrowserLaunchResult.Failed -> onShowMessage(res.message)
                            }
                        },
                        onCopyComment = {
                            val ok = SafeBrowserHelper.copyToClipboard(context, "Task Comment", task.requiredComment)
                            onShowMessage(if (ok) "Comment text copied to clipboard." else "Could not copy comment.")
                        },
                        onMarkCompleted = {
                            if (state.settings.confirmBeforeStatusChange) {
                                pendingCompleteTask = task
                            } else {
                                onUpdateStatus(task.id, TaskStatus.COMPLETED)
                            }
                        },
                        onAttachEvidence = { onAttachEvidenceClick(task.id) },
                        onOpenSubmission = {
                            val url = task.submissionUrl.ifBlank { PartnerApiDiagnosticClient.OFFICIAL_PORTAL_URL }
                            when (val res = SafeBrowserHelper.openUrl(context, url, toolbarColor)) {
                                is BrowserLaunchResult.Launched -> onShowMessage("Submission page opened.")
                                is BrowserLaunchResult.Failed -> onShowMessage(res.message)
                            }
                        }
                    )
                }
            }
        }
    }

    inspectedTask?.let { task ->
        val liveTask = state.tasks.firstOrNull { it.id == task.id } ?: task
        TaskDetailSheet(
            task = liveTask,
            accounts = state.accounts,
            evidenceCount = state.evidence.count { it.taskId == liveTask.id },
            onDismiss = { inspectedTask = null },
            onUpdateStatus = { newStatus -> onUpdateStatus(liveTask.id, newStatus) },
            onSaveNotesAndAccount = { cat, url, desc, comment, subUrl, accId, notes, onErr ->
                onUpdateDetails(liveTask.id, cat, url, desc, comment, subUrl, accId, notes, onErr)
            },
            onAttachEvidence = {
                inspectedTask = null
                onAttachEvidenceClick(liveTask.id)
            },
            onDelete = {
                inspectedTask = null
                pendingDeleteTask = liveTask
            }
        )
    }

    pendingCompleteTask?.let { task ->
        AlertDialog(
            onDismissRequest = { pendingCompleteTask = null },
            title = { Text("Confirm Manual Completion") },
            text = {
                Text("Confirm that you personally reviewed and completed ${task.taskCode} outside this app. No actions were performed automatically.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateStatus(task.id, TaskStatus.COMPLETED)
                        pendingCompleteTask = null
                    },
                    modifier = Modifier.testTag("confirm_complete_task_button")
                ) {
                    Text("Yes, Mark Completed")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCompleteTask = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    pendingDeleteTask?.let { task ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTask = null },
            title = { Text("Delete ${task.taskCode}?") },
            text = { Text("This removes the task record and its linked evidence entries from local storage.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTask(task)
                        pendingDeleteTask = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTask = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun TaskCard(
    task: TaskRecord,
    account: InstagramAccount?,
    evidenceCount: Int,
    onView: () -> Unit,
    onOpenTarget: () -> Unit,
    onCopyComment: () -> Unit,
    onMarkCompleted: () -> Unit,
    onAttachEvidence: () -> Unit,
    onOpenSubmission: () -> Unit
) {
    val semantic = PrSocialThemeTokens.semantic
    val (statusColor, statusBg) = when (task.status) {
        TaskStatus.COMPLETED -> semantic.success to semantic.successContainer
        TaskStatus.EVIDENCE_ATTACHED, TaskStatus.SUBMITTED_MANUALLY ->
            MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.secondaryContainer
        TaskStatus.REJECTED, TaskStatus.CANCELLED ->
            MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.errorContainer
        TaskStatus.AWAITING_MANUAL_CONFIRMATION -> semantic.warning to semantic.warningContainer
        else -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
    }

    GraphiteCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_card_${task.taskCode}"),
        onClick = onView
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = task.taskCode,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                StatusPill(
                    label = task.category.label.uppercase(),
                    contentColor = MaterialTheme.colorScheme.secondary,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    leadingDot = false
                )
            }
            StatusPill(
                label = task.status.label.uppercase(),
                contentColor = statusColor,
                containerColor = statusBg
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = task.description,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = task.targetUrl,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = account?.let { "@${it.username}" } ?: "Unassigned",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = "$evidenceCount evidence",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = FormatUtils.formatDateTime(task.createdAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (task.requiredComment.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Comment: \"${task.requiredComment}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onCopyComment,
                    modifier = Modifier.testTag("task_copy_comment_${task.taskCode}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy Comment Text",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onView,
                modifier = Modifier.testTag("task_view_${task.taskCode}")
            ) {
                Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("View")
            }
            FilledTonalButton(
                onClick = onOpenTarget,
                modifier = Modifier.testTag("task_open_link_${task.taskCode}")
            ) {
                Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open Link")
            }
            OutlinedButton(
                onClick = onAttachEvidence,
                modifier = Modifier.testTag("task_attach_${task.taskCode}")
            ) {
                Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Evidence")
            }
            OutlinedButton(onClick = onOpenSubmission) {
                Icon(Icons.Outlined.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Submission")
            }
            if (task.status != TaskStatus.COMPLETED) {
                Button(
                    onClick = onMarkCompleted,
                    modifier = Modifier.testTag("task_complete_${task.taskCode}")
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mark Completed")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskDetailSheet(
    task: TaskRecord,
    accounts: List<InstagramAccount>,
    evidenceCount: Int,
    onDismiss: () -> Unit,
    onUpdateStatus: (TaskStatus) -> Unit,
    onSaveNotesAndAccount: (
        category: TaskCategory,
        targetUrl: String,
        description: String,
        requiredComment: String,
        submissionUrl: String,
        assignedAccountId: Long?,
        userNotes: String,
        onError: (String?) -> Unit
    ) -> Unit,
    onAttachEvidence: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var description by remember(task.id) { mutableStateOf(task.description) }
    var targetUrl by remember(task.id) { mutableStateOf(task.targetUrl) }
    var requiredComment by remember(task.id) { mutableStateOf(task.requiredComment) }
    var submissionUrl by remember(task.id) { mutableStateOf(task.submissionUrl) }
    var notes by remember(task.id) { mutableStateOf(task.userNotes) }
    var category by remember(task.id) { mutableStateOf(task.category) }
    var selectedAccountId by remember(task.id) { mutableStateOf(task.assignedAccountId) }
    var accountExpanded by remember { mutableStateOf(false) }
    var editError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = task.taskCode,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Created ${FormatUtils.formatFullDateTime(task.createdAt)} • $evidenceCount evidence",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Text(
                text = "Manual Status Transition",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TaskStatus.entries.forEach { status ->
                    FilterChip(
                        selected = task.status == status,
                        onClick = { if (task.status != status) onUpdateStatus(status) },
                        label = { Text(status.label) }
                    )
                }
            }

            OutlinedTextField(
                value = targetUrl,
                onValueChange = { targetUrl = it; editError = null },
                label = { Text("Target URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = requiredComment,
                onValueChange = { requiredComment = it },
                label = { Text("Required Comment Text") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = submissionUrl,
                onValueChange = { submissionUrl = it; editError = null },
                label = { Text("Submission Page URL") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            val selectedAcc = accounts.firstOrNull { it.id == selectedAccountId }
            ExposedDropdownMenuBox(
                expanded = accountExpanded,
                onExpandedChange = { accountExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedAcc?.let { "@${it.username}" } ?: "Unassigned",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Assigned Account") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = accountExpanded,
                    onDismissRequest = { accountExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Unassigned") },
                        onClick = { selectedAccountId = null; accountExpanded = false }
                    )
                    accounts.forEach { acc ->
                        DropdownMenuItem(
                            text = { Text("@${acc.username}") },
                            onClick = { selectedAccountId = acc.id; accountExpanded = false }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("User Notes") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (editError != null) {
                Text(
                    text = editError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onSaveNotesAndAccount(
                            category, targetUrl, description, requiredComment,
                            submissionUrl, selectedAccountId, notes
                        ) { err ->
                            if (err != null) editError = err else onDismiss()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.AssignmentTurnedIn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Changes")
                }
                OutlinedButton(onClick = onAttachEvidence) {
                    Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Evidence")
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
