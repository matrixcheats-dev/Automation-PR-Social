package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.ActivityEventType
import com.example.data.local.ActivityLog
import com.example.data.local.ActivitySeverity
import com.example.data.local.ApiDiagnosticState
import com.example.data.local.AppSettings
import com.example.data.local.EvidenceRecord
import com.example.data.local.EvidenceSubmissionStatus
import com.example.data.local.InstagramAccount
import com.example.data.local.PrSocialDao
import com.example.data.local.SessionState
import com.example.data.local.TaskCategory
import com.example.data.local.TaskRecord
import com.example.data.local.TaskStatus
import com.example.domain.ValidationResult
import com.example.domain.ValidationUtils
import com.example.ui.components.ActivityChartPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed interface RepoResult<out T> {
    data class Success<T>(val data: T) : RepoResult<T>
    data class Error(val message: String) : RepoResult<Nothing>
}

class WorkspaceRepository(
    private val dao: PrSocialDao,
    private val appContext: Context? = null
) {
    val accounts: Flow<List<InstagramAccount>> = dao.observeAccounts()
    val tasks: Flow<List<TaskRecord>> = dao.observeTasks()
    val evidence: Flow<List<EvidenceRecord>> = dao.observeEvidence()
    val activityLogs: Flow<List<ActivityLog>> = dao.observeActivityLogs()
    val apiLogs: Flow<List<ActivityLog>> = dao.observeLogsByType(ActivityEventType.API)
    val settings: Flow<AppSettings> = dao.observeSettings().map { it ?: AppSettings() }

    suspend fun ensureSettingsInitialized() {
        if (dao.getSettingsOnce() == null) {
            dao.upsertSettings(AppSettings())
        }
    }

    suspend fun getSettings(): AppSettings {
        return dao.getSettingsOnce() ?: AppSettings().also { dao.upsertSettings(it) }
    }

    // ─── Accounts CRUD ────────────────────────────────────────────────────

    suspend fun addAccount(
        rawUsername: String,
        displayName: String,
        accountAgeLabel: String,
        accountLabel: String,
        isPrimary: Boolean,
        notes: String,
        isActive: Boolean
    ): RepoResult<Long> {
        val validUsername = when (val res = ValidationUtils.validateInstagramUsername(rawUsername)) {
            is ValidationResult.Valid -> res.value
            is ValidationResult.Invalid -> return RepoResult.Error(res.message)
        }
        val normalized = ValidationUtils.normalizeUsername(validUsername)
        if (dao.getAccountByNormalizedUsername(normalized) != null) {
            return RepoResult.Error("Account @$validUsername is already registered.")
        }
        val now = System.currentTimeMillis()
        val resolvedDisplay = displayName.trim().ifEmpty { validUsername }
        val account = InstagramAccount(
            username = validUsername,
            normalizedUsername = normalized,
            displayName = resolvedDisplay,
            accountAgeLabel = accountAgeLabel.trim(),
            accountLabel = accountLabel.trim(),
            isPrimary = false,
            notes = notes.trim(),
            isActive = isActive,
            createdAt = now,
            updatedAt = now
        )
        val id = dao.insertAccount(account)
        if (isPrimary) {
            dao.setPrimaryAccountTransaction(id, now)
        }
        logEvent(
            eventType = ActivityEventType.ACCOUNT,
            severity = ActivitySeverity.SUCCESS,
            title = "Registered @$validUsername",
            detail = if (isPrimary) "Set as primary profile." else "Added profile metadata.",
            relatedAccountId = id
        )
        touchLastSync(now)
        return RepoResult.Success(id)
    }

    suspend fun updateAccount(
        account: InstagramAccount,
        rawUsername: String,
        displayName: String,
        accountAgeLabel: String,
        accountLabel: String,
        isPrimary: Boolean,
        notes: String,
        isActive: Boolean
    ): RepoResult<Unit> {
        val validUsername = when (val res = ValidationUtils.validateInstagramUsername(rawUsername)) {
            is ValidationResult.Valid -> res.value
            is ValidationResult.Invalid -> return RepoResult.Error(res.message)
        }
        val normalized = ValidationUtils.normalizeUsername(validUsername)
        val existing = dao.getAccountByNormalizedUsername(normalized)
        if (existing != null && existing.id != account.id) {
            return RepoResult.Error("Another profile already uses @$validUsername.")
        }
        val now = System.currentTimeMillis()
        val updated = account.copy(
            username = validUsername,
            normalizedUsername = normalized,
            displayName = displayName.trim().ifEmpty { validUsername },
            accountAgeLabel = accountAgeLabel.trim(),
            accountLabel = accountLabel.trim(),
            notes = notes.trim(),
            isActive = isActive,
            updatedAt = now
        )
        dao.updateAccount(updated)
        if (isPrimary && !account.isPrimary) {
            dao.setPrimaryAccountTransaction(account.id, now)
        } else if (!isPrimary && account.isPrimary) {
            dao.updateAccount(updated.copy(isPrimary = false))
        }
        logEvent(
            eventType = ActivityEventType.ACCOUNT,
            severity = ActivitySeverity.INFO,
            title = "Updated @$validUsername",
            detail = "Profile metadata updated locally.",
            relatedAccountId = account.id
        )
        touchLastSync(now)
        return RepoResult.Success(Unit)
    }

    suspend fun setPrimaryAccount(accountId: Long): RepoResult<Unit> {
        val account = dao.getAccountById(accountId)
            ?: return RepoResult.Error("Selected account was not found.")
        val now = System.currentTimeMillis()
        dao.setPrimaryAccountTransaction(accountId, now)
        logEvent(
            eventType = ActivityEventType.ACCOUNT,
            severity = ActivitySeverity.INFO,
            title = "Primary account set to @${account.username}",
            detail = "Used as default suggestion when importing tasks.",
            relatedAccountId = accountId
        )
        touchLastSync(now)
        return RepoResult.Success(Unit)
    }

    suspend fun deleteAccount(account: InstagramAccount): RepoResult<Unit> {
        dao.deleteAccount(account)
        logEvent(
            eventType = ActivityEventType.ACCOUNT,
            severity = ActivitySeverity.WARNING,
            title = "Deleted @${account.username}",
            detail = "Assigned tasks kept intact with account unassigned."
        )
        touchLastSync()
        return RepoResult.Success(Unit)
    }

    // ─── Task Queue CRUD ──────────────────────────────────────────────────

    suspend fun importTask(
        rawTaskCode: String,
        category: TaskCategory,
        rawTargetUrl: String,
        description: String,
        requiredComment: String,
        rawSubmissionUrl: String,
        assignedAccountId: Long?,
        userNotes: String,
        sourceLabel: String = "Manual Intake"
    ): RepoResult<Long> {
        val existingTasks = dao.getAllTasksOnce()
        val resolvedCode = if (rawTaskCode.isBlank()) {
            ValidationUtils.generateTaskCode(existingTasks.size)
        } else {
            when (val res = ValidationUtils.validateTaskCode(rawTaskCode)) {
                is ValidationResult.Valid -> res.value
                is ValidationResult.Invalid -> return RepoResult.Error(res.message)
            }
        }
        val validUrl = when (val res = ValidationUtils.validateExternalUrl(rawTargetUrl, "Target URL")) {
            is ValidationResult.Valid -> res.value
            is ValidationResult.Invalid -> return RepoResult.Error(res.message)
        }
        val validSubmissionUrl = when (val res = ValidationUtils.validateOptionalExternalUrl(rawSubmissionUrl, "Submission URL")) {
            is ValidationResult.Valid -> res.value
            is ValidationResult.Invalid -> return RepoResult.Error(res.message)
        }
        if (dao.getTaskByCode(resolvedCode) != null) {
            return RepoResult.Error("Duplicate Task ID: $resolvedCode already exists.")
        }
        val normalizedUrl = ValidationUtils.normalizeUrlForDeduplication(validUrl)
        if (dao.getTaskByNormalizedUrl(normalizedUrl) != null) {
            return RepoResult.Error("Duplicate Target URL: this link is already in the queue.")
        }

        val now = System.currentTimeMillis()
        val record = TaskRecord(
            taskCode = resolvedCode,
            category = category,
            targetUrl = validUrl,
            normalizedTargetUrl = normalizedUrl,
            description = description.trim().ifEmpty { "${category.label} task awaiting manual review." },
            requiredComment = requiredComment.trim(),
            submissionUrl = validSubmissionUrl,
            assignedAccountId = assignedAccountId,
            status = TaskStatus.IMPORTED,
            userNotes = userNotes.trim(),
            createdAt = now,
            updatedAt = now
        )
        val id = dao.insertTask(record)
        logEvent(
            eventType = ActivityEventType.TASK,
            severity = ActivitySeverity.SUCCESS,
            title = "Imported $resolvedCode (${category.label})",
            detail = "Source: $sourceLabel",
            relatedTaskId = id,
            relatedAccountId = assignedAccountId
        )
        touchLastSync(now)
        return RepoResult.Success(id)
    }

    suspend fun updateTaskStatus(
        taskId: Long,
        newStatus: TaskStatus,
        note: String? = null
    ): RepoResult<Unit> {
        val task = dao.getTaskById(taskId) ?: return RepoResult.Error("Task record not found.")
        val now = System.currentTimeMillis()
        val updated = task.copy(
            status = newStatus,
            userNotes = if (note != null) note else task.userNotes,
            updatedAt = now,
            completedAt = if (newStatus == TaskStatus.COMPLETED) now else task.completedAt
        )
        dao.updateTask(updated)
        val severity = when (newStatus) {
            TaskStatus.COMPLETED -> ActivitySeverity.SUCCESS
            TaskStatus.REJECTED, TaskStatus.CANCELLED -> ActivitySeverity.WARNING
            else -> ActivitySeverity.INFO
        }
        logEvent(
            eventType = ActivityEventType.TASK,
            severity = severity,
            title = "${task.taskCode} -> ${newStatus.label}",
            detail = "Updated manually from ${task.status.label}.",
            relatedTaskId = task.id,
            relatedAccountId = task.assignedAccountId
        )
        touchLastSync(now)
        return RepoResult.Success(Unit)
    }

    suspend fun updateTaskDetails(
        taskId: Long,
        category: TaskCategory,
        rawTargetUrl: String,
        description: String,
        requiredComment: String,
        rawSubmissionUrl: String,
        assignedAccountId: Long?,
        userNotes: String
    ): RepoResult<Unit> {
        val task = dao.getTaskById(taskId) ?: return RepoResult.Error("Task record not found.")
        val validUrl = when (val res = ValidationUtils.validateExternalUrl(rawTargetUrl, "Target URL")) {
            is ValidationResult.Valid -> res.value
            is ValidationResult.Invalid -> return RepoResult.Error(res.message)
        }
        val validSubmission = when (val res = ValidationUtils.validateOptionalExternalUrl(rawSubmissionUrl, "Submission URL")) {
            is ValidationResult.Valid -> res.value
            is ValidationResult.Invalid -> return RepoResult.Error(res.message)
        }
        val normalizedUrl = ValidationUtils.normalizeUrlForDeduplication(validUrl)
        val existingByUrl = dao.getTaskByNormalizedUrl(normalizedUrl)
        if (existingByUrl != null && existingByUrl.id != taskId) {
            return RepoResult.Error("Another task already tracks this Target URL.")
        }
        val now = System.currentTimeMillis()
        dao.updateTask(
            task.copy(
                category = category,
                targetUrl = validUrl,
                normalizedTargetUrl = normalizedUrl,
                description = description.trim().ifEmpty { task.description },
                requiredComment = requiredComment.trim(),
                submissionUrl = validSubmission,
                assignedAccountId = assignedAccountId,
                userNotes = userNotes.trim(),
                updatedAt = now
            )
        )
        logEvent(
            eventType = ActivityEventType.TASK,
            severity = ActivitySeverity.INFO,
            title = "Edited ${task.taskCode}",
            detail = "Manual details updated.",
            relatedTaskId = task.id,
            relatedAccountId = assignedAccountId
        )
        touchLastSync(now)
        return RepoResult.Success(Unit)
    }

    suspend fun deleteTask(task: TaskRecord): RepoResult<Unit> {
        dao.deleteTask(task)
        logEvent(
            eventType = ActivityEventType.TASK,
            severity = ActivitySeverity.WARNING,
            title = "Deleted ${task.taskCode}",
            detail = "Removed task record and linked evidence entries."
        )
        touchLastSync()
        return RepoResult.Success(Unit)
    }

    // ─── Evidence Management ──────────────────────────────────────────────

    /**
     * Copies a user-selected screenshot URI from Android Photo Picker into app-private storage
     * without altering the original gallery file. Works with zero storage permissions.
     */
    suspend fun attachEvidenceFromUri(
        taskId: Long,
        uri: Uri,
        notes: String = ""
    ): RepoResult<Long> = withContext(Dispatchers.IO) {
        val context = appContext ?: return@withContext RepoResult.Error("Application context unavailable.")
        val task = dao.getTaskById(taskId) ?: return@withContext RepoResult.Error("Select a valid task first.")

        runCatching {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "image/jpeg"
            if (!mimeType.startsWith("image/")) {
                return@withContext RepoResult.Error("Only image screenshots can be attached as evidence.")
            }

            var displayName = "evidence_${System.currentTimeMillis()}.jpg"
            var fileSize = 0L
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        displayName = cursor.getString(nameIdx)
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        fileSize = cursor.getLong(sizeIdx)
                    }
                }
            }

            val ext = when {
                mimeType.contains("png") -> "png"
                mimeType.contains("webp") -> "webp"
                else -> "jpg"
            }
            val evidenceDir = File(context.filesDir, "evidence").apply { mkdirs() }
            val destFile = File(evidenceDir, "ev_${UUID.randomUUID()}.$ext")

            resolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext RepoResult.Error("Unable to read the selected screenshot.")

            val finalSize = if (fileSize > 0L) fileSize else destFile.length()
            val now = System.currentTimeMillis()
            val evidenceId = dao.insertEvidence(
                EvidenceRecord(
                    taskId = taskId,
                    localFilePath = destFile.absolutePath,
                    originalDisplayName = displayName,
                    mimeType = mimeType,
                    fileSizeBytes = finalSize,
                    submissionStatus = EvidenceSubmissionStatus.ATTACHED,
                    notes = notes.trim(),
                    createdAt = now
                )
            )
            if (task.status == TaskStatus.IMPORTED ||
                task.status == TaskStatus.READY_FOR_REVIEW ||
                task.status == TaskStatus.OPENED ||
                task.status == TaskStatus.AWAITING_MANUAL_CONFIRMATION
            ) {
                dao.updateTask(task.copy(status = TaskStatus.EVIDENCE_ATTACHED, updatedAt = now))
            }
            logEvent(
                eventType = ActivityEventType.EVIDENCE,
                severity = ActivitySeverity.SUCCESS,
                title = "Evidence attached to ${task.taskCode}",
                detail = "Original file preserved: $displayName",
                relatedTaskId = taskId,
                relatedAccountId = task.assignedAccountId
            )
            touchLastSync(now)
            RepoResult.Success(evidenceId)
        }.getOrElse { error ->
            RepoResult.Error(error.message ?: "Failed to attach screenshot evidence.")
        }
    }

    suspend fun insertEvidenceDirect(record: EvidenceRecord): Long {
        return dao.insertEvidence(record)
    }

    suspend fun updateEvidenceStatus(
        evidence: EvidenceRecord,
        status: EvidenceSubmissionStatus
    ): RepoResult<Unit> {
        dao.updateEvidence(evidence.copy(submissionStatus = status))
        val task = dao.getTaskById(evidence.taskId)
        logEvent(
            eventType = ActivityEventType.EVIDENCE,
            severity = ActivitySeverity.INFO,
            title = "Evidence marked ${status.label}",
            detail = task?.taskCode ?: evidence.originalDisplayName,
            relatedTaskId = evidence.taskId
        )
        touchLastSync()
        return RepoResult.Success(Unit)
    }

    suspend fun reassignEvidenceTask(
        evidence: EvidenceRecord,
        newTaskId: Long
    ): RepoResult<Unit> {
        val targetTask = dao.getTaskById(newTaskId)
            ?: return RepoResult.Error("Target task not found.")
        dao.updateEvidence(evidence.copy(taskId = newTaskId))
        logEvent(
            eventType = ActivityEventType.EVIDENCE,
            severity = ActivitySeverity.INFO,
            title = "Evidence linked to ${targetTask.taskCode}",
            detail = evidence.originalDisplayName,
            relatedTaskId = newTaskId
        )
        return RepoResult.Success(Unit)
    }

    suspend fun deleteEvidence(evidence: EvidenceRecord): RepoResult<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(evidence.localFilePath)
            if (file.exists() && appContext != null) {
                val evidenceRoot = File(appContext.filesDir, "evidence").canonicalPath
                if (file.canonicalPath.startsWith(evidenceRoot + File.separator)) {
                    file.delete()
                }
            }
        }
        dao.deleteEvidence(evidence)
        logEvent(
            eventType = ActivityEventType.EVIDENCE,
            severity = ActivitySeverity.WARNING,
            title = "Removed evidence attachment",
            detail = evidence.originalDisplayName,
            relatedTaskId = evidence.taskId
        )
        touchLastSync()
        RepoResult.Success(Unit)
    }

    // ─── Run Monitor Session State ────────────────────────────────────────

    suspend fun startSession(taskId: Long?, accountId: Long?) {
        val now = System.currentTimeMillis()
        val current = getSettings()
        dao.upsertSettings(
            current.copy(
                activeSessionState = SessionState.RUNNING,
                activeSessionTaskId = taskId,
                activeSessionAccountId = accountId,
                activeSessionStartMs = now,
                activeSessionAccumulatedMs = 0L,
                activeSessionLastResumeMs = now
            )
        )
        logEvent(
            eventType = ActivityEventType.SESSION,
            severity = ActivitySeverity.INFO,
            title = "Workflow session started",
            detail = "Manual monitoring session active (app workflow only).",
            relatedTaskId = taskId,
            relatedAccountId = accountId
        )
    }

    suspend fun pauseSession() {
        val now = System.currentTimeMillis()
        val current = getSettings()
        if (current.activeSessionState != SessionState.RUNNING) return
        val delta = current.activeSessionLastResumeMs?.let { (now - it).coerceAtLeast(0L) } ?: 0L
        dao.upsertSettings(
            current.copy(
                activeSessionState = SessionState.PAUSED,
                activeSessionAccumulatedMs = current.activeSessionAccumulatedMs + delta,
                activeSessionLastResumeMs = null
            )
        )
        logEvent(
            eventType = ActivityEventType.SESSION,
            severity = ActivitySeverity.INFO,
            title = "Workflow session paused",
            detail = "Timer paused cleanly.",
            relatedTaskId = current.activeSessionTaskId,
            relatedAccountId = current.activeSessionAccountId
        )
    }

    suspend fun resumeSession() {
        val now = System.currentTimeMillis()
        val current = getSettings()
        if (current.activeSessionState != SessionState.PAUSED) return
        dao.upsertSettings(
            current.copy(
                activeSessionState = SessionState.RUNNING,
                activeSessionLastResumeMs = now
            )
        )
        logEvent(
            eventType = ActivityEventType.SESSION,
            severity = ActivitySeverity.INFO,
            title = "Workflow session resumed",
            detail = "Manual tracking continued.",
            relatedTaskId = current.activeSessionTaskId,
            relatedAccountId = current.activeSessionAccountId
        )
    }

    suspend fun endSession() {
        val now = System.currentTimeMillis()
        val current = getSettings()
        val finalElapsed = if (current.activeSessionState == SessionState.RUNNING) {
            current.activeSessionAccumulatedMs +
                (current.activeSessionLastResumeMs?.let { (now - it).coerceAtLeast(0L) } ?: 0L)
        } else {
            current.activeSessionAccumulatedMs
        }
        dao.upsertSettings(
            current.copy(
                activeSessionState = SessionState.IDLE,
                activeSessionStartMs = null,
                activeSessionAccumulatedMs = 0L,
                activeSessionLastResumeMs = null
            )
        )
        val seconds = (finalElapsed / 1000L)
        logEvent(
            eventType = ActivityEventType.SESSION,
            severity = ActivitySeverity.SUCCESS,
            title = "Workflow session ended",
            detail = "Recorded duration: ${seconds / 60}m ${seconds % 60}s.",
            relatedTaskId = current.activeSessionTaskId,
            relatedAccountId = current.activeSessionAccountId
        )
    }

    // ─── API & Settings ───────────────────────────────────────────────────

    suspend fun updateThemeMode(themeModeName: String) {
        val current = getSettings()
        dao.upsertSettings(current.copy(themeModeName = themeModeName))
    }

    suspend fun updateNotificationPref(enabled: Boolean) {
        val current = getSettings()
        dao.upsertSettings(current.copy(notificationsEnabled = enabled))
    }

    suspend fun updateConfirmPref(enabled: Boolean) {
        val current = getSettings()
        dao.upsertSettings(current.copy(confirmBeforeStatusChange = enabled))
    }

    suspend fun updateBackendProxyUrl(rawUrl: String): RepoResult<String> {
        val valid = when (val res = ValidationUtils.validateSecureProxyUrl(rawUrl)) {
            is ValidationResult.Valid -> res.value
            is ValidationResult.Invalid -> return RepoResult.Error(res.message)
        }
        val current = getSettings()
        val status = if (valid.isBlank()) ApiDiagnosticState.NOT_CONFIGURED else current.lastApiStatus
        val message = if (valid.isBlank()) {
            "No secure backend proxy configured. Partner API key must remain server-side."
        } else {
            "HTTPS backend proxy saved. Run Test Connection to verify balance diagnostic."
        }
        dao.upsertSettings(
            current.copy(
                optionalBackendProxyUrl = valid,
                lastApiStatus = status,
                lastApiStatusMessage = message,
                lastApiBalanceDisplay = if (valid.isBlank()) "" else current.lastApiBalanceDisplay
            )
        )
        logEvent(
            eventType = ActivityEventType.API,
            severity = ActivitySeverity.INFO,
            title = if (valid.isBlank()) "Cleared backend proxy URL" else "Updated backend proxy URL",
            detail = if (valid.isBlank()) "Connector disabled." else ValidationUtils.maskUrlForDisplay(valid)
        )
        return RepoResult.Success(valid)
    }

    suspend fun recordApiDiagnosticResult(
        state: ApiDiagnosticState,
        message: String,
        balanceDisplay: String = ""
    ) {
        val now = System.currentTimeMillis()
        val current = getSettings()
        dao.upsertSettings(
            current.copy(
                lastApiCheckTimestamp = now,
                lastApiStatus = state,
                lastApiStatusMessage = message,
                lastApiBalanceDisplay = balanceDisplay
            )
        )
        val severity = when (state) {
            ApiDiagnosticState.CONNECTED -> ActivitySeverity.SUCCESS
            ApiDiagnosticState.OFFLINE, ApiDiagnosticState.NOT_CONFIGURED -> ActivitySeverity.WARNING
            ApiDiagnosticState.ERROR -> ActivitySeverity.ERROR
        }
        logEvent(
            eventType = ActivityEventType.API,
            severity = severity,
            title = "API diagnostic: ${state.label}",
            detail = message
        )
    }

    suspend fun logEvent(
        eventType: ActivityEventType,
        severity: ActivitySeverity,
        title: String,
        detail: String = "",
        relatedTaskId: Long? = null,
        relatedAccountId: Long? = null
    ) {
        dao.insertLog(
            ActivityLog(
                eventType = eventType,
                severity = severity,
                title = title,
                detail = detail,
                relatedTaskId = relatedTaskId,
                relatedAccountId = relatedAccountId,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    suspend fun touchLastSync(timestamp: Long = System.currentTimeMillis()) {
        val current = getSettings()
        dao.upsertSettings(current.copy(lastSyncTimestamp = timestamp))
    }

    // ─── Export & Database Maintenance ────────────────────────────────────

    suspend fun exportJsonSnapshot(): String = withContext(Dispatchers.IO) {
        val allAccounts = dao.getAllAccountsOnce()
        val allTasks = dao.getAllTasksOnce()
        val allEvidence = dao.getAllEvidenceOnce()
        val allLogs = dao.getAllLogsOnce()

        val root = JSONObject().apply {
            put("app", "PR.SOCIAL Task Assistant")
            put("exportedAt", System.currentTimeMillis())
            put("accounts", JSONArray().apply {
                allAccounts.forEach { acc ->
                    put(JSONObject().apply {
                        put("id", acc.id)
                        put("username", acc.username)
                        put("displayName", acc.displayName)
                        put("accountAgeLabel", acc.accountAgeLabel)
                        put("accountLabel", acc.accountLabel)
                        put("isPrimary", acc.isPrimary)
                        put("isActive", acc.isActive)
                        put("notes", acc.notes)
                        put("createdAt", acc.createdAt)
                    })
                }
            })
            put("tasks", JSONArray().apply {
                allTasks.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("taskCode", t.taskCode)
                        put("category", t.category.name)
                        put("targetUrl", t.targetUrl)
                        put("description", t.description)
                        put("requiredComment", t.requiredComment)
                        put("submissionUrl", t.submissionUrl)
                        put("assignedAccountId", t.assignedAccountId)
                        put("status", t.status.name)
                        put("userNotes", t.userNotes)
                        put("createdAt", t.createdAt)
                        put("updatedAt", t.updatedAt)
                        put("completedAt", t.completedAt)
                    })
                }
            })
            put("evidence", JSONArray().apply {
                allEvidence.forEach { ev ->
                    put(JSONObject().apply {
                        put("id", ev.id)
                        put("taskId", ev.taskId)
                        put("originalDisplayName", ev.originalDisplayName)
                        put("mimeType", ev.mimeType)
                        put("fileSizeBytes", ev.fileSizeBytes)
                        put("submissionStatus", ev.submissionStatus.name)
                        put("createdAt", ev.createdAt)
                    })
                }
            })
            put("activityLogs", JSONArray().apply {
                allLogs.forEach { log ->
                    put(JSONObject().apply {
                        put("eventType", log.eventType.name)
                        put("severity", log.severity.name)
                        put("title", log.title)
                        put("detail", log.detail)
                        put("timestamp", log.timestamp)
                    })
                }
            })
        }
        root.toString(2)
    }

    suspend fun exportTasksCsv(): String = withContext(Dispatchers.IO) {
        val allTasks = dao.getAllTasksOnce()
        val accountsById = dao.getAllAccountsOnce().associateBy { it.id }
        val sb = StringBuilder()
        sb.appendLine("TaskID,Category,Status,Account,TargetURL,SubmissionURL,Description,Notes,CreatedAt")
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        allTasks.forEach { task ->
            val accountName = task.assignedAccountId?.let { accountsById[it]?.username }?.let { "@$it" } ?: ""
            sb.appendLine(
                listOf(
                    task.taskCode,
                    task.category.label,
                    task.status.label,
                    accountName,
                    task.targetUrl,
                    task.submissionUrl,
                    task.description,
                    task.userNotes,
                    dateFmt.format(Date(task.createdAt))
                ).joinToString(",") { ValidationUtils.safeCsvCell(it) }
            )
        }
        sb.toString()
    }

    suspend fun clearActivityLogs() {
        dao.clearAllLogs()
        logEvent(ActivityEventType.SYSTEM, ActivitySeverity.INFO, "Activity log history cleared")
    }

    suspend fun clearAllLocalData() = withContext(Dispatchers.IO) {
        appContext?.let { ctx ->
            val evidenceDir = File(ctx.filesDir, "evidence")
            if (evidenceDir.exists()) {
                evidenceDir.deleteRecursively()
            }
        }
        dao.clearAllEvidence()
        dao.clearAllTasks()
        dao.clearAllAccounts()
        dao.clearAllLogs()
        val current = getSettings()
        dao.upsertSettings(
            current.copy(
                activeSessionState = SessionState.IDLE,
                activeSessionTaskId = null,
                activeSessionAccountId = null,
                activeSessionStartMs = null,
                activeSessionAccumulatedMs = 0L,
                activeSessionLastResumeMs = null,
                lastSyncTimestamp = System.currentTimeMillis()
            )
        )
    }

    companion object {
        fun computeDailyActivity(logs: List<ActivityLog>, nowMs: Long = System.currentTimeMillis()): List<ActivityChartPoint> {
            val dayFmt = SimpleDateFormat("EEE", Locale.US)
            val cal = Calendar.getInstance().apply {
                timeInMillis = nowMs
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startOfToday = cal.timeInMillis
            val dayMs = 24L * 60L * 60L * 1000L
            return (6 downTo 0).map { daysAgo ->
                val bucketStart = startOfToday - (daysAgo * dayMs)
                val bucketEnd = bucketStart + dayMs
                val count = logs.count { it.timestamp in bucketStart until bucketEnd }
                ActivityChartPoint(
                    label = dayFmt.format(Date(bucketStart)),
                    count = count
                )
            }
        }

        fun computeWeeklyActivity(logs: List<ActivityLog>, nowMs: Long = System.currentTimeMillis()): List<ActivityChartPoint> {
            val weekMs = 7L * 24L * 60L * 60L * 1000L
            return (3 downTo 0).map { weeksAgo ->
                val bucketEnd = nowMs - (weeksAgo * weekMs)
                val bucketStart = bucketEnd - weekMs
                val count = logs.count { it.timestamp in bucketStart..bucketEnd }
                val label = when (weeksAgo) {
                    0 -> "This Wk"
                    1 -> "1w Ago"
                    2 -> "2w Ago"
                    else -> "3w Ago"
                }
                ActivityChartPoint(label = label, count = count)
            }
        }
    }
}
