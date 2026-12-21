package com.airdropfarmer.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.airdropfarmer.app.data.local.AIProviderType
import com.airdropfarmer.app.data.local.ProviderStatus
import com.airdropfarmer.app.data.local.entity.AIProviderConfiguration
import com.airdropfarmer.app.ui.components.Formatters
import com.airdropfarmer.app.ui.components.StatusPill
import com.airdropfarmer.app.ui.theme.AmberSignal
import com.airdropfarmer.app.ui.theme.CoralRisk
import com.airdropfarmer.app.ui.theme.IntelCyan
import com.airdropfarmer.app.ui.theme.PulseViolet
import com.airdropfarmer.app.ui.theme.SignalEmerald
import com.airdropfarmer.app.ui.viewmodel.AnalystUiState

@Composable
fun AIProviderSettingsScreen(
    state: AnalystUiState,
    hasKeyFor: (AIProviderType) -> Boolean,
    onBack: () -> Unit,
    onSaveProvider: (AIProviderType, Boolean, Boolean, String, String?, Boolean) -> Unit,
    onToggleAutoAnalyze: (Boolean) -> Unit,
    onConsumeBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    BackHandler { onBack() }

    LaunchedEffect(state.bannerMessage) {
        state.bannerMessage?.let { msg ->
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
                IconButton(onClick = onBack, modifier = Modifier.testTag("ai_settings_back_btn")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("AI Provider Settings", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Free-tier optional keys • Keystore encrypted",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Security & Fallback Guarantee Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SignalEmerald.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = "Encrypted storage", tint = SignalEmerald)
                    Text(
                        text = "All optional API keys are encrypted with Android Keystore (AES-256-GCM) and never stored in Room or logged. If external quotas run out or you stay offline, analysis automatically falls back to the Local Rule Engine.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Auto-analyze toggle
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Auto-Analyze New Discoveries", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Run background risk & scoring analysis whenever Social Scanner detects new projects.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.settings.autoAnalyzeNewDiscoveries,
                        onCheckedChange = onToggleAutoAnalyze,
                        modifier = Modifier.testTag("auto_analyze_switch")
                    )
                }
            }
        }

        items(state.providerConfigs, key = { "prov_${it.providerType.name}" }) { config ->
            ProviderConfigCard(
                config = config,
                hasSavedKey = hasKeyFor(config.providerType),
                onSave = { enabled, preferred, model, newKey, clearKey ->
                    onSaveProvider(config.providerType, enabled, preferred, model, newKey, clearKey)
                }
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ProviderConfigCard(
    config: AIProviderConfiguration,
    hasSavedKey: Boolean,
    onSave: (Boolean, Boolean, String, String?, Boolean) -> Unit
) {
    val type = config.providerType
    var enabled by remember(config.isEnabled) { mutableStateOf(config.isEnabled) }
    var modelName by remember(config.modelName) { mutableStateOf(config.modelName) }
    var keyDraft by remember { mutableStateOf("") }

    val statusColor = when (config.status) {
        ProviderStatus.READY -> SignalEmerald
        ProviderStatus.QUOTA_LIMITED -> AmberSignal
        ProviderStatus.ERROR -> CoralRisk
        ProviderStatus.NOT_CONFIGURED -> PulseViolet
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (config.isPreferred) IntelCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    RadioButton(
                        selected = config.isPreferred,
                        onClick = {
                            onSave(
                                if (type == AIProviderType.LOCAL_RULES) true else enabled,
                                true,
                                modelName,
                                keyDraft.ifBlank { null },
                                false
                            )
                        },
                        modifier = Modifier.testTag("prefer_provider_${type.name}")
                    )
                    Column {
                        Text(type.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(type.keyHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                StatusPill(text = config.status.label, color = statusColor)
            }

            if (type != AIProviderType.LOCAL_RULES) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enable Provider", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }

                OutlinedTextField(
                    value = modelName,
                    onValueChange = { modelName = it },
                    label = { Text("Model ID") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = keyDraft,
                    onValueChange = { keyDraft = it },
                    label = { Text(if (hasSavedKey) "Replace encrypted key (saved)" else "API Key / Credential") },
                    leadingIcon = { Icon(Icons.Filled.Key, contentDescription = "API key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("key_input_${type.name}")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            onSave(enabled, config.isPreferred, modelName, keyDraft.ifBlank { null }, false)
                            keyDraft = ""
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SignalEmerald,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.weight(1f).testTag("save_provider_${type.name}")
                    ) {
                        Text("Save Key & Config")
                    }
                    if (hasSavedKey) {
                        OutlinedButton(
                            onClick = {
                                onSave(false, false, modelName, null, true)
                                keyDraft = ""
                            },
                            modifier = Modifier.testTag("clear_provider_${type.name}")
                        ) {
                            Text("Clear", color = CoralRisk)
                        }
                    }
                }
            }

            Text(
                text = "Requests: ${config.requestsToday} • Last used: ${Formatters.dateTime(config.lastUsedMillis)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            config.quotaResetMillis?.let { resetAt ->
                Text(
                    text = "Quota cooldown until: ${Formatters.dateTime(resetAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberSignal
                )
            }
            config.lastError?.let { err ->
                Text(
                    text = "Last status note: $err",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoralRisk
                )
            }
        }
    }
}
