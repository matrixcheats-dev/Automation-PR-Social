package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddTask
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.TaskCategory
import com.example.data.remote.PartnerApiDiagnosticClient
import com.example.platform.BrowserLaunchResult
import com.example.platform.SafeBrowserHelper
import com.example.ui.components.GraphiteCard
import com.example.ui.components.SafetyNoticeBanner
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.PrSocialThemeTokens
import com.example.ui.viewmodel.WorkspaceUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortalScreen(
    state: WorkspaceUiState,
    onPortalOpened: () -> Unit,
    onImportTask: (
        taskCode: String,
        category: TaskCategory,
        targetUrl: String,
        description: String,
        requiredComment: String,
        submissionUrl: String,
        assignedAccountId: Long?,
        userNotes: String,
        sourceLabel: String,
        onResult: (String?, Long?) -> Unit
    ) -> Unit,
    onConsumeSharedUrl: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenTaskQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val toolbarColor = MaterialTheme.colorScheme.surface.toArgb()

    var taskCode by remember { mutableStateOf("") }
    var targetUrl by remember { mutableStateOf("") }
    var submissionUrl by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(TaskCategory.LIKE) }
    var description by remember { mutableStateOf("") }
    var requiredComment by remember { mutableStateOf("") }
    var userNotes by remember { mutableStateOf("") }
    var selectedAccountId by remember { mutableStateOf(state.telemetry.primaryAccount?.id) }
    var accountMenuExpanded by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }
    var importedFromShare by remember { mutableStateOf(false) }

    LaunchedEffect(state.pendingSharedUrl) {
        val incoming = state.pendingSharedUrl
        if (!incoming.isNullOrBlank()) {
            targetUrl = incoming
            importedFromShare = true
            formError = null
            onConsumeSharedUrl()
        }
    }

    LaunchedEffect(state.telemetry.primaryAccount?.id) {
        if (selectedAccountId == null && state.telemetry.primaryAccount != null) {
            selectedAccountId = state.telemetry.primaryAccount.id
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("portal_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            ScreenHeader(
                title = stringResource(R.string.portal_title),
                subtitle = stringResource(R.string.portal_subtitle)
            )
        }

        // Official PR.SOCIAL Custom Tabs Handoff Card
        item {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_portal_banner_1798565307153)
            } else null

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, PrSocialThemeTokens.semantic.cardBorder.copy(alpha = 0.7f)),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = R.drawable.img_portal_banner_1798565307153,
                        contentDescription = stringResource(R.string.cd_portal_banner),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 7f)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.35f),
                                        MaterialTheme.colorScheme.background.copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        StatusPill(
                            label = "ANDROID CUSTOM TABS",
                            contentColor = MaterialTheme.colorScheme.secondary,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Official PR.SOCIAL Web Portal",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = PartnerApiDiagnosticClient.OFFICIAL_PORTAL_URL,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                when (
                                    val res = SafeBrowserHelper.openUrl(
                                        context,
                                        PartnerApiDiagnosticClient.OFFICIAL_PORTAL_URL,
                                        toolbarColor
                                    )
                                ) {
                                    is BrowserLaunchResult.Launched -> {
                                        onPortalOpened()
                                        onShowMessage("Opened official PR.SOCIAL in Custom Tabs.")
                                    }
                                    is BrowserLaunchResult.Failed -> onShowMessage(res.message)
                                }
                            },
                            modifier = Modifier.testTag("open_pr_social_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInBrowser,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.portal_open_official))
                        }
                    }
                }
            }
        }

        // Instagram sign-in handoff. Authentication stays in the user's browser.
        item {
            GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Instagram Web Sign-in",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Open Instagram in your browser and sign in there. This app does not read or store your Instagram password, cookies, or session.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        when (
                            val res = SafeBrowserHelper.openUrl(
                                context,
                                "https://www.instagram.com/",
                                toolbarColor
                            )
                        ) {
                            is BrowserLaunchResult.Launched -> onShowMessage(
                                "Instagram opened. Complete sign-in manually in your browser."
                            )
                            is BrowserLaunchResult.Failed -> onShowMessage(res.message)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_instagram_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OpenInBrowser,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Open Instagram sign-in")
                }
            }
        }

        item {
            SafetyNoticeBanner(
                text = stringResource(R.string.portal_safety_notice),
                icon = Icons.Outlined.Security,
                accentColor = MaterialTheme.colorScheme.secondary
            )
        }

        if (importedFromShare) {
            item {
                SafetyNoticeBanner(
                    text = stringResource(R.string.portal_shared_url_banner),
                    icon = Icons.Outlined.Link,
                    accentColor = PrSocialThemeTokens.semantic.success
                )
            }
        }

        // Manual Task Import Form
        item {
            GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.portal_import_card_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Paste a URL or share one from your browser. Duplicates are automatically blocked.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = targetUrl,
                    onValueChange = {
                        targetUrl = it
                        formError = null
                    },
                    label = { Text("Target URL *") },
                    placeholder = { Text("https://www.instagram.com/p/...") },
                    trailingIcon = if (targetUrl.isNotBlank()) {
                        {
                            IconButton(onClick = { targetUrl = "" }) {
                                Icon(Icons.Outlined.Clear, contentDescription = stringResource(R.string.action_clear))
                            }
                        }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("portal_target_url_input")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = taskCode,
                    onValueChange = {
                        taskCode = it
                        formError = null
                    },
                    label = { Text("Task ID (optional — auto-generated if blank)") },
                    placeholder = { Text("PR-1042") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("portal_task_code_input")
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Category (informational)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskCategory.entries.forEach { option ->
                        FilterChip(
                            selected = category == option,
                            onClick = { category = option },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("portal_category_${option.name.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                // Account dropdown
                val selectedAccount = state.accounts.firstOrNull { it.id == selectedAccountId }
                ExposedDropdownMenuBox(
                    expanded = accountMenuExpanded,
                    onExpandedChange = { accountMenuExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedAccount?.let { "@${it.username}${if (it.isPrimary) " (Primary)" else ""}" }
                            ?: "Unassigned (select manually)",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Assigned Account") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountMenuExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = accountMenuExpanded,
                        onDismissRequest = { accountMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Unassigned") },
                            onClick = {
                                selectedAccountId = null
                                accountMenuExpanded = false
                            }
                        )
                        state.accounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text("@${acc.username} (${acc.displayName})") },
                                onClick = {
                                    selectedAccountId = acc.id
                                    accountMenuExpanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Task Description") },
                    placeholder = { Text("Describe the action you need to review manually") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("portal_description_input")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = requiredComment,
                    onValueChange = { requiredComment = it },
                    label = { Text("Required Comment Text (optional)") },
                    minLines = 1,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("portal_comment_input")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = submissionUrl,
                    onValueChange = {
                        submissionUrl = it
                        formError = null
                    },
                    label = { Text("Submission Page URL (optional)") },
                    placeholder = { Text("https://pr.social/...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("portal_submission_url_input")
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = userNotes,
                    onValueChange = { userNotes = it },
                    label = { Text("Personal Notes (optional)") },
                    minLines = 1,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                if (formError != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = formError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onImportTask(
                                taskCode,
                                category,
                                targetUrl,
                                description,
                                requiredComment,
                                submissionUrl,
                                selectedAccountId,
                                userNotes,
                                if (importedFromShare) "Android Share Intent" else "Portal Paste"
                            ) { error, _ ->
                                if (error != null) {
                                    formError = error
                                } else {
                                    formError = null
                                    taskCode = ""
                                    targetUrl = ""
                                    submissionUrl = ""
                                    description = ""
                                    requiredComment = ""
                                    userNotes = ""
                                    importedFromShare = false
                                    onOpenTaskQueue()
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("portal_save_task_button")
                    ) {
                        Icon(Icons.Outlined.AddTask, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save to Queue")
                    }
                    OutlinedButton(
                        onClick = {
                            taskCode = ""
                            targetUrl = ""
                            submissionUrl = ""
                            description = ""
                            requiredComment = ""
                            userNotes = ""
                            formError = null
                            importedFromShare = false
                        }
                    ) {
                        Text(stringResource(R.string.action_clear))
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}
