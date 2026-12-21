package com.airdropfarmer.app.integrations.future

/**
 * Modular Phase 2+ integration contracts.
 *
 * IMPORTANT: None of these integrations are falsely implemented or claimed as active in Phase 1.
 * They establish clean, testable boundaries so future modules can be plugged in via Hilt
 * without refactoring Phase 1 UI, ViewModels, or Room database layers.
 */
enum class ModulePhaseStatus(val label: String) {
    INTERFACE_READY("Interface Ready • Phase 2"),
    SECURITY_PLANNED("Keystore Spec • Phase 2"),
    RESEARCH_PLANNED("Planned • Phase 3")
}

data class FutureModuleDescriptor(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val status: ModulePhaseStatus,
    val securityNote: String = ""
)

data class DiscoveredSignal(
    val source: String,
    val title: String,
    val url: String,
    val confidenceNote: String
)

data class RiskAssessment(
    val score: Int,
    val summary: String,
    val flags: List<String>
)

// --- Social & Discovery Scanners ---
interface TelegramScanner { suspend fun scanChannels(channelHandles: List<String>): Result<List<DiscoveredSignal>> }
interface XScanner { suspend fun scanAccounts(handles: List<String>): Result<List<DiscoveredSignal>> }
interface DiscordScanner { suspend fun scanAnnouncements(guildIds: List<String>): Result<List<DiscoveredSignal>> }
interface GitHubScanner { suspend fun scanRepositories(topics: List<String>): Result<List<DiscoveredSignal>> }

// --- Quest Platforms ---
interface GalxeIntegration { suspend fun fetchActiveCampaigns(projectSlug: String): Result<List<DiscoveredSignal>> }
interface ZealyIntegration { suspend fun fetchSprintQuests(communitySlug: String): Result<List<DiscoveredSignal>> }

// --- Intelligence & Security ---
interface AiProjectAnalyst { suspend fun analyzeProject(name: String, officialUrl: String): Result<RiskAssessment> }
interface ScamDetector { suspend fun inspectContractOrDomain(target: String): Result<RiskAssessment> }

// --- Web3 / Wallet Layer ---
interface BlockchainRpcClient { suspend fun fetchNativeBalanceWei(chainId: Long, publicAddress: String): Result<String> }

/**
 * Internal Wallet MUST store encrypted key material using local Android Keystore (AES-GCM / StrongBox).
 * Never store plaintext private keys or seed phrases in Room or SharedPreferences.
 */
interface InternalWalletManager {
    fun isHardwareKeystoreAvailable(): Boolean
    suspend fun createEncryptedWalletSlot(label: String): Result<String>
}

interface ExternalWalletConnector {
    suspend fun buildConnectSessionUri(): Result<String>
    suspend fun disconnect()
}

// --- Automation Engine ---
interface HybridTaskAutomationEngine {
    suspend fun planExecutableSteps(projectId: Long): Result<List<String>>
}

object FutureModuleRegistry {
    val allModules: List<FutureModuleDescriptor> = listOf(
        FutureModuleDescriptor("telegram", "Telegram Scanner", "Discovery", "Monitors verified announcement channels for new airdrop campaigns.", ModulePhaseStatus.INTERFACE_READY),
        FutureModuleDescriptor("x", "X Scanner", "Discovery", "Tracks official protocol threads, snapshots, and claim dates.", ModulePhaseStatus.INTERFACE_READY),
        FutureModuleDescriptor("discord", "Discord Scanner", "Discovery", "Indexes quest announcements from allowlisted servers.", ModulePhaseStatus.INTERFACE_READY),
        FutureModuleDescriptor("galxe", "Galxe Integration", "Quests", "Imports campaign tasks and OAT eligibility requirements.", ModulePhaseStatus.INTERFACE_READY),
        FutureModuleDescriptor("zealy", "Zealy Integration", "Quests", "Synchronizes sprint checklists into Task Manager.", ModulePhaseStatus.INTERFACE_READY),
        FutureModuleDescriptor("github", "GitHub Scanner", "Discovery", "Surfaces open-source testnet launches and developer releases.", ModulePhaseStatus.INTERFACE_READY),
        FutureModuleDescriptor("ai_analyst", "AI Project Analyst", "Intelligence", "Scores tokenomics, backing, and farming ROI heuristics.", ModulePhaseStatus.RESEARCH_PLANNED),
        FutureModuleDescriptor("scam_detect", "Scam Detection", "Security", "Flags lookalike domains, phishing claims, and risky approvals.", ModulePhaseStatus.SECURITY_PLANNED),
        FutureModuleDescriptor("rpc", "Blockchain RPC", "On-Chain", "Reads public balances and tx counts using watch-only addresses.", ModulePhaseStatus.INTERFACE_READY),
        FutureModuleDescriptor("internal_wallet", "Internal Wallet", "Security", "Hardware-backed local wallet encrypted via Android Keystore.", ModulePhaseStatus.SECURITY_PLANNED, "Zero plaintext keys in SQLite."),
        FutureModuleDescriptor("external_wallet", "External Wallet", "On-Chain", "Deep-link connector for external non-custodial wallets.", ModulePhaseStatus.INTERFACE_READY),
        FutureModuleDescriptor("hybrid_auto", "Hybrid Task Automation", "Automation", "Orchestrates AUTOMATIC, ASSISTED, and MANUAL execution pipelines.", ModulePhaseStatus.RESEARCH_PLANNED)
    )
}
