package com.airdropfarmer.app.data.repository

import com.airdropfarmer.app.data.local.CampaignStatus
import com.airdropfarmer.app.data.local.SourceConnectionStatus
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.dao.AirdropProjectDao
import com.airdropfarmer.app.data.local.dao.ScannedDiscoveryDao
import com.airdropfarmer.app.data.local.dao.ScannerSourceDao
import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.data.local.entity.ScannedDiscovery
import com.airdropfarmer.app.data.local.entity.ScannerSourceConfig
import com.airdropfarmer.app.data.preferences.AppPreferencesRepository
import com.airdropfarmer.app.data.security.SecureCredentialStore
import com.airdropfarmer.app.scanner.adapter.AirdropSourceAdapter
import com.airdropfarmer.app.scanner.adapter.DiscordSourceAdapter
import com.airdropfarmer.app.scanner.adapter.GalxeSourceAdapter
import com.airdropfarmer.app.scanner.adapter.GitHubSourceAdapter
import com.airdropfarmer.app.scanner.adapter.RedditSourceAdapter
import com.airdropfarmer.app.scanner.adapter.TelegramSourceAdapter
import com.airdropfarmer.app.scanner.adapter.WebsiteSourceAdapter
import com.airdropfarmer.app.scanner.adapter.XSourceAdapter
import com.airdropfarmer.app.scanner.adapter.ZealySourceAdapter
import com.airdropfarmer.app.scanner.engine.AirdropDetectionEngine
import com.airdropfarmer.app.scanner.engine.DuplicateDetector
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

data class ScanCycleSummary(
    val scannedSources: Int,
    val succeededSources: Int,
    val failedSources: Int,
    val newDiscoveries: Int,
    val failedPlatformNames: List<String> = emptyList()
)

@Singleton
class SocialScannerRepository @Inject constructor(
    private val sourceDao: ScannerSourceDao,
    private val discoveryDao: ScannedDiscoveryDao,
    private val projectDao: AirdropProjectDao,
    private val preferencesRepository: AppPreferencesRepository,
    private val credentialStore: SecureCredentialStore,
    gitHubAdapter: GitHubSourceAdapter,
    redditAdapter: RedditSourceAdapter,
    websiteAdapter: WebsiteSourceAdapter,
    telegramAdapter: TelegramSourceAdapter,
    xAdapter: XSourceAdapter,
    discordAdapter: DiscordSourceAdapter,
    galxeAdapter: GalxeSourceAdapter,
    zealyAdapter: ZealySourceAdapter
) {
    private val adapters: Map<SourcePlatform, AirdropSourceAdapter> = listOf(
        gitHubAdapter,
        redditAdapter,
        websiteAdapter,
        telegramAdapter,
        xAdapter,
        discordAdapter,
        galxeAdapter,
        zealyAdapter
    ).associateBy { it.platform }

    val sources: Flow<List<ScannerSourceConfig>> = sourceDao.observeAll()
    val discoveries: Flow<List<ScannedDiscovery>> = discoveryDao.observeAll()

    suspend fun ensureDefaultSourcesInitialized() {
        val defaults = listOf(
            ScannerSourceConfig(
                platform = SourcePlatform.GITHUB,
                isEnabled = true,
                targetsCsv = "airdrop, testnet, web3",
                connectionStatus = SourceConnectionStatus.IDLE
            ),
            ScannerSourceConfig(
                platform = SourcePlatform.REDDIT,
                isEnabled = true,
                targetsCsv = "CryptoCurrency, CryptoAirdrops",
                connectionStatus = SourceConnectionStatus.IDLE
            ),
            ScannerSourceConfig(
                platform = SourcePlatform.WEBSITE,
                isEnabled = false,
                targetsCsv = "",
                connectionStatus = SourceConnectionStatus.NOT_CONFIGURED
            ),
            ScannerSourceConfig(
                platform = SourcePlatform.TELEGRAM,
                isEnabled = false,
                targetsCsv = "",
                connectionStatus = SourceConnectionStatus.NOT_CONFIGURED
            ),
            ScannerSourceConfig(
                platform = SourcePlatform.X_TWITTER,
                isEnabled = false,
                targetsCsv = "",
                connectionStatus = SourceConnectionStatus.NOT_CONFIGURED
            ),
            ScannerSourceConfig(
                platform = SourcePlatform.DISCORD,
                isEnabled = false,
                targetsCsv = "",
                connectionStatus = SourceConnectionStatus.NOT_CONFIGURED
            ),
            ScannerSourceConfig(
                platform = SourcePlatform.GALXE,
                isEnabled = false,
                targetsCsv = "",
                connectionStatus = SourceConnectionStatus.NOT_CONFIGURED
            ),
            ScannerSourceConfig(
                platform = SourcePlatform.ZEALY,
                isEnabled = false,
                targetsCsv = "",
                connectionStatus = SourceConnectionStatus.NOT_CONFIGURED
            )
        )
        sourceDao.insertAllIgnore(defaults)
    }

    fun hasCredential(platform: SourcePlatform): Boolean = credentialStore.hasToken(platform)

    suspend fun saveSourceConfig(
        platform: SourcePlatform,
        isEnabled: Boolean,
        targetsCsv: String,
        newToken: String? = null,
        clearExistingToken: Boolean = false
    ) {
        if (clearExistingToken) {
            credentialStore.clearToken(platform)
        } else if (!newToken.isNullOrBlank()) {
            credentialStore.saveToken(platform, newToken)
        }

        val current = sourceDao.getByPlatform(platform) ?: ScannerSourceConfig(platform = platform)
        val hasToken = credentialStore.hasToken(platform)
        val adapter = adapters[platform]
        val status = when {
            platform.requiresApiToken && !hasToken -> SourceConnectionStatus.NOT_CONFIGURED
            platform == SourcePlatform.WEBSITE && targetsCsv.trim().isEmpty() -> SourceConnectionStatus.NOT_CONFIGURED
            platform == SourcePlatform.DISCORD && targetsCsv.trim().isEmpty() -> SourceConnectionStatus.NOT_CONFIGURED
            platform == SourcePlatform.ZEALY && targetsCsv.trim().isEmpty() -> SourceConnectionStatus.NOT_CONFIGURED
            isEnabled -> SourceConnectionStatus.IDLE
            else -> adapter?.evaluateConnectionStatus(current.copy(isEnabled = false, targetsCsv = targetsCsv), hasToken)
                ?: SourceConnectionStatus.IDLE
        }

        sourceDao.upsert(
            current.copy(
                isEnabled = isEnabled,
                targetsCsv = targetsCsv.trim(),
                connectionStatus = status,
                lastErrorMessage = if (status == SourceConnectionStatus.NOT_CONFIGURED) null else current.lastErrorMessage
            )
        )
    }

    suspend fun scanSingleSource(platform: SourcePlatform): ScanCycleSummary {
        ensureDefaultSourcesInitialized()
        val config = sourceDao.getByPlatform(platform) ?: return ScanCycleSummary(0, 0, 0, 0)
        return runScanForConfigs(listOf(config))
    }

    suspend fun scanAllEnabledSources(): ScanCycleSummary {
        ensureDefaultSourcesInitialized()
        val allSources = sourceDao.observeAll().first()
        val targets = allSources.filter { it.isEnabled }
        if (targets.isEmpty()) return ScanCycleSummary(0, 0, 0, 0)
        return runScanForConfigs(targets)
    }

    private suspend fun runScanForConfigs(configs: List<ScannerSourceConfig>): ScanCycleSummary {
        val keywords = preferencesRepository.settingsFlow.first().scannerKeywords
        val existingDiscoveries = discoveryDao.getAllOnce().toMutableList()
        val existingProjects = projectDao.observeAll().first()

        var succeeded = 0
        var failed = 0
        var newFound = 0
        val failedNames = mutableListOf<String>()

        for (config in configs) {
            val adapter = adapters[config.platform] ?: continue
            val now = System.currentTimeMillis()

            // Respect active rate-limit backoff window
            val resetAt = config.rateLimitResetMillis
            if (resetAt != null && resetAt > now && config.connectionStatus == SourceConnectionStatus.RATE_LIMITED) {
                failed++
                failedNames.add("${config.platform.displayName} (Rate Limited)")
                continue
            }

            sourceDao.update(config.copy(connectionStatus = SourceConnectionStatus.SCANNING))
            val result = adapter.fetchLatestPosts(config, keywords)

            when (result.status) {
                SourceConnectionStatus.CONNECTED -> {
                    succeeded++
                    var savedFromSource = 0
                    for (post in result.posts) {
                        val analysis = AirdropDetectionEngine.analyze(
                            title = post.title,
                            description = post.description,
                            platform = config.platform,
                            websiteUrl = post.websiteUrl,
                            keywords = keywords
                        )
                        if (!analysis.isRelevant) continue

                        val dedupeKey = DuplicateDetector.buildDedupeKey(
                            projectName = post.title,
                            websiteUrl = post.websiteUrl,
                            socialHandle = post.socialHandle,
                            campaignUrl = post.sourceUrl
                        )
                        val candidate = ScannedDiscovery(
                            projectName = post.title,
                            description = post.description,
                            websiteUrl = post.websiteUrl,
                            blockchain = analysis.inferredBlockchain,
                            campaignType = analysis.campaignType,
                            sourcePlatform = config.platform,
                            sourceUrl = post.sourceUrl,
                            socialHandle = post.socialHandle,
                            discoveryDateMillis = post.publishedAtMillis,
                            deadlineMillis = post.deadlineMillis,
                            estimatedCostUsd = post.estimatedCostUsd,
                            verificationStatus = analysis.verificationStatus,
                            riskStatus = analysis.riskStatus,
                            matchedKeywordsCsv = analysis.matchedKeywords.joinToString(", "),
                            dedupeKey = dedupeKey,
                            isNew = true
                        )
                        if (DuplicateDetector.isDuplicateDiscovery(candidate, existingDiscoveries)) continue

                        val linkedProject = DuplicateDetector.findMatchingProject(candidate, existingProjects)
                        val finalEntity = candidate.copy(addedToFarmingProjectId = linkedProject?.id)
                        val rowId = discoveryDao.insertIgnore(finalEntity)
                        if (rowId > 0L) {
                            existingDiscoveries.add(finalEntity.copy(id = rowId))
                            savedFromSource++
                            newFound++
                        }
                    }

                    sourceDao.update(
                        config.copy(
                            connectionStatus = SourceConnectionStatus.CONNECTED,
                            lastScanMillis = result.scannedAtMillis,
                            lastSuccessMillis = result.scannedAtMillis,
                            lastErrorMessage = null,
                            rateLimitResetMillis = result.rateLimitResetMillis,
                            itemsFoundLastScan = savedFromSource
                        )
                    )
                }

                SourceConnectionStatus.NOT_CONFIGURED -> {
                    sourceDao.update(
                        config.copy(
                            connectionStatus = SourceConnectionStatus.NOT_CONFIGURED,
                            lastScanMillis = result.scannedAtMillis,
                            lastErrorMessage = result.errorMessage,
                            itemsFoundLastScan = 0
                        )
                    )
                }

                SourceConnectionStatus.RATE_LIMITED,
                SourceConnectionStatus.ERROR -> {
                    failed++
                    failedNames.add(config.platform.displayName)
                    sourceDao.update(
                        config.copy(
                            connectionStatus = result.status,
                            lastScanMillis = result.scannedAtMillis,
                            lastErrorMessage = result.errorMessage,
                            rateLimitResetMillis = result.rateLimitResetMillis,
                            itemsFoundLastScan = 0
                        )
                    )
                }

                else -> Unit
            }
        }

        return ScanCycleSummary(
            scannedSources = configs.size,
            succeededSources = succeeded,
            failedSources = failed,
            newDiscoveries = newFound,
            failedPlatformNames = failedNames
        )
    }

    /**
     * Adds a discovered campaign into Phase 1 Farming Manager without creating duplicates.
     * Returns pair of (projectId, wasNewlyCreated).
     */
    suspend fun addDiscoveryToFarming(discovery: ScannedDiscovery): Pair<Long, Boolean> {
        val existingProjects = projectDao.observeAll().first()
        val matched = DuplicateDetector.findMatchingProject(discovery, existingProjects)
        if (matched != null) {
            discoveryDao.markAddedToFarming(discovery.id, matched.id)
            return matched.id to false
        }

        val newProjectId = projectDao.insert(
            AirdropProject(
                name = discovery.projectName.take(60),
                blockchain = discovery.blockchain.ifBlank { "Unknown" },
                category = discovery.campaignType.label,
                campaignStatus = CampaignStatus.DISCOVERED,
                deadlineMillis = discovery.deadlineMillis,
                estimatedCostUsd = discovery.estimatedCostUsd ?: 0.0,
                infoSource = discovery.sourcePlatform.displayName,
                officialUrl = discovery.websiteUrl.ifBlank { discovery.sourceUrl },
                riskStatus = discovery.riskStatus,
                isFollowed = true,
                isActiveFarming = true,
                progressPercent = 0,
                notes = buildString {
                    append(discovery.description.take(260))
                    if (discovery.matchedKeywordsCsv.isNotBlank()) {
                        append("\nKeywords: ${discovery.matchedKeywordsCsv}")
                    }
                    append("\nSource: ${discovery.sourceUrl}")
                }
            )
        )
        discoveryDao.markAddedToFarming(discovery.id, newProjectId)
        return newProjectId to true
    }

    suspend fun deleteDiscovery(discovery: ScannedDiscovery) {
        discoveryDao.delete(discovery)
    }

    suspend fun clearDiscoveries() {
        discoveryDao.deleteAll()
    }
}
