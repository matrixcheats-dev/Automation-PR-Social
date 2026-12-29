package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ActivityEventType
import com.example.data.local.ActivityLog
import com.example.data.local.ActivitySeverity
import com.example.data.local.AppDatabase
import com.example.data.local.EvidenceRecord
import com.example.data.local.EvidenceSubmissionStatus
import com.example.data.local.TaskCategory
import com.example.data.local.TaskStatus
import com.example.data.remote.DiagnosticResponse
import com.example.data.remote.PartnerApiDiagnosticClient
import com.example.data.repository.RepoResult
import com.example.data.repository.WorkspaceRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repository: WorkspaceRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = WorkspaceRepository(db.prSocialDao(), context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun appNameMatchesExpectedPlayCompliantTitle() {
        val name = context.getString(R.string.app_name)
        assertEquals("PR.SOCIAL Assistant", name)
        assertTrue(name.length <= 30)
    }

    @Test
    fun accountCrudAndSinglePrimaryTransaction() = runTest {
        val firstRes = repository.addAccount(
            rawUsername = "@alpha_brand",
            displayName = "Alpha Brand",
            accountAgeLabel = "2y",
            accountLabel = "Main",
            isPrimary = true,
            notes = "Manual review only",
            isActive = true
        )
        assertTrue(firstRes is RepoResult.Success)
        val firstId = (firstRes as RepoResult.Success).data

        // Duplicate username rejected (case-insensitive)
        val dupRes = repository.addAccount(
            rawUsername = "ALPHA_BRAND",
            displayName = "Dup",
            accountAgeLabel = "",
            accountLabel = "",
            isPrimary = false,
            notes = "",
            isActive = true
        )
        assertTrue(dupRes is RepoResult.Error)

        val secondRes = repository.addAccount(
            rawUsername = "beta_creator",
            displayName = "Beta Creator",
            accountAgeLabel = "1y",
            accountLabel = "Secondary",
            isPrimary = true,
            notes = "",
            isActive = true
        )
        assertTrue(secondRes is RepoResult.Success)
        val secondId = (secondRes as RepoResult.Success).data

        val all = repository.accounts.first()
        assertEquals(2, all.size)
        assertFalse(all.first { it.id == firstId }.isPrimary)
        assertTrue(all.first { it.id == secondId }.isPrimary)

        // Delete primary account
        repository.deleteAccount(all.first { it.id == secondId })
        assertEquals(1, repository.accounts.first().size)
    }

    @Test
    fun taskImportPreventsDuplicatesAndTracksStatusTransitions() = runTest {
        val accId = (repository.addAccount(
            "@tester", "Tester", "", "", true, "", true
        ) as RepoResult.Success).data

        val import1 = repository.importTask(
            rawTaskCode = "PR-1001",
            category = TaskCategory.COMMENT,
            rawTargetUrl = "https://www.instagram.com/p/demo123/",
            description = "Leave thoughtful comment manually",
            requiredComment = "Great shot!",
            rawSubmissionUrl = "https://pr.social/submit",
            assignedAccountId = accId,
            userNotes = ""
        )
        assertTrue(import1 is RepoResult.Success)
        val taskId = (import1 as RepoResult.Success).data

        // Duplicate task ID blocked
        val dupCode = repository.importTask(
            rawTaskCode = "pr-1001",
            category = TaskCategory.LIKE,
            rawTargetUrl = "https://www.instagram.com/p/other/",
            description = "Other",
            requiredComment = "",
            rawSubmissionUrl = "",
            assignedAccountId = accId,
            userNotes = ""
        )
        assertTrue(dupCode is RepoResult.Error)

        // Duplicate normalized target URL blocked
        val dupUrl = repository.importTask(
            rawTaskCode = "PR-1002",
            category = TaskCategory.LIKE,
            rawTargetUrl = "https://instagram.com/p/demo123",
            description = "Dup URL",
            requiredComment = "",
            rawSubmissionUrl = "",
            assignedAccountId = accId,
            userNotes = ""
        )
        assertTrue(dupUrl is RepoResult.Error)

        // Status transitions to COMPLETED and records timestamp
        repository.updateTaskStatus(taskId, TaskStatus.OPENED)
        repository.updateTaskStatus(taskId, TaskStatus.COMPLETED)
        val updated = repository.tasks.first().first { it.id == taskId }
        assertEquals(TaskStatus.COMPLETED, updated.status)
        assertNotNull(updated.completedAt)
    }

    @Test
    fun evidenceLinkAndExportsProduceValidSnapshots() = runTest {
        val taskId = (repository.importTask(
            rawTaskCode = "PR-2001",
            category = TaskCategory.FOLLOW,
            rawTargetUrl = "https://www.instagram.com/example/",
            description = "Follow manually",
            requiredComment = "",
            rawSubmissionUrl = "",
            assignedAccountId = null,
            userNotes = "Check bio"
        ) as RepoResult.Success).data

        val evId = repository.insertEvidenceDirect(
            EvidenceRecord(
                taskId = taskId,
                localFilePath = "/tmp/fake_preview.png",
                originalDisplayName = "proof.png",
                mimeType = "image/png",
                fileSizeBytes = 2048L,
                submissionStatus = EvidenceSubmissionStatus.PENDING_SUBMISSION
            )
        )
        assertTrue(evId > 0L)
        val json = repository.exportJsonSnapshot()
        assertTrue(json.contains("PR-2001"))
        assertTrue(json.contains("proof.png"))

        val csv = repository.exportTasksCsv()
        assertTrue(csv.contains("TaskID,Category,Status"))
        assertTrue(csv.contains("PR-2001"))
    }

    @Test
    fun activityChartsAggregateRealEventsOnly() {
        val now = System.currentTimeMillis()
        val logs = listOf(
            ActivityLog(eventType = ActivityEventType.TASK, severity = ActivitySeverity.SUCCESS, title = "A", timestamp = now),
            ActivityLog(eventType = ActivityEventType.ACCOUNT, severity = ActivitySeverity.INFO, title = "B", timestamp = now - 86_400_000L)
        )
        val daily = WorkspaceRepository.computeDailyActivity(logs, now)
        assertEquals(7, daily.size)
        assertEquals(2, daily.sumOf { it.count })

        val weekly = WorkspaceRepository.computeWeeklyActivity(logs, now)
        assertEquals(4, weekly.size)
        assertEquals(2, weekly.last().count)
    }

    @Test
    fun partnerApiClientHandlesMissingBackendOfflineAndInsecureUrls() = runTest {
        val clientOffline = PartnerApiDiagnosticClient(connectivityChecker = { false })
        val notConfigured = clientOffline.testBalanceConnection("")
        assertTrue(notConfigured is DiagnosticResponse.NotConfigured)

        val blockedHttp = clientOffline.testBalanceConnection("http://api.example.com/balance")
        assertTrue(blockedHttp is DiagnosticResponse.Error)

        val blockedLocal = clientOffline.testBalanceConnection("https://127.0.0.1/balance")
        assertTrue(blockedLocal is DiagnosticResponse.Error)

        val offline = clientOffline.testBalanceConnection("https://proxy.example.com/balance")
        assertTrue(offline is DiagnosticResponse.Offline)
    }
}
