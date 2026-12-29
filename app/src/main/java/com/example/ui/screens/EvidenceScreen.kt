package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.EvidenceRecord
import com.example.data.local.EvidenceSubmissionStatus
import com.example.data.local.TaskRecord
import com.example.platform.FormatUtils
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GraphiteCard
import com.example.ui.components.SafetyNoticeBanner
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.PrSocialThemeTokens
import com.example.ui.viewmodel.WorkspaceUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EvidenceScreen(
    state: WorkspaceUiState,
    onAttachEvidence: (taskId: Long, uri: Uri, notes: String) -> Unit,
    onUpdateEvidenceStatus: (EvidenceRecord, EvidenceSubmissionStatus) -> Unit,
    onReassignEvidence: (EvidenceRecord, Long) -> Unit,
    onDeleteEvidence: (EvidenceRecord) -> Unit,
    onClearPreselectedTask: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTaskId by remember {
        mutableStateOf(state.selectedTaskIdForEvidence ?: state.tasks.firstOrNull()?.id)
    }
    var taskMenuExpanded by remember { mutableStateOf(false) }
    var attachmentNote by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<EvidenceRecord?>(null) }

    LaunchedEffect(state.selectedTaskIdForEvidence, state.tasks) {
        val incoming = state.selectedTaskIdForEvidence
        if (incoming != null) {
            selectedTaskId = incoming
            onClearPreselectedTask()
        } else if (selectedTaskId == null && state.tasks.isNotEmpty()) {
            selectedTaskId = state.tasks.first().id
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val targetId = selectedTaskId
            if (targetId == null) {
                onShowMessage("Import or select a task before attaching evidence.")
            } else {
                onAttachEvidence(targetId, uri, attachmentNote)
                attachmentNote = ""
            }
        }
    }

    val tasksById = remember(state.tasks) { state.tasks.associateBy { it.id } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("evidence_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                title = stringResource(R.string.evidence_title),
                subtitle = stringResource(R.string.evidence_subtitle)
            )
        }

        item {
            SafetyNoticeBanner(
                text = "Zero-permission Android Photo Picker copies your chosen screenshot into private app storage for reliable preview. Your original gallery file stays untouched.",
                icon = Icons.Outlined.Security,
                accentColor = MaterialTheme.colorScheme.secondary
            )
        }

        // Attach Screenshot Panel
        item {
            GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Attach New Screenshot",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))

                val selectedTask = state.tasks.firstOrNull { it.id == selectedTaskId }
                ExposedDropdownMenuBox(
                    expanded = taskMenuExpanded,
                    onExpandedChange = { taskMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedTask?.let { "${it.taskCode} • ${it.category.label}" }
                            ?: if (state.tasks.isEmpty()) "No tasks available" else "Select a task",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Associate with Task ID") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = taskMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = taskMenuExpanded,
                        onDismissRequest = { taskMenuExpanded = false }
                    ) {
                        state.tasks.forEach { task ->
                            DropdownMenuItem(
                                text = { Text("${task.taskCode} (${task.status.label})") },
                                onClick = {
                                    selectedTaskId = task.id
                                    taskMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = attachmentNote,
                    onValueChange = { attachmentNote = it },
                    label = { Text("Evidence Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (selectedTaskId == null) {
                            onShowMessage("Create or import a task in Portal first.")
                        } else {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    },
                    enabled = state.tasks.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("evidence_pick_button")
                ) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.evidence_pick))
                }
            }
        }

        if (state.evidence.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Outlined.ImageSearch,
                    title = stringResource(R.string.evidence_empty_title),
                    body = stringResource(R.string.evidence_empty_body)
                )
            }
        } else {
            items(state.evidence, key = { it.id }) { record ->
                EvidenceCard(
                    record = record,
                    linkedTask = tasksById[record.taskId],
                    allTasks = state.tasks,
                    onUpdateStatus = { status -> onUpdateEvidenceStatus(record, status) },
                    onReassignTask = { taskId -> onReassignEvidence(record, taskId) },
                    onDelete = { pendingDelete = record }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    pendingDelete?.let { record ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove Evidence?") },
            text = { Text("Removes the app-private copy of \"${record.originalDisplayName}\". Your original gallery screenshot is unaffected.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEvidence(record)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun EvidenceCard(
    record: EvidenceRecord,
    linkedTask: TaskRecord?,
    allTasks: List<TaskRecord>,
    onUpdateStatus: (EvidenceSubmissionStatus) -> Unit,
    onReassignTask: (Long) -> Unit,
    onDelete: () -> Unit
) {
    val semantic = PrSocialThemeTokens.semantic
    val (color, bg) = when (record.submissionStatus) {
        EvidenceSubmissionStatus.SUBMITTED_MANUALLY -> semantic.success to semantic.successContainer
        EvidenceSubmissionStatus.PENDING_SUBMISSION -> semantic.warning to semantic.warningContainer
        EvidenceSubmissionStatus.REJECTED -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.errorContainer
        EvidenceSubmissionStatus.ATTACHED -> MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.secondaryContainer
    }
    val localFile = remember(record.localFilePath) { File(record.localFilePath) }

    GraphiteCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = linkedTask?.taskCode ?: "Task #${record.taskId}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = record.originalDisplayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusPill(
                label = record.submissionStatus.label.uppercase(),
                contentColor = color,
                containerColor = bg
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("evidence_delete_${record.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }

        if (localFile.exists()) {
            Spacer(modifier = Modifier.height(10.dp))
            AsyncImage(
                model = localFile,
                contentDescription = stringResource(R.string.cd_evidence_preview),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(12.dp))
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "${FormatUtils.formatFileSize(record.fileSizeBytes)} • ${record.mimeType} • ${FormatUtils.formatDateTime(record.createdAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (record.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = record.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EvidenceSubmissionStatus.entries.forEach { st ->
                FilterChip(
                    selected = record.submissionStatus == st,
                    onClick = { if (record.submissionStatus != st) onUpdateStatus(st) },
                    label = { Text(st.label) }
                )
            }
        }

        if (allTasks.size > 1) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Link:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                allTasks.forEach { t ->
                    FilterChip(
                        selected = t.id == record.taskId,
                        onClick = { if (t.id != record.taskId) onReassignTask(t.id) },
                        label = { Text(t.taskCode) }
                    )
                }
            }
        }
    }
}
