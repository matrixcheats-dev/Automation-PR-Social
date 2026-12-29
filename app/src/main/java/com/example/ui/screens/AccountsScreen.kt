package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.InstagramAccount
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GraphiteCard
import com.example.ui.components.SafetyNoticeBanner
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.PrSocialThemeTokens
import com.example.ui.viewmodel.WorkspaceUiState

private enum class AccountFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    INACTIVE("Inactive"),
    PRIMARY("Primary")
}

@Composable
fun AccountsScreen(
    state: WorkspaceUiState,
    onAddAccount: (
        username: String,
        displayName: String,
        accountAgeLabel: String,
        accountLabel: String,
        isPrimary: Boolean,
        notes: String,
        isActive: Boolean,
        onResult: (String?) -> Unit
    ) -> Unit,
    onUpdateAccount: (
        account: InstagramAccount,
        username: String,
        displayName: String,
        accountAgeLabel: String,
        accountLabel: String,
        isPrimary: Boolean,
        notes: String,
        isActive: Boolean,
        onResult: (String?) -> Unit
    ) -> Unit,
    onSetPrimary: (Long) -> Unit,
    onDeleteAccount: (InstagramAccount) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(AccountFilter.ALL) }
    var showFormDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<InstagramAccount?>(null) }
    var accountPendingDelete by remember { mutableStateOf<InstagramAccount?>(null) }

    val filtered = remember(state.accounts, searchQuery, filter) {
        val q = searchQuery.trim().lowercase()
        state.accounts.filter { acc ->
            val matchesFilter = when (filter) {
                AccountFilter.ALL -> true
                AccountFilter.ACTIVE -> acc.isActive
                AccountFilter.INACTIVE -> !acc.isActive
                AccountFilter.PRIMARY -> acc.isPrimary
            }
            val matchesQuery = q.isEmpty() ||
                acc.username.lowercase().contains(q) ||
                acc.displayName.lowercase().contains(q) ||
                acc.accountLabel.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingAccount = null
                    showFormDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("accounts_fab_add")
            ) {
                Icon(Icons.Outlined.PersonAdd, contentDescription = stringResource(R.string.accounts_add))
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("accounts_screen"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ScreenHeader(
                    title = stringResource(R.string.accounts_title),
                    subtitle = stringResource(R.string.accounts_subtitle)
                )
            }

            item {
                SafetyNoticeBanner(
                    text = "Only profile metadata is stored locally. Passwords, automated logins, and account switching are strictly excluded.",
                    icon = Icons.Outlined.Security,
                    accentColor = MaterialTheme.colorScheme.secondary
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    placeholder = { Text("Search username, display name, or label") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("accounts_search_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccountFilter.entries.forEach { option ->
                        FilterChip(
                            selected = filter == option,
                            onClick = { filter = option },
                            label = { Text(option.label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Outlined.AccountCircle,
                        title = if (state.accounts.isEmpty()) {
                            stringResource(R.string.accounts_empty_title)
                        } else {
                            "No Matching Accounts"
                        },
                        body = if (state.accounts.isEmpty()) {
                            stringResource(R.string.accounts_empty_body)
                        } else {
                            "Try clearing your search query or switching the active filter."
                        },
                        actionLabel = if (state.accounts.isEmpty()) stringResource(R.string.accounts_add) else null,
                        onAction = {
                            editingAccount = null
                            showFormDialog = true
                        }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { account ->
                    val assignedCount = state.tasks.count { it.assignedAccountId == account.id }
                    AccountCard(
                        account = account,
                        assignedTaskCount = assignedCount,
                        onSetPrimary = { onSetPrimary(account.id) },
                        onEdit = {
                            editingAccount = account
                            showFormDialog = true
                        },
                        onDelete = { accountPendingDelete = account }
                    )
                }
            }
        }
    }

    if (showFormDialog) {
        AccountFormDialog(
            initial = editingAccount,
            onDismiss = { showFormDialog = false },
            onSave = { username, displayName, age, label, isPrimary, notes, isActive, onError ->
                val target = editingAccount
                if (target == null) {
                    onAddAccount(username, displayName, age, label, isPrimary, notes, isActive) { err ->
                        if (err != null) onError(err) else showFormDialog = false
                    }
                } else {
                    onUpdateAccount(target, username, displayName, age, label, isPrimary, notes, isActive) { err ->
                        if (err != null) onError(err) else showFormDialog = false
                    }
                }
            }
        )
    }

    accountPendingDelete?.let { account ->
        AlertDialog(
            onDismissRequest = { accountPendingDelete = null },
            title = { Text("Delete @${account.username}?") },
            text = {
                Text("Tasks tagged to this account will remain in your queue with the account cleared.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAccount(account)
                        accountPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { accountPendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun AccountCard(
    account: InstagramAccount,
    assignedTaskCount: Int,
    onSetPrimary: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val semantic = PrSocialThemeTokens.semantic
    GraphiteCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("account_card_${account.normalizedUsername}"),
        borderColor = if (account.isPrimary) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
        } else {
            semantic.cardBorder.copy(alpha = 0.65f)
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "@${account.username}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (account.isPrimary) {
                        StatusPill(
                            label = "PRIMARY",
                            contentColor = MaterialTheme.colorScheme.primary,
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = account.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            StatusPill(
                label = if (account.isActive) "ACTIVE" else "INACTIVE",
                contentColor = if (account.isActive) semantic.success else semantic.warning,
                containerColor = if (account.isActive) semantic.successContainer else semantic.warningContainer
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (account.accountLabel.isNotBlank()) {
                Text(
                    text = "Label: ${account.accountLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            if (account.accountAgeLabel.isNotBlank()) {
                Text(
                    text = "Age: ${account.accountAgeLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "$assignedTaskCount task(s)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (account.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = account.notes,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!account.isPrimary) {
                OutlinedButton(
                    onClick = onSetPrimary,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Icon(Icons.Outlined.StarOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Set Primary")
                }
            } else {
                Icon(
                    imageVector = Icons.Outlined.Star,
                    contentDescription = "Primary profile",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .size(20.dp)
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("account_edit_${account.normalizedUsername}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = stringResource(R.string.action_edit)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("account_delete_${account.normalizedUsername}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun AccountFormDialog(
    initial: InstagramAccount?,
    onDismiss: () -> Unit,
    onSave: (
        username: String,
        displayName: String,
        age: String,
        label: String,
        isPrimary: Boolean,
        notes: String,
        isActive: Boolean,
        onError: (String) -> Unit
    ) -> Unit
) {
    var username by remember { mutableStateOf(initial?.username ?: "") }
    var displayName by remember { mutableStateOf(initial?.displayName ?: "") }
    var ageLabel by remember { mutableStateOf(initial?.accountAgeLabel ?: "") }
    var accountLabel by remember { mutableStateOf(initial?.accountLabel ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var isPrimary by remember { mutableStateOf(initial?.isPrimary ?: false) }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initial == null) "Add Instagram Account" else "Edit Account")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        errorMessage = null
                    },
                    label = { Text("Instagram Username *") },
                    prefix = { Text("@") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_username_input")
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_display_name_input")
                )
                OutlinedTextField(
                    value = accountLabel,
                    onValueChange = { accountLabel = it },
                    label = { Text("Account Label (e.g. Brand, Creator)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ageLabel,
                    onValueChange = { ageLabel = it },
                    label = { Text("Account Age (optional, manual)") },
                    placeholder = { Text("e.g. 2 years") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (never enter passwords)") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Set as Primary Account", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = isPrimary,
                        onCheckedChange = { isPrimary = it },
                        modifier = Modifier.testTag("account_primary_switch")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Active Status", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        modifier = Modifier.testTag("account_active_switch")
                    )
                }
                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(username, displayName, ageLabel, accountLabel, isPrimary, notes, isActive) { err ->
                        errorMessage = err
                    }
                },
                modifier = Modifier.testTag("account_save_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
