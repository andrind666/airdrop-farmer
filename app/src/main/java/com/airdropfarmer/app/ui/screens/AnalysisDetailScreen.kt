package com.airdropfarmer.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.airdropfarmer.app.data.local.entity.ProjectAnalysis
import com.airdropfarmer.app.data.local.entity.ProjectEvidence
import com.airdropfarmer.app.data.local.entity.ProjectScore
import com.airdropfarmer.app.data.local.entity.RiskFinding
import com.airdropfarmer.app.ui.components.EmptyStatePanel
import com.airdropfarmer.app.ui.components.Formatters
import com.airdropfarmer.app.ui.components.SafeUrlWarningDialog
import com.airdropfarmer.app.ui.components.SectionHeader
import com.airdropfarmer.app.ui.components.StatusPill
import com.airdropfarmer.app.ui.theme.AmberSignal
import com.airdropfarmer.app.ui.theme.CoralRisk
import com.airdropfarmer.app.ui.theme.IntelCyan
import com.airdropfarmer.app.ui.theme.MonoFontFamily
import com.airdropfarmer.app.ui.theme.PulseViolet
import com.airdropfarmer.app.ui.theme.SignalEmerald
import com.airdropfarmer.app.ui.viewmodel.AnalysisDetailState

@Composable
fun AnalysisDetailScreen(
    detail: AnalysisDetailState,
    isRefreshing: Boolean,
    onBack: () -> Unit,
    onRefresh: (ProjectAnalysis) -> Unit,
    onSelectHistoryEntry: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    var pendingUrl by remember { mutableStateOf<String?>(null) }

    val analysis = detail.analysis
    if (analysis == null) {
        Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            EmptyStatePanel(
                icon = Icons.Filled.Info,
                title = "Loading report",
                message = "Fetching analysis record from local Room database..."
            )
        }
        return
    }

    val riskColor = riskColorFor(analysis.riskClassification)
    val recColor = recommendationColorFor(analysis.recommendationLevel)
    val missingItems = analysis.missingInfoCsv.split("|").map { it.trim() }.filter { it.isNotEmpty() }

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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("analysis_detail_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column {
                        Text(
                            text = analysis.projectName,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${analysis.blockchain} • ${Formatters.dateTime(analysis.analyzedAtMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = { onRefresh(analysis) },
                    enabled = !isRefreshing,
                    modifier = Modifier.testTag("analysis_refresh_btn")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = "Re-run analysis", tint = SignalEmerald)
                    }
                }
            }
        }

        // Hero Score & Recommendation Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, riskColor.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("OVERALL SCORE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = analysis.overallScore?.let { "$it / 100" } ?: "UNKNOWN",
                                style = MaterialTheme.typography.displaySmall.copy(fontFamily = MonoFontFamily),
                                fontWeight = FontWeight.Bold,
                                color = if (analysis.overallScore != null) recColor else PulseViolet
                            )
                            Text(
                                text = "Evidence coverage: ${analysis.maxScoredWeight}/100 weight • ${analysis.confidenceLevel.label} confidence",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(text = analysis.riskClassification.label, color = riskColor)
                            StatusPill(text = analysis.recommendationLevel.label, color = recColor, dot = false)
                        }
                    }

                    Text(
                        text = analysis.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(text = analysis.providerUsed.displayName, color = IntelCyan, dot = false)
                        StatusPill(text = analysis.dataFreshness.label, color = PulseViolet, dot = false)
                    }

                    if (analysis.websiteUrl.isNotBlank() || analysis.sourceUrl.isNotBlank()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (analysis.websiteUrl.isNotBlank()) {
                                TextButton(onClick = { pendingUrl = analysis.websiteUrl }) {
                                    Icon(Icons.Filled.OpenInBrowser, contentDescription = "Open website", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Website")
                                }
                            }
                            if (analysis.sourceUrl.isNotBlank() && analysis.sourceUrl != analysis.websiteUrl) {
                                TextButton(onClick = { pendingUrl = analysis.sourceUrl }) {
                                    Icon(Icons.Filled.OpenInBrowser, contentDescription = "Open source", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Source")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recommendation Rationale
        detail.recommendation?.let { rec ->
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = recColor.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, recColor.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Recommendation: ${rec.level.label}", style = MaterialTheme.typography.titleMedium, color = recColor)
                        Text(rec.rationale, style = MaterialTheme.typography.bodySmall)
                        Text("Next step: ${rec.suggestedNextStep}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        // Disclaimer
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AmberSignal.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, AmberSignal.copy(alpha = 0.35f))
            ) {
                Text(
                    text = "Important: Absence of automated scam warnings does NOT guarantee safety. Do not enter seed phrases or sign unknown wallet approvals.",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberSignal,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Risk Findings
        item {
            SectionHeader(title = "Risk Findings", badge = "${detail.findings.size}", badgeColor = riskColor)
        }
        if (detail.findings.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "No heuristic risk triggers matched the available metadata. This is NOT a guarantee that the project is safe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(detail.findings, key = { "finding_${it.id}" }) { finding ->
                RiskFindingCard(finding = finding, onOpenUrl = { pendingUrl = it })
            }
        }

        // 8 Factor Breakdown (100 points)
        item {
            SectionHeader(title = "Factor Scores", badge = "100 PT WEIGHTED", badgeColor = IntelCyan)
        }
        items(detail.scores, key = { "score_${it.id}" }) { score ->
            FactorScoreCard(score = score)
        }

        // Supporting Evidence
        item {
            SectionHeader(title = "Supporting Evidence", badge = "${detail.evidence.size}", badgeColor = SignalEmerald)
        }
        items(detail.evidence, key = { "ev_${it.id}" }) { item ->
            EvidenceCard(evidence = item, onOpenUrl = { pendingUrl = it })
        }

        // Missing Information
        if (missingItems.isNotEmpty()) {
            item {
                SectionHeader(title = "Missing Information", badge = "${missingItems.size}", badgeColor = PulseViolet)
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, PulseViolet.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        missingItems.forEach { missing ->
                            Text("• $missing", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Historical Analyses
        if (detail.history.size > 1) {
            item {
                SectionHeader(title = "Analysis History", badge = "${detail.history.size}", badgeColor = IntelCyan)
            }
            items(detail.history, key = { "hist_${it.id}" }) { entry ->
                val isCurrent = entry.id == analysis.id
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectHistoryEntry(entry.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isCurrent) IntelCyan.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (isCurrent) IntelCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.History, contentDescription = "History entry", tint = IntelCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(Formatters.dateTime(entry.analyzedAtMillis), style = MaterialTheme.typography.labelLarge)
                                Text(entry.providerUsed.displayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(
                            text = "${entry.overallScore?.toString() ?: "UNK"} • ${entry.riskClassification.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = riskColorFor(entry.riskClassification)
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    SafeUrlWarningDialog(pendingUrl = pendingUrl, onDismiss = { pendingUrl = null })
}

@Composable
private fun RiskFindingCard(finding: RiskFinding, onOpenUrl: (String) -> Unit) {
    val color = riskColorFor(finding.severity)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Warning, contentDescription = finding.severity.label, tint = color, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(finding.title, style = MaterialTheme.typography.labelLarge, color = color)
                }
                StatusPill(text = finding.severity.label, color = color, dot = false)
            }
            Text(finding.reason, style = MaterialTheme.typography.bodySmall)
            Text("Evidence: ${finding.evidence}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (finding.sourceUrl.isNotBlank()) {
                TextButton(onClick = { onOpenUrl(finding.sourceUrl) }) {
                    Text("Inspect Source URL (Guarded)", color = IntelCyan)
                }
            }
        }
    }
}

@Composable
private fun FactorScoreCard(score: ProjectScore) {
    val progress = if (score.score != null && score.weight > 0) {
        (score.score.toFloat() / score.weight.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val color = when {
        score.score == null -> PulseViolet
        progress >= 0.7f -> SignalEmerald
        progress >= 0.45f -> AmberSignal
        else -> CoralRisk
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(score.factorType.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = score.score?.let { "$it/${score.weight}" } ?: "UNKNOWN (/${score.weight})",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                    color = color
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                color = color,
                trackColor = MaterialTheme.colorScheme.surface
            )
            Text(score.explanation, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = "Evidence: ${score.evidenceSummary} • Confidence: ${score.confidence.label}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EvidenceCard(evidence: ProjectEvidence, onOpenUrl: (String) -> Unit) {
    val badgeColor = if (evidence.isVerifiedFact) SignalEmerald else AmberSignal
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(evidence.category, style = MaterialTheme.typography.labelLarge)
                StatusPill(
                    text = if (evidence.isVerifiedFact) "VERIFIED FACT" else "ESTIMATE / UNVERIFIED",
                    color = badgeColor,
                    dot = false
                )
            }
            Text(evidence.claim, style = MaterialTheme.typography.bodySmall)
            Text("Freshness: ${evidence.freshness.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (evidence.sourceUrl.isNotBlank()) {
                TextButton(onClick = { onOpenUrl(evidence.sourceUrl) }) {
                    Icon(Icons.Filled.OpenInBrowser, contentDescription = "Open evidence URL", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Open Evidence URL")
                }
            }
        }
    }
}
