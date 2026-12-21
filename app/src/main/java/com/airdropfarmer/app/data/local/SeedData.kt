package com.airdropfarmer.app.data.local

import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.data.local.entity.AirdropReward
import com.airdropfarmer.app.data.local.entity.CheckInHistory
import com.airdropfarmer.app.data.local.entity.CheckInSchedule
import com.airdropfarmer.app.data.local.entity.FarmingExpense
import com.airdropfarmer.app.data.local.entity.FarmingTask
import com.airdropfarmer.app.data.local.entity.WalletMetadata

/**
 * Curated Phase 1 starter records so the Crypto Intelligence Dashboard is immediately usable
 * on first launch. Users can edit, delete, or wipe all records from Settings at any time.
 */
object SeedData {
    private const val DAY_MS = 86_400_000L

    fun sampleProjects(now: Long = System.currentTimeMillis()): List<AirdropProject> = listOf(
        AirdropProject(
            name = "Monad Testnet",
            blockchain = "Monad",
            category = "Layer 1",
            campaignStatus = CampaignStatus.ACTIVE,
            deadlineMillis = now + 45 * DAY_MS,
            estimatedCostUsd = 0.0,
            infoSource = "Official Docs",
            officialUrl = "https://www.monad.xyz",
            riskStatus = RiskStatus.LOW,
            isFollowed = true,
            isActiveFarming = true,
            progressPercent = 68,
            notes = "Keep weekly faucet + DEX swaps consistent across testnet epochs.",
            createdAtMillis = now - 14 * DAY_MS,
            updatedAtMillis = now - DAY_MS
        ),
        AirdropProject(
            name = "Linea Surge LXP",
            blockchain = "Linea",
            category = "Layer 2",
            campaignStatus = CampaignStatus.SNAPSHOT_SOON,
            deadlineMillis = now + 12 * DAY_MS,
            estimatedCostUsd = 28.5,
            infoSource = "Community Tracker",
            officialUrl = "https://linea.build",
            riskStatus = RiskStatus.LOW,
            isFollowed = true,
            isActiveFarming = true,
            progressPercent = 84,
            notes = "Verify Proof of Humanity attestation and maintain LP balance.",
            createdAtMillis = now - 30 * DAY_MS,
            updatedAtMillis = now - 2 * DAY_MS
        ),
        AirdropProject(
            name = "Berachain Ecosystem",
            blockchain = "Berachain",
            category = "DeFi / L1",
            campaignStatus = CampaignStatus.ACTIVE,
            deadlineMillis = now + 29 * DAY_MS,
            estimatedCostUsd = 14.0,
            infoSource = "Ecosystem Portal",
            officialUrl = "https://www.berachain.com",
            riskStatus = RiskStatus.LOW,
            isFollowed = true,
            isActiveFarming = true,
            progressPercent = 52,
            notes = "Focus on BGT delegation and governance voting cycles.",
            createdAtMillis = now - 21 * DAY_MS,
            updatedAtMillis = now - 3 * DAY_MS
        ),
        AirdropProject(
            name = "Abstract Chain XP",
            blockchain = "Abstract",
            category = "Consumer L2",
            campaignStatus = CampaignStatus.ACTIVE,
            deadlineMillis = now + 60 * DAY_MS,
            estimatedCostUsd = 19.0,
            infoSource = "X Official Feed",
            officialUrl = "https://www.abs.xyz",
            riskStatus = RiskStatus.MEDIUM,
            isFollowed = true,
            isActiveFarming = false,
            progressPercent = 35,
            notes = "Bridge small ETH amount and complete weekly app discovery quests.",
            createdAtMillis = now - 9 * DAY_MS,
            updatedAtMillis = now - DAY_MS
        ),
        AirdropProject(
            name = "Hyperliquid Season 2",
            blockchain = "Hyperliquid",
            category = "Perp DEX",
            campaignStatus = CampaignStatus.CLAIMABLE,
            deadlineMillis = now + 8 * DAY_MS,
            estimatedCostUsd = 42.0,
            infoSource = "Protocol Forum",
            officialUrl = "https://hyperfoundation.org",
            riskStatus = RiskStatus.LOW,
            isFollowed = true,
            isActiveFarming = false,
            progressPercent = 100,
            notes = "Epoch 1 reward settled. Track Season 2 volume consistency.",
            createdAtMillis = now - 60 * DAY_MS,
            updatedAtMillis = now - DAY_MS
        ),
        AirdropProject(
            name = "Scroll Sessions",
            blockchain = "Scroll",
            category = "zkEVM L2",
            campaignStatus = CampaignStatus.CLAIMABLE,
            deadlineMillis = now + 18 * DAY_MS,
            estimatedCostUsd = 31.0,
            infoSource = "Official Blog",
            officialUrl = "https://scroll.io",
            riskStatus = RiskStatus.LOW,
            isFollowed = true,
            isActiveFarming = false,
            progressPercent = 100,
            notes = "Session marks snapshot verified. Keep wallet record for vesting.",
            createdAtMillis = now - 55 * DAY_MS,
            updatedAtMillis = now - 4 * DAY_MS
        ),
        AirdropProject(
            name = "Eclipse Mainnet",
            blockchain = "Eclipse",
            category = "SVM L2",
            campaignStatus = CampaignStatus.DISCOVERED,
            deadlineMillis = now + 75 * DAY_MS,
            estimatedCostUsd = 22.0,
            infoSource = "GitHub Research",
            officialUrl = "https://www.eclipse.xyz",
            riskStatus = RiskStatus.MEDIUM,
            isFollowed = false,
            isActiveFarming = false,
            progressPercent = 0,
            notes = "Evaluate bridge fees and native DEX liquidity before committing.",
            createdAtMillis = now - 3 * DAY_MS,
            updatedAtMillis = now - 3 * DAY_MS
        ),
        AirdropProject(
            name = "Unverified Yield Drop",
            blockchain = "BNB Chain",
            category = "SocialFi",
            campaignStatus = CampaignStatus.DISCOVERED,
            deadlineMillis = now + 6 * DAY_MS,
            estimatedCostUsd = 5.0,
            infoSource = "Community Tip",
            officialUrl = "",
            riskStatus = RiskStatus.HIGH,
            isFollowed = false,
            isActiveFarming = false,
            progressPercent = 0,
            notes = "Flagged high risk — verify smart contract audits before interacting.",
            createdAtMillis = now - 2 * DAY_MS,
            updatedAtMillis = now - 2 * DAY_MS
        )
    )

    fun sampleTasks(projectIds: List<Long>, now: Long = System.currentTimeMillis()): List<FarmingTask> {
        if (projectIds.size < 6) return emptyList()
        return listOf(
            FarmingTask(
                projectId = projectIds[0],
                title = "Claim Testnet Faucet Tokens",
                instructions = "Claim daily testnet MON allocation using watch-only address check.",
                targetUrl = "https://testnet.monad.xyz",
                deadlineMillis = now + 2 * DAY_MS,
                status = TaskStatus.PENDING,
                method = TaskMethod.ASSISTED
            ),
            FarmingTask(
                projectId = projectIds[0],
                title = "Run RPC Balance Monitor",
                instructions = "Scheduled status check placeholder (Phase 2 RPC automation).",
                targetUrl = "https://www.monad.xyz",
                deadlineMillis = now + 5 * DAY_MS,
                status = TaskStatus.COMPLETED,
                method = TaskMethod.AUTOMATIC,
                completedAtMillis = now - DAY_MS
            ),
            FarmingTask(
                projectId = projectIds[1],
                title = "Complete Proof of Humanity",
                instructions = "Confirm attestation tier on official Linea verification portal.",
                targetUrl = "https://poh.linea.build",
                deadlineMillis = now + 7 * DAY_MS,
                status = TaskStatus.COMPLETED,
                method = TaskMethod.MANUAL,
                completedAtMillis = now - 4 * DAY_MS
            ),
            FarmingTask(
                projectId = projectIds[1],
                title = "Bridge Liquidity Top-Up",
                instructions = "Maintain active L2 DeFi position before snapshot window closes.",
                targetUrl = "https://bridge.linea.build",
                deadlineMillis = now + 10 * DAY_MS,
                status = TaskStatus.IN_PROGRESS,
                method = TaskMethod.MANUAL
            ),
            FarmingTask(
                projectId = projectIds[2],
                title = "Delegate BGT to Validator",
                instructions = "Review validator boost rates and delegate weekly rewards.",
                targetUrl = "https://hub.berachain.com",
                deadlineMillis = now + 4 * DAY_MS,
                status = TaskStatus.PENDING,
                method = TaskMethod.ASSISTED
            ),
            FarmingTask(
                projectId = projectIds[3],
                title = "Check Weekly XP Badge",
                instructions = "Verify weekly streak badge refresh on Abstract portal.",
                targetUrl = "https://www.abs.xyz",
                deadlineMillis = now + 3 * DAY_MS,
                status = TaskStatus.PENDING,
                method = TaskMethod.AUTOMATIC
            ),
            FarmingTask(
                projectId = projectIds[4],
                title = "Archive Season 1 Claim Hash",
                instructions = "Confirm received HYPE tokens and save transaction hash locally.",
                targetUrl = "https://hyperfoundation.org",
                deadlineMillis = now + 8 * DAY_MS,
                status = TaskStatus.COMPLETED,
                method = TaskMethod.MANUAL,
                completedAtMillis = now - 2 * DAY_MS
            )
        )
    }

    fun sampleSchedules(projectIds: List<Long>, now: Long = System.currentTimeMillis()): List<CheckInSchedule> {
        if (projectIds.size < 4) return emptyList()
        return listOf(
            CheckInSchedule(
                projectId = projectIds[0],
                title = "Monad Daily Faucet Check-In",
                frequency = ScheduleFrequency.DAILY,
                customIntervalHours = 24L,
                reminderHour = 9,
                reminderMinute = 0,
                isEnabled = true,
                nextDueMillis = now + 6 * 3_600_000L,
                lastCompletedMillis = now - 18 * 3_600_000L,
                streakCount = 9
            ),
            CheckInSchedule(
                projectId = projectIds[1],
                title = "Linea Weekly Position Review",
                frequency = ScheduleFrequency.WEEKLY,
                customIntervalHours = 168L,
                reminderHour = 19,
                reminderMinute = 30,
                isEnabled = true,
                nextDueMillis = now + 2 * DAY_MS,
                lastCompletedMillis = now - 5 * DAY_MS,
                streakCount = 4
            ),
            CheckInSchedule(
                projectId = projectIds[2],
                title = "Berachain BGT Governance Check",
                frequency = ScheduleFrequency.CUSTOM,
                customIntervalHours = 72L,
                reminderHour = 12,
                reminderMinute = 0,
                isEnabled = true,
                nextDueMillis = now + DAY_MS,
                lastCompletedMillis = now - 2 * DAY_MS,
                streakCount = 6
            )
        )
    }

    fun sampleHistory(
        scheduleIds: List<Long>,
        projectIds: List<Long>,
        now: Long = System.currentTimeMillis()
    ): List<CheckInHistory> {
        if (scheduleIds.size < 2 || projectIds.size < 2) return emptyList()
        return listOf(
            CheckInHistory(
                scheduleId = scheduleIds[0],
                projectId = projectIds[0],
                completedAtMillis = now - 18 * 3_600_000L,
                note = "Faucet claim recorded on day 9 streak."
            ),
            CheckInHistory(
                scheduleId = scheduleIds[0],
                projectId = projectIds[0],
                completedAtMillis = now - 42 * 3_600_000L,
                note = "Swap executed across two pairs."
            ),
            CheckInHistory(
                scheduleId = scheduleIds[1],
                projectId = projectIds[1],
                completedAtMillis = now - 5 * DAY_MS,
                note = "LXP multiplier verified."
            )
        )
    }

    fun sampleRewards(projectIds: List<Long>, now: Long = System.currentTimeMillis()): List<AirdropReward> {
        if (projectIds.size < 6) return emptyList()
        return listOf(
            AirdropReward(
                projectId = projectIds[4],
                eligibilityStatus = EligibilityStatus.ELIGIBLE,
                tokenSymbol = "HYPE",
                allocationAmount = 145.0,
                claimStatus = ClaimStatus.CLAIMED,
                receivedAmount = 145.0,
                estimatedUsdValue = 2175.0,
                transactionHash = "0x94c1a8b200f1...7e42d9",
                recordedAtMillis = now - 22 * DAY_MS
            ),
            AirdropReward(
                projectId = projectIds[5],
                eligibilityStatus = EligibilityStatus.ELIGIBLE,
                tokenSymbol = "SCR",
                allocationAmount = 680.0,
                claimStatus = ClaimStatus.CLAIMED,
                receivedAmount = 680.0,
                estimatedUsdValue = 544.0,
                transactionHash = "0x2b7e5f91c04a...19c30a",
                recordedAtMillis = now - 14 * DAY_MS
            ),
            AirdropReward(
                projectId = projectIds[1],
                eligibilityStatus = EligibilityStatus.PENDING,
                tokenSymbol = "LINEA",
                allocationAmount = 0.0,
                claimStatus = ClaimStatus.UNCLAIMED,
                receivedAmount = 0.0,
                estimatedUsdValue = 0.0,
                transactionHash = "",
                recordedAtMillis = now - 3 * DAY_MS
            ),
            AirdropReward(
                projectId = projectIds[0],
                eligibilityStatus = EligibilityStatus.UNKNOWN,
                tokenSymbol = "MON",
                allocationAmount = 0.0,
                claimStatus = ClaimStatus.UNCLAIMED,
                receivedAmount = 0.0,
                estimatedUsdValue = 0.0,
                transactionHash = "",
                recordedAtMillis = now - DAY_MS
            )
        )
    }

    fun sampleExpenses(projectIds: List<Long>, now: Long = System.currentTimeMillis()): List<FarmingExpense> {
        if (projectIds.size < 6) return emptyList()
        return listOf(
            FarmingExpense(
                projectId = projectIds[1],
                category = ExpenseCategory.BRIDGE,
                amountUsd = 18.40,
                nativeAmount = "0.0061 ETH",
                description = "Mainnet to Linea bridge gas",
                transactionHash = "0x71a2...f02b",
                spentAtMillis = now - 28 * DAY_MS
            ),
            FarmingExpense(
                projectId = projectIds[1],
                category = ExpenseCategory.GAS,
                amountUsd = 10.10,
                nativeAmount = "0.0033 ETH",
                description = "Batch LP & attestation transactions",
                transactionHash = "0x88b1...2a9e",
                spentAtMillis = now - 19 * DAY_MS
            ),
            FarmingExpense(
                projectId = projectIds[4],
                category = ExpenseCategory.SWAP,
                amountUsd = 42.00,
                nativeAmount = "42.00 USDC",
                description = "Perp trading fees & spread",
                transactionHash = "0x31df...c77a",
                spentAtMillis = now - 24 * DAY_MS
            ),
            FarmingExpense(
                projectId = projectIds[5],
                category = ExpenseCategory.GAS,
                amountUsd = 31.00,
                nativeAmount = "0.0102 ETH",
                description = "Scroll bridge & DEX routing",
                transactionHash = "0x55ce...d110",
                spentAtMillis = now - 16 * DAY_MS
            ),
            FarmingExpense(
                projectId = projectIds[2],
                category = ExpenseCategory.OTHER,
                amountUsd = 14.00,
                nativeAmount = "14.00 USDC",
                description = "Domain & ecosystem mint costs",
                transactionHash = "0x11aa...893f",
                spentAtMillis = now - 7 * DAY_MS
            ),
            FarmingExpense(
                projectId = projectIds[3],
                category = ExpenseCategory.BRIDGE,
                amountUsd = 19.00,
                nativeAmount = "0.0063 ETH",
                description = "Abstract initial funding bridge",
                transactionHash = "0x62bc...e404",
                spentAtMillis = now - 3 * DAY_MS
            )
        )
    }

    fun sampleWallets(now: Long = System.currentTimeMillis()): List<WalletMetadata> = listOf(
        WalletMetadata(
            label = "Primary Farming (Watch-Only)",
            publicAddress = "0x71C9...4F2A",
            primaryChain = "Ethereum / L2",
            walletType = WalletType.WATCH_ONLY,
            isKeystoreBacked = false,
            note = "Public metadata only. Private keys are never stored in this app.",
            createdAtMillis = now - 30 * DAY_MS
        ),
        WalletMetadata(
            label = "Testnet Sandbox Ref",
            publicAddress = "0x3A81...9B0C",
            primaryChain = "Monad / Berachain",
            walletType = WalletType.EXTERNAL_LINKED,
            isKeystoreBacked = false,
            note = "Reference label for testnet campaign tracking.",
            createdAtMillis = now - 14 * DAY_MS
        )
    )
}
