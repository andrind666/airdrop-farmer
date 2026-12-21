package com.airdropfarmer.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.airdropfarmer.app.data.local.SourceConnectionStatus
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.entity.ScannerSourceConfig
import com.airdropfarmer.app.ui.components.SectionHeader
import com.airdropfarmer.app.ui.components.StatusPill
import com.airdropfarmer.app.ui.theme.AmberSignal
import com.airdropfarmer.app.ui.theme.CoralRisk
import com.airdropfarmer.app.ui.theme.IntelCyan
import com.airdropfarmer.app.ui.theme.SignalEmerald
import com.airdropfarmer.app.ui.viewmodel.ScannerUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SourceManagementScreen(
    state: ScannerUiState,
    onBack: () -> Unit,
    onSaveSource: (SourcePlatform, Boolean, String, String?, Boolean) -> Unit,
    onScanSingleSource: (SourcePlatform) -> Unit,
    onSaveKeywords: (String) -> Unit,
    onResetKeywords: () -> Unit,
    onSaveInterval: (Long) -> Unit,
    onConsumeBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    BackHandler { onBack() }

    var editingSource by remember { mutableStateOf<ScannerSourceConfig?>(null) }
    var keywordsText by remember(state.settings.scannerKeywordsCsv) {
        mutableStateOf(state.settings.scannerKeywordsCsv)
    }

    LaunchedEffect(state.statusBanner) {
        state.statusBanner?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            onConsumeBanner()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("sources_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Source Management", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Official APIs, RSS feeds, keywords & encrypted tokens",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SignalEmerald.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.35f))
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Security, contentDescription = "Security Guarantee", tint = SignalEmerald)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "API & bot tokens are encrypted via Android Keystore (AES-256-GCM). Never enter account passwords or wallet private keys.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item {
            SectionHeader(title = "Scan Interval", badge = "WORKMANAGER", badgeColor = IntelCyan)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15L to "15m", 30L to "30m", 60L to "1h", 180L to "3h", 360L to "6h", 720L to "12h", 1440L to "24h").forEach { (mins, label) ->
                    FilterChip(
                        selected = state.settings.scannerIntervalMinutes == mins,
                        onClick = { onSaveInterval(mins) },
                        label = { Text(label) }
                    )
                }
            }
        }

        item {
            SectionHeader(title = "Detection Keywords")
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = keywordsText,
                        onValueChange = { keywordsText = it },
                        label = { Text("Comma-separated keywords") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onSaveKeywords(keywordsText) }, modifier = Modifier.weight(1f)) {
                            Text("Save Keywords")
                        }
                        OutlinedButton(onClick = onResetKeywords) {
                            Text("Reset")
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Social & Public Sources", badge = "${state.sources.size}", badgeColor = SignalEmerald)
        }

        items(state.sources, key = { "src_cfg_${it.platform.name}" }) { source ->
            val hasToken = state.configuredTokenMap[source.platform] == true
            val statusColor = when (source.connectionStatus) {
                SourceConnectionStatus.CONNECTED -> SignalEmerald
                SourceConnectionStatus.IDLE -> IntelCyan
                SourceConnectionStatus.RATE_LIMITED -> AmberSignal
                SourceConnectionStatus.ERROR -> CoralRisk
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(source.platform.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                StatusPill(text = source.connectionStatus.label, color = statusColor)
                            }
                            if (hasToken) {
                                Text("Encrypted token stored", style = MaterialTheme.typography.labelSmall, color = SignalEmerald)
                            } else if (source.platform.requiresApiToken) {
                                Text("Token required", style = MaterialTheme.typography.labelSmall, color = AmberSignal)
                            }
                        }
                        Switch(
                            checked = source.isEnabled,
                            onCheckedChange = { enabled ->
                                onSaveSource(source.platform, enabled, source.targetsCsv, null, false)
                            }
                        )
                    }
                    Text(
                        text = if (source.targetsCsv.isNotBlank()) "Targets: ${source.targetsCsv}" else "No targets configured",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    source.lastErrorMessage?.let { err ->
                        Text(err, style = MaterialTheme.typography.labelSmall, color = CoralRisk)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { onScanSingleSource(source.platform) }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Test scan", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Test Scan")
                        }
                        Button(onClick = { editingSource = source }) {
                            Icon(Icons.Filled.Key, contentDescription = "Configure source", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Configure")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    editingSource?.let { src ->
        SourceConfigDialog(
            source = src,
            hasStoredToken = state.configuredTokenMap[src.platform] == true,
            onDismiss = { editingSource = null },
            onSave = { enabled, targets, token, clear ->
                onSaveSource(src.platform, enabled, targets, token, clear)
                editingSource = null
            }
        )
    }
}

@Composable
private fun SourceConfigDialog(
    source: ScannerSourceConfig,
    hasStoredToken: Boolean,
    onDismiss: () -> Unit,
    onSave: (Boolean, String, String?, Boolean) -> Unit
) {
    var enabled by remember { mutableStateOf(source.isEnabled) }
    var targets by remember { mutableStateOf(source.targetsCsv) }
    var tokenInput by remember { mutableStateOf("") }
    var clearToken by remember { mutableStateOf(false) }

    val targetLabel = when (source.platform) {
        SourcePlatform.GITHUB -> "Topics / Keywords (CSV)"
        SourcePlatform.REDDIT -> "Subreddits (CSV, e.g. CryptoAirdrops)"
        SourcePlatform.WEBSITE -> "Official HTTPS RSS/Atom URLs (CSV)"
        SourcePlatform.TELEGRAM -> "Public Channel Handles (CSV, no @)"
        SourcePlatform.X_TWITTER -> "Official Accounts (CSV, optional)"
        SourcePlatform.DISCORD -> "Numeric Channel IDs (CSV)"
        SourcePlatform.GALXE -> "Search Keyword / Space Alias"
        SourcePlatform.ZEALY -> "Community Subdomains (CSV)"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configure ${source.platform.displayName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Source", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                OutlinedTextField(
                    value = targets,
                    onValueChange = { targets = it },
                    label = { Text(targetLabel) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it; clearToken = false },
                    label = { Text(source.platform.tokenHint) },
                    placeholder = { if (hasStoredToken) Text("•••••• (saved securely)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (hasStoredToken) {
                    TextButton(onClick = { clearToken = true; tokenInput = "" }) {
                        Text(
                            if (clearToken) "Token will be cleared on Save" else "Remove Stored Token",
                            color = CoralRisk
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(enabled, targets.trim(), tokenInput.takeIf { it.isNotBlank() }, clearToken)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
