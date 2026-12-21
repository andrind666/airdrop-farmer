package com.airdropfarmer.app.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.airdropfarmer.app.data.local.CurrencyOption
import com.airdropfarmer.app.data.local.WalletType
import com.airdropfarmer.app.data.local.entity.WalletMetadata
import com.airdropfarmer.app.integrations.future.FutureModuleRegistry
import com.airdropfarmer.app.integrations.future.ModulePhaseStatus
import com.airdropfarmer.app.ui.components.EmptyStatePanel
import com.airdropfarmer.app.ui.components.Formatters
import com.airdropfarmer.app.ui.components.SectionHeader
import com.airdropfarmer.app.ui.components.StatusPill
import com.airdropfarmer.app.ui.theme.AmberSignal
import com.airdropfarmer.app.ui.theme.CoralRisk
import com.airdropfarmer.app.ui.theme.IntelCyan
import com.airdropfarmer.app.ui.theme.MonoFontFamily
import com.airdropfarmer.app.ui.theme.PulseViolet
import com.airdropfarmer.app.ui.theme.SignalEmerald
import com.airdropfarmer.app.ui.viewmodel.SettingsUiState
import com.airdropfarmer.app.worker.NotificationHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreScreen(
    state: SettingsUiState,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetNotifications: (Boolean) -> Unit,
    onSetDeadlineAlerts: (Boolean) -> Unit,
    onSetCurrency: (CurrencyOption) -> Unit,
    onSaveWallet: (WalletMetadata) -> Unit,
    onDeleteWallet: (WalletMetadata) -> Unit,
    onExportJson: ((String) -> Unit) -> Unit,
    onReloadStarterData: () -> Unit,
    onClearAllData: () -> Unit,
    onConsumeMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Settings, 1 = Wallets, 2 = Future Modules
    var showAddWallet by remember { mutableStateOf(false) }
    var showConfirmClear by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetNotifications(true)
            NotificationHelper.showNotification(
                context = context,
                notificationId = 9991,
                channelId = NotificationHelper.CHANNEL_CHECK_IN,
                title = "AI Airdrop Farmer Ready",
                body = "Local WorkManager check-in reminders are enabled."
            )
        } else {
            onSetNotifications(false)
            Toast.makeText(context, "Notification permission denied.", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            onConsumeMessage()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Settings & Architecture", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Local preferences, watch-only wallets & Phase 2+ interfaces",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    shape = SegmentedButtonDefaults.itemShape(0, 3),
                    modifier = Modifier.testTag("settings_tab_btn")
                ) { Text("Settings") }
                SegmentedButton(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    shape = SegmentedButtonDefaults.itemShape(1, 3),
                    modifier = Modifier.testTag("wallets_tab_btn")
                ) { Text("Wallets") }
                SegmentedButton(
                    selected = tabIndex == 2,
                    onClick = { tabIndex = 2 },
                    shape = SegmentedButtonDefaults.itemShape(2, 3),
                    modifier = Modifier.testTag("modules_tab_btn")
                ) { Text("Modules") }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tabIndex) {
                0 -> {
                    item {
                        SectionHeader(title = "Appearance & Currency")
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Dark Theme", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "Crypto Intelligence obsidian palette",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = state.settings.darkThemeEnabled,
                                        onCheckedChange = onSetDarkTheme,
                                        modifier = Modifier.testTag("dark_theme_switch")
                                    )
                                }

                                Column {
                                    Text("Display Currency", style = MaterialTheme.typography.titleSmall)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CurrencyOption.entries.forEach { opt ->
                                            FilterChip(
                                                selected = state.settings.currency == opt,
                                                onClick = { onSetCurrency(opt) },
                                                label = { Text("${opt.code} (${opt.symbol})") },
                                                modifier = Modifier.testTag("currency_chip_${opt.code}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader(title = "Notifications", badge = "WORKMANAGER", badgeColor = SignalEmerald)
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Check-In Reminders", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "Schedule background local alerts",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = state.settings.notificationsEnabled,
                                        onCheckedChange = { enabled ->
                                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                !NotificationHelper.canPostNotifications(context)
                                            ) {
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                onSetNotifications(enabled)
                                            }
                                        }
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Deadline Alerts", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "Notify 24h before campaign deadline",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = state.settings.deadlineAlertsEnabled,
                                        onCheckedChange = onSetDeadlineAlerts
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            !NotificationHelper.canPostNotifications(context)
                                        ) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            val ok = NotificationHelper.showNotification(
                                                context = context,
                                                notificationId = 9992,
                                                channelId = NotificationHelper.CHANNEL_CHECK_IN,
                                                title = "Test Check-In Reminder",
                                                body = "WorkManager notification channel is active on this device."
                                            )
                                            if (!ok) {
                                                Toast.makeText(context, "Unable to show notification.", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("test_notification_btn")
                                ) {
                                    Icon(Icons.Filled.NotificationsActive, contentDescription = "Test notification", modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Send Test Notification")
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader(title = "Local Data Management", badge = "ROOM SQLITE", badgeColor = IntelCyan)
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onExportJson { json -> Formatters.shareJsonText(context, json) } },
                                    modifier = Modifier.fillMaxWidth().testTag("export_json_btn")
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = "Export JSON", modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Export Local Database (JSON)")
                                }
                                OutlinedButton(
                                    onClick = onReloadStarterData,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Restore, contentDescription = "Restore starter dataset", modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Restore Sample Starter Data")
                                }
                                OutlinedButton(
                                    onClick = { showConfirmClear = true },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CoralRisk),
                                    border = BorderStroke(1.dp, CoralRisk.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth().testTag("clear_data_btn")
                                ) {
                                    Icon(Icons.Filled.DeleteForever, contentDescription = "Clear all data", modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Clear All Local Records")
                                }
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SignalEmerald.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.35f))
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Security, contentDescription = "Security Notice", tint = SignalEmerald)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "SECURITY GUARANTEE: Only public watch-only metadata is saved in Room. Never enter private keys or seed phrases. Phase 2 internal wallets will use Android Keystore encryption.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    item {
                        Button(
                            onClick = { showAddWallet = true },
                            colors = ButtonDefaults.buttonColors(containerColor = SignalEmerald, contentColor = MaterialTheme.colorScheme.onPrimary),
                            modifier = Modifier.fillMaxWidth().testTag("add_wallet_metadata_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add wallet metadata")
                            Spacer(Modifier.width(6.dp))
                            Text("Add Public Wallet Label")
                        }
                    }
                    if (state.wallets.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Filled.AccountBalanceWallet,
                                title = "No wallet metadata saved",
                                message = "Add a watch-only public address label to organize your farming campaigns."
                            )
                        }
                    } else {
                        items(state.wallets, key = { "wal_${it.id}" }) { wallet ->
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(text = wallet.walletType.label, color = IntelCyan, dot = false)
                                            StatusPill(text = wallet.primaryChain, color = PulseViolet, dot = false)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(wallet.label, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            wallet.publicAddress,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                            color = SignalEmerald
                                        )
                                        if (wallet.note.isNotBlank()) {
                                            Text(
                                                wallet.note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeleteWallet(wallet) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Remove wallet metadata", tint = CoralRisk)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PulseViolet.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, PulseViolet.copy(alpha = 0.35f))
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Extension, contentDescription = "Future Architecture", tint = PulseViolet)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "PHASE 2+ INTERFACES ONLY: The modules below have clean Kotlin interfaces ready in the architecture. None are claimed as active in Phase 1.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    items(FutureModuleRegistry.allModules, key = { it.id }) { mod ->
                        val color = when (mod.status) {
                            ModulePhaseStatus.INTERFACE_READY -> IntelCyan
                            ModulePhaseStatus.SECURITY_PLANNED -> SignalEmerald
                            ModulePhaseStatus.RESEARCH_PLANNED -> AmberSignal
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(mod.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusPill(text = mod.status.label, color = color, dot = false)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "${mod.category} • ${mod.description}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (mod.securityNote.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        mod.securityNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SignalEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showAddWallet) {
        AddWalletDialog(
            onDismiss = { showAddWallet = false },
            onSave = { wallet -> onSaveWallet(wallet); showAddWallet = false }
        )
    }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            title = { Text("Clear All Local Data?") },
            text = { Text("This deletes every project, task, schedule, history log, reward, expense, and wallet label from Room SQLite.") },
            confirmButton = {
                TextButton(onClick = { onClearAllData(); showConfirmClear = false }) {
                    Text("Clear Everything", color = CoralRisk)
                }
            },
            dismissButton = { TextButton(onClick = { showConfirmClear = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddWalletDialog(
    onDismiss: () -> Unit,
    onSave: (WalletMetadata) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var publicAddress by remember { mutableStateOf("") }
    var primaryChain by remember { mutableStateOf("Ethereum / L2") }
    var walletType by remember { mutableStateOf(WalletType.WATCH_ONLY) }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Public Wallet Metadata") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Do NOT paste private keys or seed phrases. Only public addresses or masked labels are accepted.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AmberSignal
                )
                OutlinedTextField(value = label, onValueChange = { label = it; errorText = null }, label = { Text("Wallet Label *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = publicAddress, onValueChange = { publicAddress = it; errorText = null }, label = { Text("Public Address / Short Label *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = primaryChain, onValueChange = { primaryChain = it }, label = { Text("Primary Chain") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(WalletType.WATCH_ONLY, WalletType.EXTERNAL_LINKED).forEach { wt ->
                        FilterChip(selected = walletType == wt, onClick = { walletType = wt }, label = { Text(wt.label) })
                    }
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                errorText?.let { Text(it, color = CoralRisk, style = MaterialTheme.typography.labelSmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val addr = publicAddress.trim()
                val looksLikeSeedPhrase = addr.split(Regex("\\s+")).size >= 12
                when {
                    label.isBlank() || addr.isBlank() -> errorText = "Label and public address are required."
                    looksLikeSeedPhrase -> errorText = "Seed phrases are blocked for your security."
                    else -> onSave(
                        WalletMetadata(
                            label = label.trim(),
                            publicAddress = addr,
                            primaryChain = primaryChain.trim().ifEmpty { "Multi-chain" },
                            walletType = walletType,
                            isKeystoreBacked = false,
                            note = note.trim()
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
