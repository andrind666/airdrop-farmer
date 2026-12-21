package com.airdropfarmer.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.airdropfarmer.app.data.local.CampaignType
import com.airdropfarmer.app.data.local.SourceConnectionStatus
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.entity.ScannedDiscovery
import com.airdropfarmer.app.ui.components.EmptyStatePanel
import com.airdropfarmer.app.ui.components.Formatters
import com.airdropfarmer.app.ui.components.GlassStatCard
import com.airdropfarmer.app.ui.components.SafeUrlWarningDialog
import com.airdropfarmer.app.ui.components.SectionHeader
import com.airdropfarmer.app.ui.components.SemanticColors
import com.airdropfarmer.app.ui.components.StatusPill
import com.airdropfarmer.app.ui.theme.AmberSignal
import com.airdropfarmer.app.ui.theme.CoralRisk
import com.airdropfarmer.app.ui.theme.IntelCyan
import com.airdropfarmer.app.ui.theme.PulseViolet
import com.airdropfarmer.app.ui.theme.SignalEmerald
import com.airdropfarmer.app.ui.viewmodel.ScannerUiState

@Composable
fun ScannerScreen(
    state: ScannerUiState,
    onBack: () -> Unit,
    onOpenSources: () -> Unit,
    onStartScanner: () -> Unit,
    onStopScanner: () -> Unit,
    onScanNow: () -> Unit,
    onTogglePlatformFilter: (SourcePlatform?) -> Unit,
    onToggleTypeFilter: (CampaignType?) -> Unit,
    onAddToFarming: (ScannedDiscovery) -> Unit,
    onDeleteDiscovery: (ScannedDiscovery) -> Unit,
    onAnalyzeDiscovery: (Long) -> Unit = {},
    onConsumeBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pendingUrl by remember { mutableStateOf<String?>(null) }
    BackHandler { onBack() }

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
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("scanner_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(text = "PHASE 2", color = PulseViolet, dot = false)
                            Spacer(Modifier.width(6.dp))
                            StatusPill(
                                text = if (state.settings.scannerEnabled) "ACTIVE" else "PAUSED",
                                color = if (state.settings.scannerEnabled) SignalEmerald else AmberSignal
                            )
                        }
                        Text("Social Scanner", style = MaterialTheme.typography.headlineMedium)
                    }
                }
                IconButton(
                    onClick = onOpenSources,
                    modifier = Modifier.testTag("open_sources_btn")
                ) {
                    Icon(Icons.Filled.Tune, contentDescription = "Manage scanner sources", tint = IntelCyan)
                }
            }
        }

        // Controls Card: Start / Stop / Scan Now
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Periodic background scans run every ${state.settings.scannerIntervalMinutes}m via WorkManager when connected. Android battery limits may defer exact timing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = if (state.settings.scannerEnabled) onStopScanner else onStartScanner,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.settings.scannerEnabled) CoralRisk else SignalEmerald,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.weight(1f).testTag("toggle_scanner_btn")
                        ) {
                            Icon(
                                imageVector = if (state.settings.scannerEnabled) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = if (state.settings.scannerEnabled) "Stop scanner" else "Start scanner",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (state.settings.scannerEnabled) "Stop" else "Start")
                        }
                        OutlinedButton(
                            onClick = onScanNow,
                            enabled = !state.isScanningNow,
                            modifier = Modifier.weight(1f).testTag("scan_now_btn")
                        ) {
                            if (state.isScanningNow) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.Refresh, contentDescription = "Scan now", modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.isScanningNow) "Scanning..." else "Scan Now")
                        }
                    }
                }
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassStatCard(
                        title = "Total Sources",
                        value = "${state.totalSources}",
                        subtitle = "Official adapters",
                        icon = Icons.Filled.Radar,
                        accent = IntelCyan,
                        modifier = Modifier.weight(1f)
                    )
                    GlassStatCard(
                        title = "Connected",
                        value = "${state.connectedSources}",
                        subtitle = "Last scan OK",
                        icon = Icons.Filled.CheckCircle,
                        accent = SignalEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassStatCard(
                        title = "Failed / Limited",
                        value = "${state.failedSources}",
                        subtitle = "Errors or 429",
                        icon = Icons.Filled.ErrorOutline,
                        accent = CoralRisk,
                        modifier = Modifier.weight(1f)
                    )
                    GlassStatCard(
                        title = "Discoveries",
                        value = "${state.totalDiscoveries}",
                        subtitle = "${state.newProjectsCount} new signals",
                        icon = Icons.Filled.AddTask,
                        accent = PulseViolet,
                        modifier = Modifier.weight(1f)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Last Scan Time", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = Formatters.dateTime(state.lastScanMillis),
                            style = MaterialTheme.typography.labelMedium,
                            color = IntelCyan
                        )
                    }
                }
            }
        }

        // Source Health Strip
        item {
            SectionHeader(
                title = "Source Status",
                trailing = {
                    TextButton(onClick = onOpenSources) { Text("Configure", color = SignalEmerald) }
                }
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.sources.forEach { src ->
                    val statusColor = when (src.connectionStatus) {
                        SourceConnectionStatus.CONNECTED -> SignalEmerald
                        SourceConnectionStatus.IDLE -> IntelCyan
                        SourceConnectionStatus.SCANNING -> PulseViolet
                        SourceConnectionStatus.RATE_LIMITED -> AmberSignal
                        SourceConnectionStatus.ERROR -> CoralRisk
                        SourceConnectionStatus.NOT_CONFIGURED -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text(src.platform.displayName, style = MaterialTheme.typography.labelLarge)
                            Text(src.connectionStatus.label, style = MaterialTheme.typography.labelSmall, color = statusColor)
                        }
                    }
                }
            }
        }

        // Filters
        item {
            SectionHeader(title = "Discoveries", badge = "${state.filteredDiscoveries.size}", badgeColor = SignalEmerald)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SourcePlatform.entries.forEach { plat ->
                    FilterChip(
                        selected = state.selectedPlatform == plat,
                        onClick = { onTogglePlatformFilter(plat) },
                        label = { Text(plat.displayName, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CampaignType.entries.forEach { type ->
                    FilterChip(
                        selected = state.selectedCampaignType == type,
                        onClick = { onToggleTypeFilter(type) },
                        label = { Text(type.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        if (state.filteredDiscoveries.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.Radar,
                    title = "No live discoveries yet",
                    message = "Tap Scan Now to query real public APIs (GitHub, Reddit, or configured RSS/Bot feeds). Unconfigured platforms stay NOT CONFIGURED with zero mock data."
                )
            }
        } else {
            items(state.filteredDiscoveries, key = { "disc_${it.id}" }) { disc ->
                DiscoveryCard(
                    discovery = disc,
                    onAddToFarming = { onAddToFarming(disc) },
                    onAnalyze = { onAnalyzeDiscovery(disc.id) },
                    onOpenSource = { pendingUrl = disc.sourceUrl },
                    onDelete = { onDeleteDiscovery(disc) }
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    SafeUrlWarningDialog(pendingUrl = pendingUrl, onDismiss = { pendingUrl = null })
}

@Composable
private fun DiscoveryCard(
    discovery: ScannedDiscovery,
    onAddToFarming: () -> Unit,
    onAnalyze: () -> Unit,
    onOpenSource: () -> Unit,
    onDelete: () -> Unit
) {
    val riskColor = SemanticColors.risk(discovery.riskStatus.name)
    val alreadyAdded = discovery.addedToFarmingProjectId != null

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (alreadyAdded) SignalEmerald.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(text = discovery.sourcePlatform.displayName, color = IntelCyan, dot = false)
                    StatusPill(text = discovery.campaignType.label, color = PulseViolet, dot = false)
                    StatusPill(text = discovery.riskStatus.label, color = riskColor)
                }
            }
            Text(
                text = discovery.projectName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = discovery.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Chain: ${discovery.blockchain} • ${discovery.verificationStatus.label} • ${Formatters.dateTime(discovery.discoveryDateMillis)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (discovery.matchedKeywordsCsv.isNotBlank()) {
                Text(
                    text = "Matched: ${discovery.matchedKeywordsCsv}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SignalEmerald
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    IconButton(
                        onClick = onAnalyze,
                        modifier = Modifier.testTag("analyze_discovery_${discovery.id}")
                    ) {
                        Icon(Icons.Filled.Analytics, contentDescription = "Analyze discovery", tint = PulseViolet)
                    }
                    IconButton(onClick = onOpenSource) {
                        Icon(Icons.Filled.OpenInBrowser, contentDescription = "Open source link", tint = IntelCyan)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete discovery", tint = CoralRisk)
                    }
                }
                Button(
                    onClick = onAddToFarming,
                    enabled = !alreadyAdded,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SignalEmerald,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("add_to_farming_${discovery.id}")
                ) {
                    Text(if (alreadyAdded) "ADDED" else "ADD TO FARMING")
                }
            }
        }
    }
}
