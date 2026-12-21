package com.airdropfarmer.app.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.airdropfarmer.app.data.local.ScoringFactorType
import com.airdropfarmer.app.ui.components.EmptyStatePanel
import com.airdropfarmer.app.ui.components.Formatters
import com.airdropfarmer.app.ui.theme.IntelCyan
import com.airdropfarmer.app.ui.theme.MonoFontFamily
import com.airdropfarmer.app.ui.theme.PulseViolet
import com.airdropfarmer.app.ui.theme.SignalEmerald
import com.airdropfarmer.app.ui.viewmodel.AnalystUiState
import com.airdropfarmer.app.ui.viewmodel.ComparisonColumn

@Composable
fun ProjectComparisonScreen(
    state: AnalystUiState,
    onBack: () -> Unit,
    onToggleSelection: (Long) -> Unit,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    val columns = state.comparisonColumns

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("comparison_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text("Project Comparison", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Select up to 5 analyzed projects",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (state.selectedComparisonIds.isNotEmpty()) {
                    TextButton(onClick = onClearSelection) { Text("Clear", color = IntelCyan) }
                }
            }
        }

        // Selector chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.latestPerSubject.forEach { analysis ->
                    val selected = state.selectedComparisonIds.contains(analysis.id)
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleSelection(analysis.id) },
                        label = { Text(analysis.projectName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.testTag("compare_chip_${analysis.id}")
                    )
                }
            }
        }

        if (columns.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.CompareArrows,
                    title = "Pick 2–5 projects to compare",
                    message = "Select analyzed projects above to compare scores, risk levels, developer/community signals, funding evidence, cost, deadlines, and confidence side by side."
                )
            }
        } else {
            item {
                val rows: List<Pair<String, (ComparisonColumn) -> String>> = listOf(
                    "AI Score" to { col -> col.analysis.overallScore?.let { "$it/100" } ?: "UNKNOWN" },
                    "Risk Level" to { col -> col.analysis.riskClassification.label },
                    "Recommendation" to { col -> col.analysis.recommendationLevel.label },
                    "Dev Activity" to { col -> factorText(col, ScoringFactorType.DEVELOPER_ACTIVITY) },
                    "Community" to { col -> factorText(col, ScoringFactorType.COMMUNITY_ACTIVITY) },
                    "Funding Evidence" to { col -> factorText(col, ScoringFactorType.FUNDING_INVESTORS) },
                    "Blockchain Activity" to { col -> factorText(col, ScoringFactorType.BLOCKCHAIN_ACTIVITY) },
                    "Farming Cost" to { col -> col.analysis.estimatedCostUsd?.let { "$${"%.2f".format(it)}" } ?: "Unknown" },
                    "Deadline" to { col -> Formatters.shortDate(col.analysis.deadlineMillis) },
                    "Task Difficulty" to { col -> col.analysis.taskDifficulty },
                    "Data Confidence" to { col -> "${col.analysis.confidenceLevel.label} (${col.analysis.maxScoredWeight}/100)" }
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Header row
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Dimension",
                                style = MaterialTheme.typography.labelLarge,
                                color = IntelCyan,
                                modifier = Modifier.width(132.dp)
                            )
                            columns.forEach { col ->
                                Text(
                                    text = col.analysis.projectName,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = SignalEmerald,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.width(132.dp).padding(horizontal = 4.dp)
                                )
                            }
                        }

                        rows.forEach { (label, valueProvider) ->
                            Row(
                                modifier = Modifier.padding(vertical = 4.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(132.dp)
                                )
                                columns.forEach { col ->
                                    val value = valueProvider(col)
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                        color = if (value.startsWith("UNKNOWN") || value == "Unknown") PulseViolet
                                        else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.width(132.dp).padding(horizontal = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

private fun factorText(col: ComparisonColumn, type: ScoringFactorType): String {
    val factor = col.scoresByFactor[type] ?: return "UNKNOWN"
    return factor.score?.let { "$it/${factor.weight}" } ?: "UNKNOWN"
}
