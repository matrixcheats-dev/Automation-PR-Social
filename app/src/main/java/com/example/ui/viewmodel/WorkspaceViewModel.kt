package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ActivityEventType
import com.example.data.local.ActivityLog
import com.example.data.local.ActivitySeverity
import com.example.data.local.ApiDiagnosticState
import com.example.data.local.AppSettings
import com.example.data.local.EvidenceRecord
import com.example.data.local.EvidenceSubmissionStatus
import com.example.data.local.InstagramAccount
import com.example.data.local.SessionState
import com.example.data.local.TaskCategory
import com.example.data.local.TaskRecord
import com.example.data.local.TaskStatus
import com.example.data.remote.DiagnosticResponse
import com.example.data.remote.PartnerApiDiagnosticClient
import com.example.data.repository.RepoResult
import com.example.data.repository.WorkspaceRepository
import com.example.domain.ValidationUtils
import com.example.ui.components.ActivityChartPoint
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class DashboardTelemetry(
    val totalProfiles: Int = 0,
    val activeProfiles: Int = 0,
    val primaryAccount: InstagramAccount? = null,
    val pendingTasks: Int = 0,
    val awaitingManualAction: Int = 0,
    val evidenceAwaitingSubmission: Int = 0,
    val completedManually: Int = 0,
    val dailyActivity: List<ActivityChartPoint> = emptyList(),
    val weeklyActivity: List<ActivityChartPoint> = emptyList()
)

data class WorkspaceUiState(
    val isLoading: Boolean = true,
    val accounts: List<InstagramAccount> = emptyList(),
    val tasks: List<TaskRecord> = emptyList(),
    val evidence: List<EvidenceRecord> = emptyList(),
    val activityLogs: List<ActivityLog> = emptyList(),
    val apiLogs: List<ActivityLog> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val telemetry: DashboardTelemetry = DashboardTelemetry(),
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val isTestingApi: Boolean = false,
    val liveSessionElapsedMs: Long = 0L,
    val selectedTaskIdForEvidence: Long? = null,
    val pendingSharedUrl: String? = null
)

private data class BaseWorkspaceData(
    val accounts: List<InstagramAccount>,
    val tasks: List<TaskRecord>,
    val evidence: List<EvidenceRecord>,
    val activityLogs: List<ActivityLog>,
    val settings: AppSettings
)

class WorkspaceViewModel(
    private val repository: WorkspaceRepository,
    private val apiClient: PartnerApiDiagnosticClient
) : ViewModel() {

    private val _isTestingApi = MutableStateFlow(false)
    private val _pendingSharedUrl = MutableStateFlow<String?>(null)
    private val _selectedTaskIdForEvidence = MutableStateFlow<Long?>(null)
    private val _tickerNowMs = MutableStateFlow(System.currentTimeMillis())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages = _messages.asSharedFlow()

    private val baseData = combine(
        repository.accounts,
        repository.tasks,
        repository.evidence,
        repository.activityLogs,
        repository.settings
    ) { accounts, tasks, evidence, logs, settings ->
        BaseWorkspaceData(accounts, tasks, evidence, logs, settings)
    }

    val uiState: StateFlow<WorkspaceUiState> = combine(
        baseData,
        _isTestingApi,
        _pendingSharedUrl,
        _selectedTaskIdForEvidence,
        _tickerNowMs
    ) { base, isTestingApi, sharedUrl, evidenceTaskId, nowMs ->
        val pendingCount = base.tasks.count { !it.status.isTerminal }
        val awaitingActionCount = base.tasks.count {
            it.status == TaskStatus.IMPORTED ||
                it.status == TaskStatus.READY_FOR_REVIEW ||
                it.status == TaskStatus.OPENED ||
                it.status == TaskStatus.AWAITING_MANUAL_CONFIRMATION
        }
        val evidenceAwaitingCount = base.evidence.count {
            it.submissionStatus == EvidenceSubmissionStatus.ATTACHED ||
                it.submissionStatus == EvidenceSubmissionStatus.PENDING_SUBMISSION
        }
        val completedCount = base.tasks.count { it.status == TaskStatus.COMPLETED }
        val primary = base.accounts.firstOrNull { it.isPrimary } ?: base.accounts.firstOrNull()
        val theme = runCatching { AppThemeMode.valueOf(base.settings.themeModeName) }
            .getOrDefault(AppThemeMode.DARK)

        val liveElapsed = when (base.settings.activeSessionState) {
            SessionState.RUNNING -> {
                val runningDelta = base.settings.activeSessionLastResumeMs
                    ?.let { (nowMs - it).coerceAtLeast(0L) } ?: 0L
                base.settings.activeSessionAccumulatedMs + runningDelta
            }
            SessionState.PAUSED -> base.settings.activeSessionAccumulatedMs
            SessionState.IDLE -> 0L
        }

        WorkspaceUiState(
            isLoading = false,
            accounts = base.accounts,
            tasks = base.tasks,
            evidence = base.evidence,
            activityLogs = base.activityLogs,
            apiLogs = base.activityLogs.filter { it.eventType == ActivityEventType.API },
            settings = base.settings,
            telemetry = DashboardTelemetry(
                totalProfiles = base.accounts.size,
                activeProfiles = base.accounts.count { it.isActive },
                primaryAccount = primary,
                pendingTasks = pendingCount,
                awaitingManualAction = awaitingActionCount,
                evidenceAwaitingSubmission = evidenceAwaitingCount,
                completedManually = completedCount,
                dailyActivity = WorkspaceRepository.computeDailyActivity(base.activityLogs, nowMs),
                weeklyActivity = WorkspaceRepository.computeWeeklyActivity(base.activityLogs, nowMs)
            ),
            themeMode = theme,
            isTestingApi = isTestingApi,
            liveSessionElapsedMs = liveElapsed,
            selectedTaskIdForEvidence = evidenceTaskId,
            pendingSharedUrl = sharedUrl
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WorkspaceUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSettingsInitialized()
        }
        viewModelScope.launch {
            while (isActive) {
                if (uiState.value.settings.activeSessionState == SessionState.RUNNING) {
                    _tickerNowMs.value = System.currentTimeMillis()
                }
                delay(1_000L)
            }
        }
    }

    // ─── Shared Intent Handling ───────────────────────────────────────────

    fun onSharedTextReceived(sharedText: String?) {
        val url = ValidationUtils.extractFirstHttpUrl(sharedText)
        if (!url.isNullOrBlank()) {
            _pendingSharedUrl.value = url
            emitMessage("Shared link ready in PR.SOCIAL Portal.")
        }
    }

    fun consumeSharedUrl() {
        _pendingSharedUrl.value = null
    }

    fun prepareEvidenceAttachmentForTask(taskId: Long?) {
        _selectedTaskIdForEvidence.value = taskId
    }

    // ─── Accounts ─────────────────────────────────────────────────────────

    fun addAccount(
        username: String,
        displayName: String,
        accountAgeLabel: String,
        accountLabel: String,
        isPrimary: Boolean,
        notes: String,
        isActive: Boolean,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            when (val res = repository.addAccount(
                username, displayName, accountAgeLabel, accountLabel, isPrimary, notes, isActive
            )) {
                is RepoResult.Success -> {
                    emitMessage("Account registered locally.")
                    onResult(null)
                }
                is RepoResult.Error -> onResult(res.message)
            }
        }
    }

    fun updateAccount(
        account: InstagramAccount,
        username: String,
        displayName: String,
        accountAgeLabel: String,
        accountLabel: String,
        isPrimary: Boolean,
        notes: String,
        isActive: Boolean,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            when (val res = repository.updateAccount(
                account, username, displayName, accountAgeLabel, accountLabel, isPrimary, notes, isActive
            )) {
                is RepoResult.Success -> {
                    emitMessage("Account updated.")
                    onResult(null)
                }
                is RepoResult.Error -> onResult(res.message)
            }
        }
    }

    fun setPrimaryAccount(accountId: Long) {
        viewModelScope.launch {
            when (val res = repository.setPrimaryAccount(accountId)) {
                is RepoResult.Success -> emitMessage("Primary account updated.")
                is RepoResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun deleteAccount(account: InstagramAccount) {
        viewModelScope.launch {
            when (val res = repository.deleteAccount(account)) {
                is RepoResult.Success -> emitMessage("Removed @${account.username}.")
                is RepoResult.Error -> emitMessage(res.message)
            }
        }
    }

    // ─── Task Queue ───────────────────────────────────────────────────────

    fun importTask(
        taskCode: String,
        category: TaskCategory,
        targetUrl: String,
        description: String,
        requiredComment: String,
        submissionUrl: String,
        assignedAccountId: Long?,
        userNotes: String,
        sourceLabel: String = "Manual Intake",
        onResult: (String?, Long?) -> Unit
    ) {
        viewModelScope.launch {
            when (val res = repository.importTask(
                rawTaskCode = taskCode,
                category = category,
                rawTargetUrl = targetUrl,
                description = description,
                requiredComment = requiredComment,
                rawSubmissionUrl = submissionUrl,
                assignedAccountId = assignedAccountId,
                userNotes = userNotes,
                sourceLabel = sourceLabel
            )) {
                is RepoResult.Success -> {
                    _pendingSharedUrl.value = null
                    emitMessage("Task saved to local queue.")
                    onResult(null, res.data)
                }
                is RepoResult.Error -> onResult(res.message, null)
            }
        }
    }

    fun updateTaskStatus(taskId: Long, status: TaskStatus) {
        viewModelScope.launch {
            when (val res = repository.updateTaskStatus(taskId, status)) {
                is RepoResult.Success -> emitMessage("Task marked ${status.label}.")
                is RepoResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun updateTaskDetails(
        taskId: Long,
        category: TaskCategory,
        targetUrl: String,
        description: String,
        requiredComment: String,
        submissionUrl: String,
        assignedAccountId: Long?,
        userNotes: String,
        onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            when (val res = repository.updateTaskDetails(
                taskId, category, targetUrl, description, requiredComment,
                submissionUrl, assignedAccountId, userNotes
            )) {
                is RepoResult.Success -> {
                    emitMessage("Task details updated.")
                    onResult(null)
                }
                is RepoResult.Error -> onResult(res.message)
            }
        }
    }

    fun deleteTask(task: TaskRecord) {
        viewModelScope.launch {
            when (val res = repository.deleteTask(task)) {
                is RepoResult.Success -> emitMessage("Deleted ${task.taskCode}.")
                is RepoResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun logPortalOpened() {
        viewModelScope.launch {
            repository.logEvent(
                eventType = ActivityEventType.PORTAL,
                severity = ActivitySeverity.INFO,
                title = "Opened PR.SOCIAL in Custom Tabs",
                detail = "Manual browser session handed off safely."
            )
            repository.touchLastSync()
        }
    }

    fun logDashboardRefresh() {
        viewModelScope.launch {
            repository.touchLastSync()
            _tickerNowMs.value = System.currentTimeMillis()
            emitMessage("Telemetry refreshed from local database.")
        }
    }

    // ─── Evidence Vault ───────────────────────────────────────────────────

    fun attachEvidence(taskId: Long, uri: Uri, notes: String = "") {
        viewModelScope.launch {
            when (val res = repository.attachEvidenceFromUri(taskId, uri, notes)) {
                is RepoResult.Success -> emitMessage("Screenshot copied safely; original preserved.")
                is RepoResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun updateEvidenceStatus(record: EvidenceRecord, status: EvidenceSubmissionStatus) {
        viewModelScope.launch {
            when (val res = repository.updateEvidenceStatus(record, status)) {
                is RepoResult.Success -> emitMessage("Evidence marked ${status.label}.")
                is RepoResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun reassignEvidence(record: EvidenceRecord, newTaskId: Long) {
        viewModelScope.launch {
            when (val res = repository.reassignEvidenceTask(record, newTaskId)) {
                is RepoResult.Success -> emitMessage("Evidence linked to task.")
                is RepoResult.Error -> emitMessage(res.message)
            }
        }
    }

    fun deleteEvidence(record: EvidenceRecord) {
        viewModelScope.launch {
            when (val res = repository.deleteEvidence(record)) {
                is RepoResult.Success -> emitMessage("Attachment removed.")
                is RepoResult.Error -> emitMessage(res.message)
            }
        }
    }

    // ─── Run Monitor ──────────────────────────────────────────────────────

    fun startSession(taskId: Long?, accountId: Long?) {
        viewModelScope.launch {
            _tickerNowMs.value = System.currentTimeMillis()
            repository.startSession(taskId, accountId)
            emitMessage("Workflow session started.")
        }
    }

    fun pauseSession() {
        viewModelScope.launch {
            repository.pauseSession()
            emitMessage("Session paused.")
        }
    }

    fun resumeSession() {
        viewModelScope.launch {
            _tickerNowMs.value = System.currentTimeMillis()
            repository.resumeSession()
            emitMessage("Session resumed.")
        }
    }

    fun endSession() {
        viewModelScope.launch {
            repository.endSession()
            emitMessage("Session ended and logged.")
        }
    }

    // ─── API & Security ───────────────────────────────────────────────────

    fun saveBackendProxyUrl(url: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            when (val res = repository.updateBackendProxyUrl(url)) {
                is RepoResult.Success -> {
                    emitMessage(if (res.data.isBlank()) "Backend proxy cleared." else "HTTPS proxy endpoint saved.")
                    onResult(null)
                }
                is RepoResult.Error -> onResult(res.message)
            }
        }
    }

    fun testPartnerApiConnection() {
        if (_isTestingApi.value) return
        viewModelScope.launch {
            _isTestingApi.value = true
            val proxyUrl = uiState.value.settings.optionalBackendProxyUrl
            val response = apiClient.testBalanceConnection(proxyUrl)
            when (response) {
                is DiagnosticResponse.NotConfigured -> {
                    repository.recordApiDiagnosticResult(ApiDiagnosticState.NOT_CONFIGURED, response.message)
                    emitMessage("Backend proxy not configured.")
                }
                is DiagnosticResponse.Offline -> {
                    repository.recordApiDiagnosticResult(ApiDiagnosticState.OFFLINE, response.message)
                    emitMessage(response.message)
                }
                is DiagnosticResponse.Connected -> {
                    repository.recordApiDiagnosticResult(
                        ApiDiagnosticState.CONNECTED,
                        response.message,
                        response.balanceDisplay
                    )
                    emitMessage("Connection check succeeded.")
                }
                is DiagnosticResponse.Error -> {
                    repository.recordApiDiagnosticResult(ApiDiagnosticState.ERROR, response.message)
                    emitMessage(response.message)
                }
            }
            _isTestingApi.value = false
        }
    }

    // ─── Settings & Export ────────────────────────────────────────────────

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.updateThemeMode(mode.name)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateNotificationPref(enabled)
        }
    }

    fun setConfirmBeforeStatusChange(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateConfirmPref(enabled)
        }
    }

    suspend fun buildJsonExport(): String = repository.exportJsonSnapshot()

    suspend fun buildCsvExport(): String = repository.exportTasksCsv()

    fun clearLogs() {
        viewModelScope.launch {
            repository.clearActivityLogs()
            emitMessage("Activity logs cleared.")
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.clearAllLocalData()
            emitMessage("All local database records cleared.")
        }
    }

    fun emitMessage(text: String) {
        viewModelScope.launch {
            _messages.emit(text)
        }
    }

    class Factory(
        private val repository: WorkspaceRepository,
        private val apiClient: PartnerApiDiagnosticClient
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WorkspaceViewModel(repository, apiClient) as T
        }
    }
}
