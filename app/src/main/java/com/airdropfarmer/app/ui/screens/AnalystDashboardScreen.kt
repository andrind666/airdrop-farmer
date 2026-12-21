package com.airdropfarmer.app.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.airdropfarmer.app.data.local.ProviderStatus
import com.airdropfarmer.app.data.local.RecommendationLevel
import com.airdropfarmer.app.data.local.RiskClassification
import com.airdropfarmer.app.data.local.entity.ProjectAnalysis
import com.airdropfarmer.app.ui.components.EmptyStatePanel
import com.airdropfarmer.app.ui.components.Formatters
import com.airdropfarmer.app.ui.components.GlassStatCard
import com.airdropfarmer.app.ui.components.SectionHeader
import com.airdropfarmer.app.ui.components.StatusPill
import com.airdropfarmer.app.ui.theme.AmberSignal
import com.airdropfarmer.app.ui.theme.CoralRisk
import com.airdropfarmer.app.ui.theme.IntelCyan
import com.airdropfarmer.app.ui.theme.MonoFontFamily
import com.airdropfarmer.app.ui.theme.PulseViolet
import com.airdropfarmer.app.ui.theme.SignalEmerald
import com.airdropfarmer.app.ui.viewmodel.AnalystUiState

fun riskColorFor(classification: RiskClassification): Color = when (classification) {
    RiskClassification.SAFE_SIGNAL -> SignalEmerald
    RiskClassification.LOW_RISK -> IntelCyan
    RiskClassification.MEDIUM_RISK -> AmberSignal
    RiskClassification.HIGH_RISK -> CoralRisk
    RiskClassification.DANGEROUS -> CoralRisk
    RiskClassification.UNKNOWN -> PulseViolet
}

fun recommendationColorFor(level: RecommendationLevel): Color = when (level) {
    RecommendationLevel.HIGH_PRIORITY -> SignalEmerald
    RecommendationLevel.MEDIUM_PRIORITY -> IntelCyan
    RecommendationLevel.LOW_PRIORITY -> AmberSignal
    RecommendationLevel.AVOID -> CoralRisk
    RecommendationLevel.INSUFFICIENT_DATA -> PulseViolet
}

@Composable
fun AnalystDashboardScreen(
    state: AnalystUiState,
    onBack: () -> Unit,
    onOpenDetail: (Long) -> Unit,
    onOpenComparison: () -> Unit,
    onOpenProviderSettings: () -> Unit,
    onAnalyzeProject: (Long) -> Unit,
    onAnalyzePendingDiscoveries: () -> Unit,
    onToggleCompare: (Long) -> Unit,
    onRiskFilterChange: (RiskClassification?) -> Unit,
    onDeleteAnalysis: (ProjectAnalysis) -> Unit,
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
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("analyst_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(text = "PHASE 3", color = PulseViolet, dot = false)
                            StatusPill(text = "LOCAL-FIRST", color = SignalEmerald, dot = false)
                        }
                        Text("AI Analyst & Risk", style = MaterialTheme.typography.headlineMedium)
                    }
                }
                Row {
                    IconButton(
                        onClick = onOpenComparison,
                        modifier = Modifier.testTag("analyst_open_compare_btn")
                    ) {
                        Icon(Icons.Filled.CompareArrows, contentDescription = "Compare projects", tint = IntelCyan)
                    }
                    IconButton(
                        onClick = onOpenProviderSettings,
                        modifier = Modifier.testTag("analyst_open_settings_btn")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = "AI Provider settings", tint = SignalEmerald)
                    }
                }
            }
        }

        // Active Provider Status Strip
        item {
            val active = state.activeProvider
            val provColor = when (active?.status) {
                ProviderStatus.READY -> SignalEmerald
                ProviderStatus.QUOTA_LIMITED -> AmberSignal
                ProviderStatus.ERROR -> CoralRisk
                else -> PulseViolet
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenProviderSettings() }
                    .testTag("analyst_provider_strip"),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, provColor.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Psychology, contentDescription = "AI Provider", tint = provColor)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Preferred: ${active?.providerType?.displayName ?: "Local Rule Engine"}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "Auto-fallback to on-device rules • ${active?.status?.label ?: "Ready"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    StatusPill(text = active?.status?.label ?: "Ready", color = provColor)
                }
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassStatCard(
                        title = "Analyzed",
                        value = "${state.totalAnalyzed}",
                        subtitle = "Unique projects",
                        icon = Icons.Filled.Analytics,
                        accent = IntelCyan,
                        modifier = Modifier.weight(1f)
                    )
                    GlassStatCard(
                        title = "High Priority",
                        value = "${state.highPriorityCount}",
                        subtitle = "Med: ${state.mediumPriorityCount}",
                        icon = Icons.Filled.Security,
                        accent = SignalEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassStatCard(
                        title = "High Risk",
                        value = "${state.highRiskCount}",
                        subtitle = "Dangerous: ${state.dangerousCount}",
                        icon = if (state.dangerousCount > 0) Icons.Filled.Dangerous else Icons.Filled.Warning,
                        accent = CoralRisk,
                        modifier = Modifier.weight(1f)
                    )
                    GlassStatCard(
                        title = "Unknown",
                        value = "${state.unknownCount}",
                        subtitle = "Insufficient data",
                        icon = Icons.Filled.HelpOutline,
                        accent = PulseViolet,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Actions Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Safety notice: Zero detected warnings never guarantee a project is safe. Always verify contracts and domains independently.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberSignal
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onAnalyzePendingDiscoveries,
                            enabled = !state.isAnalyzing,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SignalEmerald,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.weight(1f).testTag("analyze_discoveries_btn")
                        ) {
                            if (state.isAnalyzing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.Refresh, contentDescription = "Analyze pending discoveries", modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(if (state.isAnalyzing) "Analyzing..." else "Analyze New")
                        }
                        OutlinedButton(
                            onClick = onOpenComparison,
                            enabled = state.selectedComparisonIds.size >= 2 || state.totalAnalyzed >= 2,
                            modifier = Modifier.weight(1f).testTag("compare_projects_btn")
                        ) {
                            Icon(Icons.Filled.CompareArrows, contentDescription = "Compare selected", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (state.selectedComparisonIds.isEmpty()) "Compare"
                                else "Compare (${state.selectedComparisonIds.size}/5)"
                            )
                        }
                    }

                    if (state.projects.isNotEmpty()) {
                        Text(
                            text = "Quick Analyze from Hunter",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.projects.take(6).forEach { proj ->
                                OutlinedButton(
                                    onClick = { onAnalyzeProject(proj.id) },
                                    enabled = !state.isAnalyzing
                                ) {
                                    Text(proj.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Risk Filter Chips
        item {
            SectionHeader(
                title = "Analysis Reports",
                badge = "${state.filteredLatest.size}",
                badgeColor = IntelCyan,
                trailing = {
                    state.latestAnalysis?.let { latest ->
                        Text(
                            text = "Last: ${Formatters.dateTime(latest.analyzedAtMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RiskClassification.entries.forEach { risk ->
                    FilterChip(
                        selected = state.riskFilter == risk,
                        onClick = { onRiskFilterChange(risk) },
                        label = { Text(risk.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        if (state.filteredLatest.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.Analytics,
                    title = "No analysis reports yet",
                    message = "Tap Analyze New for Social Scanner discoveries or pick a Hunter project above to run the 100-point scoring and scam detection engine."
                )
            }
        } else {
            items(state.filteredLatest, key = { "analysis_${it.id}" }) { analysis ->
                val isSelected = state.selectedComparisonIds.contains(analysis.id)
                AnalysisSummaryCard(
                    analysis = analysis,
                    isSelectedForCompare = isSelected,
                    onOpen = { onOpenDetail(analysis.id) },
                    onToggleCompare = { onToggleCompare(analysis.id) },
                    onDelete = { onDeleteAnalysis(analysis) }
                )
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun AnalysisSummaryCard(
    analysis: ProjectAnalysis,
    isSelectedForCompare: Boolean,
    onOpen: () -> Unit,
    onToggleCompare: () -> Unit,
    onDelete: () -> Unit
) {
    val riskColor = riskColorFor(analysis.riskClassification)
    val recColor = recommendationColorFor(analysis.recommendationLevel)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() }
            .testTag("analysis_card_${analysis.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (isSelectedForCompare) IntelCyan else riskColor.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    StatusPill(text = analysis.riskClassification.label, color = riskColor)
                    StatusPill(text = analysis.recommendationLevel.label, color = recColor, dot = false)
                }
                Text(
                    text = analysis.overallScore?.let { "$it/100" } ?: "UNKNOWN",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = if (analysis.overallScore != null) recColor else PulseViolet
                )
            }

            Text(
                text = analysis.projectName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "Chain: ${analysis.blockchain} • Confidence: ${analysis.confidenceLevel.label} (${analysis.maxScoredWeight}/100 wt) • ${analysis.dataFreshness.label}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = isSelectedForCompare,
                        onCheckedChange = { onToggleCompare() },
                        modifier = Modifier.testTag("compare_checkbox_${analysis.id}")
                    )
                    Text("Compare", style = MaterialTheme.typography.labelSmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onOpen) {
                        Text("Report", color = IntelCyan)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete analysis", tint = CoralRisk, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}
