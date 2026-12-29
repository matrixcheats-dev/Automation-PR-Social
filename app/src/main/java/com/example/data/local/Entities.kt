package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter

enum class TaskCategory(val label: String) {
    LIKE("Like"),
    FOLLOW("Follow"),
    COMMENT("Comment"),
    OTHER("Other")
}

enum class TaskStatus(val label: String, val isTerminal: Boolean = false) {
    IMPORTED("Imported"),
    READY_FOR_REVIEW("Ready for review"),
    OPENED("Opened"),
    AWAITING_MANUAL_CONFIRMATION("Awaiting confirmation"),
    EVIDENCE_ATTACHED("Evidence attached"),
    SUBMITTED_MANUALLY("Submitted manually"),
    COMPLETED("Completed", isTerminal = true),
    REJECTED("Rejected", isTerminal = true),
    CANCELLED("Cancelled", isTerminal = true)
}

enum class EvidenceSubmissionStatus(val label: String) {
    ATTACHED("Attached"),
    PENDING_SUBMISSION("Pending submission"),
    SUBMITTED_MANUALLY("Submitted manually"),
    REJECTED("Rejected")
}

enum class ActivityEventType(val label: String) {
    ACCOUNT("Account"),
    TASK("Task"),
    SESSION("Session"),
    EVIDENCE("Evidence"),
    PORTAL("Portal"),
    API("API"),
    SYSTEM("System")
}

enum class ActivitySeverity(val label: String) {
    INFO("Info"),
    SUCCESS("Success"),
    WARNING("Warning"),
    ERROR("Error")
}

enum class SessionState(val label: String) {
    IDLE("Idle"),
    RUNNING("Running"),
    PAUSED("Paused")
}

enum class ApiDiagnosticState(val label: String) {
    NOT_CONFIGURED("Not Configured"),
    CONNECTED("Connected"),
    OFFLINE("Offline"),
    ERROR("Error")
}

@Entity(
    tableName = "instagram_accounts",
    indices = [
        Index(value = ["normalizedUsername"], unique = true)
    ]
)
data class InstagramAccount(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val username: String,
    val normalizedUsername: String,
    val displayName: String,
    val accountAgeLabel: String = "",
    val accountLabel: String = "",
    val isPrimary: Boolean = false,
    val notes: String = "",
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "task_records",
    foreignKeys = [
        ForeignKey(
            entity = InstagramAccount::class,
            parentColumns = ["id"],
            childColumns = ["assignedAccountId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["taskCode"], unique = true),
        Index(value = ["normalizedTargetUrl"], unique = true),
        Index(value = ["assignedAccountId"]),
        Index(value = ["status"])
    ]
)
data class TaskRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskCode: String,
    val category: TaskCategory = TaskCategory.OTHER,
    val targetUrl: String,
    val normalizedTargetUrl: String,
    val description: String,
    val requiredComment: String = "",
    val submissionUrl: String = "",
    val assignedAccountId: Long? = null,
    val status: TaskStatus = TaskStatus.IMPORTED,
    val userNotes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)

@Entity(
    tableName = "evidence_records",
    foreignKeys = [
        ForeignKey(
            entity = TaskRecord::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["taskId"])
    ]
)
data class EvidenceRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long,
    val localFilePath: String,
    val originalDisplayName: String,
    val mimeType: String,
    val fileSizeBytes: Long,
    val submissionStatus: EvidenceSubmissionStatus = EvidenceSubmissionStatus.ATTACHED,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "activity_logs",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["eventType"]),
        Index(value = ["severity"])
    ]
)
data class ActivityLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val eventType: ActivityEventType,
    val severity: ActivitySeverity = ActivitySeverity.INFO,
    val title: String,
    val detail: String = "",
    val relatedTaskId: Long? = null,
    val relatedAccountId: Long? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettings(
    @PrimaryKey val id: Int = 1,
    val themeModeName: String = "DARK",
    val notificationsEnabled: Boolean = true,
    val confirmBeforeStatusChange: Boolean = true,
    val optionalBackendProxyUrl: String = "",
    val lastApiCheckTimestamp: Long? = null,
    val lastApiStatus: ApiDiagnosticState = ApiDiagnosticState.NOT_CONFIGURED,
    val lastApiStatusMessage: String = "No secure backend proxy configured. Partner API key must remain server-side.",
    val lastApiBalanceDisplay: String = "",
    val lastSyncTimestamp: Long? = null,
    val activeSessionState: SessionState = SessionState.IDLE,
    val activeSessionTaskId: Long? = null,
    val activeSessionAccountId: Long? = null,
    val activeSessionStartMs: Long? = null,
    val activeSessionAccumulatedMs: Long = 0L,
    val activeSessionLastResumeMs: Long? = null
)

class PrSocialTypeConverters {
    @TypeConverter
    fun fromTaskCategory(value: TaskCategory): String = value.name

    @TypeConverter
    fun toTaskCategory(value: String): TaskCategory =
        runCatching { TaskCategory.valueOf(value) }.getOrDefault(TaskCategory.OTHER)

    @TypeConverter
    fun fromTaskStatus(value: TaskStatus): String = value.name

    @TypeConverter
    fun toTaskStatus(value: String): TaskStatus =
        runCatching { TaskStatus.valueOf(value) }.getOrDefault(TaskStatus.IMPORTED)

    @TypeConverter
    fun fromEvidenceStatus(value: EvidenceSubmissionStatus): String = value.name

    @TypeConverter
    fun toEvidenceStatus(value: String): EvidenceSubmissionStatus =
        runCatching { EvidenceSubmissionStatus.valueOf(value) }
            .getOrDefault(EvidenceSubmissionStatus.ATTACHED)

    @TypeConverter
    fun fromEventType(value: ActivityEventType): String = value.name

    @TypeConverter
    fun toEventType(value: String): ActivityEventType =
        runCatching { ActivityEventType.valueOf(value) }.getOrDefault(ActivityEventType.SYSTEM)

    @TypeConverter
    fun fromSeverity(value: ActivitySeverity): String = value.name

    @TypeConverter
    fun toSeverity(value: String): ActivitySeverity =
        runCatching { ActivitySeverity.valueOf(value) }.getOrDefault(ActivitySeverity.INFO)

    @TypeConverter
    fun fromSessionState(value: SessionState): String = value.name

    @TypeConverter
    fun toSessionState(value: String): SessionState =
        runCatching { SessionState.valueOf(value) }.getOrDefault(SessionState.IDLE)

    @TypeConverter
    fun fromApiDiagnosticState(value: ApiDiagnosticState): String = value.name

    @TypeConverter
    fun toApiDiagnosticState(value: String): ApiDiagnosticState =
        runCatching { ApiDiagnosticState.valueOf(value) }
            .getOrDefault(ApiDiagnosticState.NOT_CONFIGURED)
}
