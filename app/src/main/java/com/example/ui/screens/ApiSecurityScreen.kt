package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.data.local.ApiDiagnosticState
import com.example.data.remote.PartnerApiDiagnosticClient
import com.example.domain.ValidationUtils
import com.example.platform.FormatUtils
import com.example.ui.components.GraphiteCard
import com.example.ui.components.SafetyNoticeBanner
import com.example.ui.components.ScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.PrSocialThemeTokens
import com.example.ui.viewmodel.WorkspaceUiState

@Composable
fun ApiSecurityScreen(
    state: WorkspaceUiState,
    onSaveProxyUrl: (String, (String?) -> Unit) -> Unit,
    onTestConnection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = PrSocialThemeTokens.semantic
    var proxyInput by remember { mutableStateOf(state.settings.optionalBackendProxyUrl) }
    var proxyError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.settings.optionalBackendProxyUrl) {
        if (proxyInput.isEmpty() && state.settings.optionalBackendProxyUrl.isNotEmpty()) {
            proxyInput = state.settings.optionalBackendProxyUrl
        }
    }

    val (statusColor, statusBg) = when (state.settings.lastApiStatus) {
        ApiDiagnosticState.CONNECTED -> semantic.success to semantic.successContainer
        ApiDiagnosticState.OFFLINE -> semantic.warning to semantic.warningContainer
        ApiDiagnosticState.ERROR -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.errorContainer
        ApiDiagnosticState.NOT_CONFIGURED -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceContainerHigh
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("api_security_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ScreenHeader(
                title = stringResource(R.string.api_title),
                subtitle = stringResource(R.string.api_subtitle)
            )
        }

        item {
            SafetyNoticeBanner(
                text = stringResource(R.string.api_limitation_note),
                icon = Icons.Outlined.Security,
                accentColor = MaterialTheme.colorScheme.primary
            )
        }

        // Connection Status Summary Card
        item {
            GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (state.settings.lastApiStatus == ApiDiagnosticState.CONNECTED) {
                                Icons.Rounded.Shield
                            } else {
                                Icons.Outlined.CloudOff
                            },
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Partner API v2 Connector",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    StatusPill(
                        label = state.settings.lastApiStatus.label.uppercase(),
                        contentColor = statusColor,
                        containerColor = statusBg
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                SpecRow(label = "Official Spec", value = "POST ${PartnerApiDiagnosticClient.OFFICIAL_PARTNER_ENDPOINT}")
                Spacer(modifier = Modifier.height(6.dp))
                SpecRow(label = "Allowed Action", value = "action=balance (read-only diagnostic)")
                Spacer(modifier = Modifier.height(6.dp))
                SpecRow(label = "Credential Custody", value = stringResource(R.string.api_credential_masked))
                Spacer(modifier = Modifier.height(6.dp))
                SpecRow(
                    label = "Proxy Endpoint",
                    value = ValidationUtils.maskUrlForDisplay(state.settings.optionalBackendProxyUrl)
                )
                Spacer(modifier = Modifier.height(6.dp))
                SpecRow(
                    label = "Last Check",
                    value = FormatUtils.formatFullDateTime(state.settings.lastApiCheckTimestamp)
                )
                if (state.settings.lastApiBalanceDisplay.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    SpecRow(
                        label = "Last Reported Balance",
                        value = state.settings.lastApiBalanceDisplay
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = state.settings.lastApiStatusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onTestConnection,
                    enabled = !state.isTestingApi && state.settings.optionalBackendProxyUrl.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_test_connection_button")
                ) {
                    if (state.isTestingApi) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Testing Connection...")
                    } else {
                        Icon(Icons.Outlined.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (state.settings.optionalBackendProxyUrl.isBlank()) {
                                "Disabled — Configure Backend Proxy"
                            } else {
                                stringResource(R.string.api_test_connection)
                            }
                        )
                    }
                }
            }
        }

        // Optional HTTPS Backend Proxy Config (NO API key input exists!)
        item {
            GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Optional HTTPS Backend Proxy",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "If you host a secure backend that holds your PR.SOCIAL Partner API key in a secret manager, enter its HTTPS endpoint URL here. Never paste an API key into this app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = proxyInput,
                    onValueChange = {
                        proxyInput = it
                        proxyError = null
                    },
                    label = { Text("HTTPS Proxy URL (optional)") },
                    placeholder = { Text("https://proxy.yourdomain.com/pr-social-balance") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("api_proxy_url_input")
                )
                if (proxyError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = proxyError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            onSaveProxyUrl(proxyInput) { err ->
                                proxyError = err
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("api_save_proxy_button")
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Endpoint")
                    }
                    OutlinedButton(
                        onClick = {
                            proxyInput = ""
                            proxyError = null
                            onSaveProxyUrl("") { err -> proxyError = err }
                        }
                    ) {
                        Text(stringResource(R.string.action_clear))
                    }
                }
            }
        }

        // Security Checklist Card
        item {
            GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Active Security Safeguards",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                listOf(
                    "Zero Partner API keys bundled inside APK or local storage",
                    "Cleartext HTTP blocked via Network Security Config",
                    "No HTTP body/header logging interceptors active",
                    "No paid order creation (action=add) or undocumented endpoints",
                    "No accessibility services, cookie scraping, or auto-clicking",
                    "Zero storage permissions — Android Photo Picker only"
                ).forEach { check ->
                    Row(
                        modifier = Modifier.padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "✓",
                            style = MaterialTheme.typography.labelMedium,
                            color = semantic.success
                        )
                        Text(
                            text = check,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // API Diagnostic & Error History
        item {
            Text(
                text = "Diagnostic & Error History",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        if (state.apiLogs.isEmpty()) {
            item {
                GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No connection checks logged yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(state.apiLogs.take(25), key = { it.id }) { log ->
                GraphiteCard(modifier = Modifier.fillMaxWidth()) {
                    ActivityLogRow(log = log)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
