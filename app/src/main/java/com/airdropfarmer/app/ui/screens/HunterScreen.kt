package com.airdropfarmer.app.ui.screens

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.airdropfarmer.app.data.local.CurrencyOption
import com.airdropfarmer.app.data.local.RiskStatus
import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.ui.components.EmptyStatePanel
import com.airdropfarmer.app.ui.components.Formatters
import com.airdropfarmer.app.ui.components.SafeUrlWarningDialog
import com.airdropfarmer.app.ui.components.SemanticColors
import com.airdropfarmer.app.ui.components.StatusPill
import com.airdropfarmer.app.ui.theme.AmberSignal
import com.airdropfarmer.app.ui.theme.CoralRisk
import com.airdropfarmer.app.ui.theme.IntelCyan
import com.airdropfarmer.app.ui.theme.MonoFontFamily
import com.airdropfarmer.app.ui.theme.SignalEmerald
import com.airdropfarmer.app.ui.viewmodel.HunterUiState

@Composable
fun HunterScreen(
    state: HunterUiState,
    onQueryChange: (String) -> Unit,
    onToggleBlockchain: (String?) -> Unit,
    onToggleRisk: (RiskStatus?) -> Unit,
    onToggleFollowedOnly: () -> Unit,
    onClearFilters: () -> Unit,
    onSaveProject: (AirdropProject) -> Unit,
    onUpdateProject: (AirdropProject) -> Unit,
    onDeleteProject: (AirdropProject) -> Unit,
    onToggleFollowed: (AirdropProject) -> Unit,
    onToggleActive: (AirdropProject) -> Unit,
    onOpenScanner: () -> Unit = {},
    onAnalyzeProject: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showEditor by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<AirdropProject?>(null) }
    var deletingProject by remember { mutableStateOf<AirdropProject?>(null) }
    var pendingUrl by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingProject = null; showEditor = true },
                containerColor = SignalEmerald,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_project_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add airdrop project")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Top Header & Search
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Airdrop Hunter",
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "Discover, filter & manage farming campaigns locally",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onOpenScanner,
                        modifier = Modifier.testTag("hunter_open_scanner_btn")
                    ) {
                        Icon(
                            Icons.Filled.Radar,
                            contentDescription = "Open Social Scanner",
                            tint = SignalEmerald
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = state.filter.query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Search project, chain, category, source...") },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = "Search campaigns")
                    },
                    trailingIcon = {
                        if (state.filter.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("hunter_search_input")
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Filter Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = state.filter.followedOnly,
                        onClick = onToggleFollowedOnly,
                        label = { Text("Followed") },
                        modifier = Modifier.testTag("filter_followed_chip")
                    )
                    RiskStatus.entries.forEach { risk ->
                        FilterChip(
                            selected = state.filter.riskStatus == risk,
                            onClick = { onToggleRisk(risk) },
                            label = { Text(risk.label) }
                        )
                    }
                    state.allBlockchains.forEach { chain ->
                        FilterChip(
                            selected = state.filter.blockchain == chain,
                            onClick = { onToggleBlockchain(chain) },
                            label = { Text(chain) }
                        )
                    }
                    val hasFilter = state.filter.blockchain != null ||
                        state.filter.riskStatus != null ||
                        state.filter.followedOnly ||
                        state.filter.query.isNotBlank()
                    if (hasFilter) {
                        TextButton(onClick = onClearFilters) {
                            Text("Reset", color = CoralRisk)
                        }
                    }
                }
            }

            if (state.projects.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Filled.Explore,
                    title = "No matching airdrop projects",
                    message = "Adjust filters or tap + to add a new project into Room SQLite.",
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp, bottom = 88.dp, top = 4.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.projects, key = { it.id }) { project ->
                        HunterProjectCard(
                            project = project,
                            currency = state.settings.currency,
                            onEdit = { editingProject = project; showEditor = true },
                            onDelete = { deletingProject = project },
                            onToggleFollowed = { onToggleFollowed(project) },
                            onToggleActive = { onToggleActive(project) },
                            onAnalyze = { onAnalyzeProject(project.id) },
                            onOpenLink = { pendingUrl = project.officialUrl }
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        ProjectEditorDialog(
            initial = editingProject,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                if (editingProject == null) onSaveProject(updated) else onUpdateProject(updated)
                showEditor = false
            }
        )
    }

    deletingProject?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingProject = null },
            title = { Text("Delete Project?") },
            text = {
                Text("Delete ${target.name} and its linked tasks, schedules, rewards, and expenses from local storage?")
            },
            confirmButton = {
                TextButton(
                    onClick = { onDeleteProject(target); deletingProject = null }
                ) {
                    Text("Delete", color = CoralRisk)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingProject = null }) { Text("Cancel") }
            }
        )
    }

    SafeUrlWarningDialog(pendingUrl = pendingUrl, onDismiss = { pendingUrl = null })
}

@Composable
private fun HunterProjectCard(
    project: AirdropProject,
    currency: CurrencyOption,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleFollowed: () -> Unit,
    onToggleActive: () -> Unit,
    onAnalyze: () -> Unit,
    onOpenLink: () -> Unit
) {
    val riskColor = SemanticColors.risk(project.riskStatus.name)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
            .testTag("project_card_${project.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (project.isActiveFarming) SignalEmerald.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusPill(text = project.blockchain, color = IntelCyan, dot = false)
                        StatusPill(text = project.riskStatus.label, color = riskColor)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${project.category} • ${project.campaignStatus.label} • Source: ${project.infoSource}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row {
                    IconButton(onClick = onToggleFollowed) {
                        Icon(
                            imageVector = if (project.isFollowed) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (project.isFollowed) "Unfollow project" else "Follow project",
                            tint = if (project.isFollowed) AmberSignal else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onToggleActive) {
                        Icon(
                            imageVector = if (project.isActiveFarming) Icons.Filled.Bolt else Icons.Outlined.Bolt,
                            contentDescription = if (project.isActiveFarming) "Pause active farming" else "Start active farming",
                            tint = if (project.isActiveFarming) SignalEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Est. ${Formatters.money(project.estimatedCostUsd, currency)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Deadline: ${Formatters.shortDate(project.deadlineMillis)} (${Formatters.daysRemaining(project.deadlineMillis)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberSignal
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(
                    progress = { (project.progressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = SignalEmerald,
                    trackColor = MaterialTheme.colorScheme.surface
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${project.progressPercent}%",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = SignalEmerald
                )
            }

            if (project.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = project.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (project.officialUrl.isNotBlank()) {
                    TextButton(onClick = onOpenLink) {
                        Icon(
                            Icons.Filled.OpenInBrowser,
                            contentDescription = "Open official website",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Official")
                    }
                }
                IconButton(
                    onClick = onAnalyze,
                    modifier = Modifier.testTag("analyze_project_${project.id}")
                ) {
                    Icon(
                        Icons.Filled.Analytics,
                        contentDescription = "Analyze project risk and score",
                        tint = SignalEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = "Edit project",
                        tint = IntelCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete project",
                        tint = CoralRisk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
