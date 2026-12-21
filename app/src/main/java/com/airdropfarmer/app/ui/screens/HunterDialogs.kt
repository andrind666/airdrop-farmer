package com.airdropfarmer.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.airdropfarmer.app.data.local.CampaignStatus
import com.airdropfarmer.app.data.local.RiskStatus
import com.airdropfarmer.app.data.local.entity.AirdropProject

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectEditorDialog(
    initial: AirdropProject?,
    onDismiss: () -> Unit,
    onSave: (AirdropProject) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var blockchain by remember { mutableStateOf(initial?.blockchain ?: "Ethereum") }
    var category by remember { mutableStateOf(initial?.category ?: "Layer 2") }
    var infoSource by remember { mutableStateOf(initial?.infoSource ?: "Official Docs") }
    var officialUrl by remember { mutableStateOf(initial?.officialUrl ?: "") }
    var estimatedCost by remember { mutableStateOf(initial?.estimatedCostUsd?.toString() ?: "0") }
    var deadlineDays by remember {
        mutableStateOf(
            initial?.deadlineMillis?.let {
                ((it - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(1L).toString()
            } ?: "30"
        )
    }
    var campaignStatus by remember { mutableStateOf(initial?.campaignStatus ?: CampaignStatus.DISCOVERED) }
    var riskStatus by remember { mutableStateOf(initial?.riskStatus ?: RiskStatus.MEDIUM) }
    var isFollowed by remember { mutableStateOf(initial?.isFollowed ?: true) }
    var isActiveFarming by remember { mutableStateOf(initial?.isActiveFarming ?: false) }
    var progress by remember { mutableFloatStateOf((initial?.progressPercent ?: 0).toFloat()) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (initial == null) "Add Airdrop Project" else "Manage Project")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; showError = false },
                    label = { Text("Project Name *") },
                    isError = showError,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("project_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = blockchain,
                        onValueChange = { blockchain = it },
                        label = { Text("Blockchain") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = estimatedCost,
                        onValueChange = { estimatedCost = it },
                        label = { Text("Est. Cost (USD)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = deadlineDays,
                        onValueChange = { deadlineDays = it },
                        label = { Text("Deadline (Days)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = infoSource,
                    onValueChange = { infoSource = it },
                    label = { Text("Source (Docs / X / Research)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = officialUrl,
                    onValueChange = { officialUrl = it },
                    label = { Text("Official Link (https://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Campaign Status", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CampaignStatus.entries.forEach { st ->
                        FilterChip(
                            selected = campaignStatus == st,
                            onClick = { campaignStatus = st },
                            label = { Text(st.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text("Risk Status", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RiskStatus.entries.forEach { rk ->
                        FilterChip(
                            selected = riskStatus == rk,
                            onClick = { riskStatus = rk },
                            label = { Text(rk.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Follow Project", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isFollowed, onCheckedChange = { isFollowed = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Active Farming", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isActiveFarming, onCheckedChange = { isActiveFarming = it })
                }

                Column {
                    Text(
                        "Farming Progress: ${progress.toInt()}%",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = progress,
                        onValueChange = { progress = it },
                        valueRange = 0f..100f
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Personal Farming Notes") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        showError = true
                        return@Button
                    }
                    val days = deadlineDays.toLongOrNull()
                    val deadlineMillis = if (days != null && days > 0) {
                        System.currentTimeMillis() + days * 86_400_000L
                    } else initial?.deadlineMillis
                    onSave(
                        (initial ?: AirdropProject(name = name.trim(), blockchain = blockchain.trim(), category = category.trim()))
                            .copy(
                                name = name.trim(),
                                blockchain = blockchain.trim().ifEmpty { "Unknown" },
                                category = category.trim().ifEmpty { "General" },
                                campaignStatus = campaignStatus,
                                riskStatus = riskStatus,
                                infoSource = infoSource.trim().ifEmpty { "Manual" },
                                officialUrl = officialUrl.trim(),
                                estimatedCostUsd = estimatedCost.toDoubleOrNull() ?: 0.0,
                                deadlineMillis = deadlineMillis,
                                isFollowed = isFollowed,
                                isActiveFarming = isActiveFarming,
                                progressPercent = progress.toInt(),
                                notes = notes.trim()
                            )
                    )
                },
                modifier = Modifier.testTag("save_project_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
