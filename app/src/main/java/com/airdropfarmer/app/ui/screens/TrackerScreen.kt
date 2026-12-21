package com.airdropfarmer.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.airdropfarmer.app.data.local.ClaimStatus
import com.airdropfarmer.app.data.local.EligibilityStatus
import com.airdropfarmer.app.data.local.ExpenseCategory
import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.data.local.entity.AirdropReward
import com.airdropfarmer.app.data.local.entity.FarmingExpense
import com.airdropfarmer.app.ui.components.EmptyStatePanel
import com.airdropfarmer.app.ui.components.ExpenseBreakdownRow
import com.airdropfarmer.app.ui.components.Formatters
import com.airdropfarmer.app.ui.components.SectionHeader
import com.airdropfarmer.app.ui.components.SemanticColors
import com.airdropfarmer.app.ui.components.StatusPill
import com.airdropfarmer.app.ui.theme.AmberSignal
import com.airdropfarmer.app.ui.theme.CoralRisk
import com.airdropfarmer.app.ui.theme.IntelCyan
import com.airdropfarmer.app.ui.theme.MonoFontFamily
import com.airdropfarmer.app.ui.theme.PulseViolet
import com.airdropfarmer.app.ui.theme.SignalEmerald
import com.airdropfarmer.app.ui.viewmodel.TrackerUiState

@Composable
fun TrackerScreen(
    state: TrackerUiState,
    onSaveReward: (AirdropReward) -> Unit,
    onDeleteReward: (AirdropReward) -> Unit,
    onSaveExpense: (FarmingExpense) -> Unit,
    onDeleteExpense: (FarmingExpense) -> Unit,
    modifier: Modifier = Modifier
) {
    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Results, 1 = Profit & Expenses
    var showRewardDialog by remember { mutableStateOf(false) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    val currency = state.settings.currency
    val netColor = if (state.netProfitUsd >= 0) SignalEmerald else CoralRisk

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (state.projects.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { if (tabIndex == 0) showRewardDialog = true else showExpenseDialog = true },
                    containerColor = SignalEmerald,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_tracker_entry_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = if (tabIndex == 0) "Record reward" else "Log expense")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Result & Profit Tracker", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Eligibility, allocations, claims, gas fees & net ROI",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = tabIndex == 0,
                        onClick = { tabIndex = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("results_subtab_btn")
                    ) { Text("Results (${state.rewards.size})") }
                    SegmentedButton(
                        selected = tabIndex == 1,
                        onClick = { tabIndex = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("profit_subtab_btn")
                    ) { Text("Profit & Costs") }
                }
            }

            if (tabIndex == 0) {
                if (state.rewards.isEmpty()) {
                    EmptyStatePanel(
                        icon = Icons.Filled.Payments,
                        title = "No airdrop results recorded",
                        message = "Tap + to track eligibility, token allocation, claim status, and tx hash.",
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.rewards, key = { it.id }) { reward ->
                            val eligColor = SemanticColors.eligibility(reward.eligibilityStatus.name)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(text = reward.eligibilityStatus.label, color = eligColor)
                                            StatusPill(text = reward.claimStatus.label, color = IntelCyan, dot = false)
                                        }
                                        IconButton(onClick = { onDeleteReward(reward) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete reward record", tint = CoralRisk, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Text(
                                        text = state.projectNames[reward.projectId] ?: "Project",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Alloc: ${reward.allocationAmount} ${reward.tokenSymbol.ifBlank { "TOK" }}",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Text(
                                            text = Formatters.money(reward.estimatedUsdValue, currency),
                                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                            fontWeight = FontWeight.Bold,
                                            color = SignalEmerald
                                        )
                                    }
                                    Text(
                                        text = "Received: ${reward.receivedAmount} ${reward.tokenSymbol}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (reward.transactionHash.isNotBlank()) {
                                        Text(
                                            text = "Tx: ${reward.transactionHash}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IntelCyan,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, netColor.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("NET PROFIT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = Formatters.money(state.netProfitUsd, currency, showSign = true),
                                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = MonoFontFamily),
                                    color = netColor
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Rewards: ${Formatters.money(state.totalRewardUsd, currency)}", style = MaterialTheme.typography.labelMedium, color = SignalEmerald)
                                    Text("Expenses: ${Formatters.money(state.totalExpenseUsd, currency)}", style = MaterialTheme.typography.labelMedium, color = CoralRisk)
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                ExpenseBreakdownRow(
                                    items = listOf(
                                        Triple("Gas", state.gasTotal, AmberSignal),
                                        Triple("Bridge", state.bridgeTotal, IntelCyan),
                                        Triple("Swap", state.swapTotal, PulseViolet),
                                        Triple("Other", state.otherTotal, CoralRisk)
                                    ),
                                    valueFormatter = { Formatters.money(it, currency) }
                                )
                            }
                        }
                    }

                    item {
                        SectionHeader(title = "Expense Ledger", badge = "${state.expenses.size}", badgeColor = CoralRisk)
                    }

                    if (state.expenses.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.AutoMirrored.Filled.ReceiptLong,
                                title = "No expenses logged",
                                message = "Tap + to log gas, bridge, swap, or other farming fees."
                            )
                        }
                    } else {
                        items(state.expenses, key = { "exp_${it.id}" }) { exp ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(text = exp.category.label, color = CoralRisk, dot = false)
                                            Text(
                                                text = state.projectNames[exp.projectId] ?: "Project",
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = exp.description.ifBlank { exp.nativeAmount.ifBlank { "Farming expense" } },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = Formatters.shortDate(exp.spentAtMillis) +
                                                if (exp.transactionHash.isNotBlank()) " • ${exp.transactionHash}" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IntelCyan
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "-${Formatters.money(exp.amountUsd, currency)}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                            color = CoralRisk
                                        )
                                        IconButton(onClick = { onDeleteExpense(exp) }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete expense", tint = CoralRisk, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRewardDialog) {
        AddRewardDialog(
            projects = state.projects,
            onDismiss = { showRewardDialog = false },
            onSave = { r -> onSaveReward(r); showRewardDialog = false }
        )
    }

    if (showExpenseDialog) {
        AddExpenseDialog(
            projects = state.projects,
            onDismiss = { showExpenseDialog = false },
            onSave = { e -> onSaveExpense(e); showExpenseDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddRewardDialog(
    projects: List<AirdropProject>,
    onDismiss: () -> Unit,
    onSave: (AirdropReward) -> Unit
) {
    var selectedProjectId by remember { mutableStateOf(projects.first().id) }
    var eligibility by remember { mutableStateOf(EligibilityStatus.ELIGIBLE) }
    var claimStatus by remember { mutableStateOf(ClaimStatus.UNCLAIMED) }
    var symbol by remember { mutableStateOf("") }
    var allocation by remember { mutableStateOf("0") }
    var received by remember { mutableStateOf("0") }
    var estUsd by remember { mutableStateOf("0") }
    var txHash by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Airdrop Result") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Project", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    projects.take(6).forEach { p ->
                        FilterChip(
                            selected = selectedProjectId == p.id,
                            onClick = { selectedProjectId = p.id },
                            label = { Text(p.name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text("Eligibility Status", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EligibilityStatus.entries.forEach { el ->
                        FilterChip(selected = eligibility == el, onClick = { eligibility = el }, label = { Text(el.label) })
                    }
                }
                Text("Claim Status", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClaimStatus.entries.forEach { cs ->
                        FilterChip(selected = claimStatus == cs, onClick = { claimStatus = cs }, label = { Text(cs.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = symbol, onValueChange = { symbol = it }, label = { Text("Token") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = allocation, onValueChange = { allocation = it }, label = { Text("Allocation") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = received, onValueChange = { received = it }, label = { Text("Received") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = estUsd, onValueChange = { estUsd = it }, label = { Text("Est. USD") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = txHash, onValueChange = { txHash = it }, label = { Text("Transaction Hash (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    AirdropReward(
                        projectId = selectedProjectId,
                        eligibilityStatus = eligibility,
                        tokenSymbol = symbol.trim().uppercase(),
                        allocationAmount = allocation.toDoubleOrNull() ?: 0.0,
                        claimStatus = claimStatus,
                        receivedAmount = received.toDoubleOrNull() ?: 0.0,
                        estimatedUsdValue = estUsd.toDoubleOrNull() ?: 0.0,
                        transactionHash = txHash.trim()
                    )
                )
            }) { Text("Save Result") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddExpenseDialog(
    projects: List<AirdropProject>,
    onDismiss: () -> Unit,
    onSave: (FarmingExpense) -> Unit
) {
    var selectedProjectId by remember { mutableStateOf(projects.first().id) }
    var category by remember { mutableStateOf(ExpenseCategory.GAS) }
    var amountUsd by remember { mutableStateOf("") }
    var nativeAmount by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var txHash by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Farming Expense") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Project", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    projects.take(6).forEach { p ->
                        FilterChip(
                            selected = selectedProjectId == p.id,
                            onClick = { selectedProjectId = p.id },
                            label = { Text(p.name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text("Expense Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.label) })
                    }
                }
                OutlinedTextField(
                    value = amountUsd,
                    onValueChange = { amountUsd = it; error = false },
                    label = { Text("Amount USD *") },
                    isError = error,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = nativeAmount, onValueChange = { nativeAmount = it }, label = { Text("Native Token (e.g. 0.004 ETH)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = txHash, onValueChange = { txHash = it }, label = { Text("Tx Hash (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val usd = amountUsd.toDoubleOrNull()
                if (usd == null || usd < 0.0) { error = true; return@Button }
                onSave(
                    FarmingExpense(
                        projectId = selectedProjectId,
                        category = category,
                        amountUsd = usd,
                        nativeAmount = nativeAmount.trim(),
                        description = description.trim(),
                        transactionHash = txHash.trim()
                    )
                )
            }) { Text("Save Expense") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
