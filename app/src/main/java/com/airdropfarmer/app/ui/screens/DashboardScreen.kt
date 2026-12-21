package com.airdropfarmer.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.data.local.entity.CheckInSchedule
import com.airdropfarmer.app.ui.components.EmptyStatePanel
import com.airdropfarmer.app.ui.components.Formatters
import com.airdropfarmer.app.ui.components.GlassStatCard
import com.airdropfarmer.app.ui.components.PortfolioProfitChart
import com.airdropfarmer.app.ui.components.SectionHeader
import com.airdropfarmer.app.ui.components.StatusPill
import com.airdropfarmer.app.ui.theme.AmberSignal
import com.airdropfarmer.app.ui.theme.CoralRisk
import com.airdropfarmer.app.ui.theme.IntelCyan
import com.airdropfarmer.app.ui.theme.MonoFontFamily
import com.airdropfarmer.app.ui.theme.PulseViolet
import com.airdropfarmer.app.ui.theme.SignalEmerald
import com.airdropfarmer.app.ui.viewmodel.DashboardUiState

@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onRefreshPrices: () -> Unit,
    onQuickCheckIn: (CheckInSchedule) -> Unit,
    onNavigateHunter: () -> Unit,
    onNavigateTasks: () -> Unit,
    onNavigateTracker: () -> Unit,
    onNavigateScanner: () -> Unit = {},
    onNavigateAnalyst: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currency = state.settings.currency
    val netColor = if (state.netProfitUsd >= 0) SignalEmerald else CoralRisk

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Brand Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusPill(text = "PHASE 3 • AI ANALYST", color = SignalEmerald)
                        Spacer(modifier = Modifier.width(6.dp))
                        StatusPill(text = "ROOM DB", color = IntelCyan, dot = false)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "AI Airdrop Farmer",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Crypto Intelligence Command Center",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onRefreshPrices,
                    modifier = Modifier.testTag("refresh_prices_button")
                ) {
                    if (state.isRefreshingPrices) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = SignalEmerald
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh public reference market prices",
                            tint = IntelCyan
                        )
                    }
                }
            }
        }

        // Optional Live Public Price Ticker (only shown if fetched successfully)
        if (state.referencePrices.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "REF",
                            style = MaterialTheme.typography.labelSmall,
                            color = IntelCyan
                        )
                        state.referencePrices.entries.forEach { (sym, price) ->
                            Text(
                                text = "$sym ${Formatters.money(price, currency)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Hero Net Profit & Portfolio Chart Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hero_profit_card"),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, netColor.copy(alpha = 0.35f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    netColor.copy(alpha = 0.12f),
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    IntelCyan.copy(alpha = 0.06f)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "NET FARMING PROFIT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(
                                onClick = onNavigateTracker,
                                modifier = Modifier.testTag("hero_open_tracker_btn")
                            ) {
                                Text("Details", color = SignalEmerald)
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Open Profit Tracker",
                                    tint = SignalEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = Formatters.money(state.netProfitUsd, currency, showSign = true),
                            style = MaterialTheme.typography.displaySmall.copy(fontFamily = MonoFontFamily),
                            fontWeight = FontWeight.Bold,
                            color = netColor
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(7.dp).clip(CircleShape).background(SignalEmerald))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    "Rewards ${Formatters.money(state.totalRewardUsd, currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(7.dp).clip(CircleShape).background(CoralRisk))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    "Cost ${Formatters.money(state.totalExpenseUsd, currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        PortfolioProfitChart(points = state.profitCurve, lineColor = netColor)
                    }
                }
            }
        }

        // Phase 2 Social Scanner Engine Entry Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateScanner() }
                    .testTag("dashboard_open_scanner_card"),
                shape = RoundedCornerShape(18.dp),
                color = PulseViolet.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, PulseViolet.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PulseViolet.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Radar, contentDescription = "Social Scanner", tint = PulseViolet)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Social Scanner Engine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "GitHub, Reddit, RSS & official bot APIs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open Social Scanner",
                        tint = PulseViolet
                    )
                }
            }
        }

        // Phase 3 AI Airdrop Analyst & Scam Detection Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigateAnalyst() }
                    .testTag("dashboard_open_analyst_card"),
                shape = RoundedCornerShape(18.dp),
                color = SignalEmerald.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, SignalEmerald.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SignalEmerald.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = "AI Analyst & Scam Detection", tint = SignalEmerald)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("AI Analyst & Scam Engine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "100-pt scoring, phishing checks & project compare",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open AI Analyst",
                        tint = SignalEmerald
                    )
                }
            }
        }

        // 8 Required KPI Stat Cards (4 balanced 2-column rows)
        item {
            SectionHeader(title = "Intelligence Overview", badge = "LIVE SQLITE", badgeColor = IntelCyan)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassStatCard(
                        title = "Discovered",
                        value = "${state.totalDiscovered}",
                        subtitle = "Airdrop campaigns",
                        icon = Icons.Filled.Explore,
                        accent = IntelCyan,
                        modifier = Modifier.weight(1f).clickable { onNavigateHunter() }
                    )
                    GlassStatCard(
                        title = "Followed",
                        value = "${state.totalFollowed}",
                        subtitle = "In watchlist",
                        icon = Icons.Filled.Star,
                        accent = AmberSignal,
                        modifier = Modifier.weight(1f).clickable { onNavigateHunter() }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassStatCard(
                        title = "Active Farming",
                        value = "${state.activeFarming}",
                        subtitle = "Ongoing cycles",
                        icon = Icons.Filled.Bolt,
                        accent = SignalEmerald,
                        modifier = Modifier.weight(1f).clickable { onNavigateHunter() }
                    )
                    GlassStatCard(
                        title = "Eligible",
                        value = "${state.eligibleProjects}",
                        subtitle = "Verified claims",
                        icon = Icons.Filled.Verified,
                        accent = SignalEmerald,
                        modifier = Modifier.weight(1f).clickable { onNavigateTracker() }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassStatCard(
                        title = "Completed Tasks",
                        value = "${state.completedTasks}",
                        subtitle = "Executed actions",
                        icon = Icons.Filled.CheckCircle,
                        accent = PulseViolet,
                        modifier = Modifier.weight(1f).clickable { onNavigateTasks() }
                    )
                    GlassStatCard(
                        title = "Pending Tasks",
                        value = "${state.pendingTasks}",
                        subtitle = "Awaiting action",
                        icon = Icons.Filled.HourglassTop,
                        accent = AmberSignal,
                        modifier = Modifier.weight(1f).clickable { onNavigateTasks() }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassStatCard(
                        title = "Total Reward",
                        value = Formatters.money(state.totalRewardUsd, currency),
                        subtitle = "Estimated value",
                        icon = Icons.Filled.Payments,
                        accent = SignalEmerald,
                        modifier = Modifier.weight(1f).clickable { onNavigateTracker() }
                    )
                    GlassStatCard(
                        title = "Expenses",
                        value = Formatters.money(state.totalExpenseUsd, currency),
                        subtitle = "Gas, bridge, swap",
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        accent = CoralRisk,
                        modifier = Modifier.weight(1f).clickable { onNavigateTracker() }
                    )
                }
            }
        }

        // Upcoming Check-In Reminders
        item {
            SectionHeader(
                title = "Upcoming Check-Ins",
                badge = "WORKMANAGER",
                badgeColor = SignalEmerald,
                trailing = {
                    TextButton(onClick = onNavigateTasks) {
                        Text("All", color = IntelCyan)
                    }
                }
            )
        }

        if (state.upcomingCheckIns.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.Alarm,
                    title = "No active check-in schedules",
                    message = "Add a Daily, Weekly, or Custom reminder in the Tasks tab."
                )
            }
        } else {
            items(state.upcomingCheckIns, key = { "dash_chk_${it.id}" }) { schedule ->
                DashboardCheckInRow(
                    schedule = schedule,
                    projectName = state.projectNames[schedule.projectId] ?: "Campaign",
                    onComplete = { onQuickCheckIn(schedule) }
                )
            }
        }

        // Active Farming Progress
        item {
            SectionHeader(
                title = "Active Farming",
                trailing = {
                    TextButton(onClick = onNavigateHunter) {
                        Text("Manage", color = IntelCyan)
                    }
                }
            )
        }

        if (state.activeProjects.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Filled.AccountBalanceWallet,
                    title = "No active farming projects",
                    message = "Mark a project as Active Farming in Hunter to track progress here."
                )
            }
        } else {
            items(state.activeProjects, key = { "dash_proj_${it.id}" }) { project ->
                ActiveProjectProgressCard(
                    project = project,
                    onClick = onNavigateHunter
                )
            }
        }

        // Security Notice Banner
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = IntelCyan.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, IntelCyan.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = "Local Security Guarantee",
                        tint = IntelCyan,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "100% Local & Non-Custodial: Room SQLite only. Zero Firebase. Private keys and seed phrases are never stored.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DashboardCheckInRow(
    schedule: CheckInSchedule,
    projectName: String,
    onComplete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = schedule.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$projectName • ${schedule.frequency.label} • Streak ${schedule.streakCount}d",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Next: ${Formatters.dateTime(schedule.nextDueMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = IntelCyan
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onComplete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SignalEmerald,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("quick_checkin_${schedule.id}")
            ) {
                Text("Check In", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun ActiveProjectProgressCard(
    project: AirdropProject,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${project.blockchain} • ${project.category} • ${Formatters.daysRemaining(project.deadlineMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "${project.progressPercent}%",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                    color = SignalEmerald
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (project.progressPercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = SignalEmerald,
                trackColor = MaterialTheme.colorScheme.surface
            )
        }
    }
}
