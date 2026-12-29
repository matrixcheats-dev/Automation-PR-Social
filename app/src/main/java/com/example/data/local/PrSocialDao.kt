package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PrSocialDao {

    // ─── Instagram Accounts ───────────────────────────────────────────────

    @Query("SELECT * FROM instagram_accounts ORDER BY isPrimary DESC, isActive DESC, username ASC")
    fun observeAccounts(): Flow<List<InstagramAccount>>

    @Query("SELECT * FROM instagram_accounts WHERE id = :id LIMIT 1")
    suspend fun getAccountById(id: Long): InstagramAccount?

    @Query("SELECT * FROM instagram_accounts WHERE normalizedUsername = :normalized LIMIT 1")
    suspend fun getAccountByNormalizedUsername(normalized: String): InstagramAccount?

    @Query("SELECT * FROM instagram_accounts ORDER BY isPrimary DESC, username ASC")
    suspend fun getAllAccountsOnce(): List<InstagramAccount>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAccount(account: InstagramAccount): Long

    @Update
    suspend fun updateAccount(account: InstagramAccount)

    @Delete
    suspend fun deleteAccount(account: InstagramAccount)

    @Query("UPDATE instagram_accounts SET isPrimary = 0, updatedAt = :timestamp")
    suspend fun clearAllPrimaryFlags(timestamp: Long)

    @Query("UPDATE instagram_accounts SET isPrimary = 1, updatedAt = :timestamp WHERE id = :accountId")
    suspend fun setPrimaryFlag(accountId: Long, timestamp: Long)

    @Transaction
    suspend fun setPrimaryAccountTransaction(accountId: Long, timestamp: Long) {
        clearAllPrimaryFlags(timestamp)
        setPrimaryFlag(accountId, timestamp)
    }

    @Query("DELETE FROM instagram_accounts")
    suspend fun clearAllAccounts()

    // ─── Task Records ─────────────────────────────────────────────────────

    @Query("SELECT * FROM task_records ORDER BY updatedAt DESC, createdAt DESC")
    fun observeTasks(): Flow<List<TaskRecord>>

    @Query("SELECT * FROM task_records WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Long): TaskRecord?

    @Query("SELECT * FROM task_records WHERE UPPER(taskCode) = UPPER(:taskCode) LIMIT 1")
    suspend fun getTaskByCode(taskCode: String): TaskRecord?

    @Query("SELECT * FROM task_records WHERE normalizedTargetUrl = :normalizedUrl LIMIT 1")
    suspend fun getTaskByNormalizedUrl(normalizedUrl: String): TaskRecord?

    @Query("SELECT * FROM task_records ORDER BY createdAt DESC")
    suspend fun getAllTasksOnce(): List<TaskRecord>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTask(task: TaskRecord): Long

    @Update
    suspend fun updateTask(task: TaskRecord)

    @Delete
    suspend fun deleteTask(task: TaskRecord)

    @Query("DELETE FROM task_records")
    suspend fun clearAllTasks()

    // ─── Evidence Records ─────────────────────────────────────────────────

    @Query("SELECT * FROM evidence_records ORDER BY createdAt DESC")
    fun observeEvidence(): Flow<List<EvidenceRecord>>

    @Query("SELECT * FROM evidence_records WHERE taskId = :taskId ORDER BY createdAt DESC")
    fun observeEvidenceForTask(taskId: Long): Flow<List<EvidenceRecord>>

    @Query("SELECT * FROM evidence_records WHERE id = :id LIMIT 1")
    suspend fun getEvidenceById(id: Long): EvidenceRecord?

    @Query("SELECT * FROM evidence_records ORDER BY createdAt DESC")
    suspend fun getAllEvidenceOnce(): List<EvidenceRecord>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEvidence(evidence: EvidenceRecord): Long

    @Update
    suspend fun updateEvidence(evidence: EvidenceRecord)

    @Delete
    suspend fun deleteEvidence(evidence: EvidenceRecord)

    @Query("DELETE FROM evidence_records")
    suspend fun clearAllEvidence()

    // ─── Activity Logs ────────────────────────────────────────────────────

    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC LIMIT 250")
    fun observeActivityLogs(): Flow<List<ActivityLog>>

    @Query("SELECT * FROM activity_logs WHERE eventType = :eventType ORDER BY timestamp DESC LIMIT 100")
    fun observeLogsByType(eventType: ActivityEventType): Flow<List<ActivityLog>>

    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC")
    suspend fun getAllLogsOnce(): List<ActivityLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ActivityLog): Long

    @Query("DELETE FROM activity_logs")
    suspend fun clearAllLogs()

    // ─── App Settings ─────────────────────────────────────────────────────

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<AppSettings?>

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsOnce(): AppSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: AppSettings)
}
