package com.airdropfarmer.app.data.repository

import android.content.Context
import com.airdropfarmer.app.analyst.AirdropAnalyst
import com.airdropfarmer.app.analyst.AnalysisSubject
import com.airdropfarmer.app.analyst.FullAnalysisBundle
import com.airdropfarmer.app.analyst.ProjectIntelligenceEngine
import com.airdropfarmer.app.analyst.provider.AIProviderResult
import com.airdropfarmer.app.analyst.provider.CloudflareFreeProvider
import com.airdropfarmer.app.analyst.provider.GeminiFreeProvider
import com.airdropfarmer.app.data.local.AIProviderType
import com.airdropfarmer.app.data.local.ProviderStatus
import com.airdropfarmer.app.data.local.RiskClassification
import com.airdropfarmer.app.data.local.TaskStatus
import com.airdropfarmer.app.data.local.dao.AIProviderConfigDao
import com.airdropfarmer.app.data.local.dao.AirdropProjectDao
import com.airdropfarmer.app.data.local.dao.AnalystRecommendationDao
import com.airdropfarmer.app.data.local.dao.FarmingTaskDao
import com.airdropfarmer.app.data.local.dao.ProjectAnalysisDao
import com.airdropfarmer.app.data.local.dao.ProjectEvidenceDao
import com.airdropfarmer.app.data.local.dao.ProjectScoreDao
import com.airdropfarmer.app.data.local.dao.RiskFindingDao
import com.airdropfarmer.app.data.local.dao.ScannedDiscoveryDao
import com.airdropfarmer.app.data.local.entity.AIProviderConfiguration
import com.airdropfarmer.app.data.local.entity.AnalystRecommendation
import com.airdropfarmer.app.data.local.entity.ProjectAnalysis
import com.airdropfarmer.app.data.local.entity.ProjectEvidence
import com.airdropfarmer.app.data.local.entity.ProjectScore
import com.airdropfarmer.app.data.local.entity.RiskFinding
import com.airdropfarmer.app.data.preferences.AppPreferencesRepository
import com.airdropfarmer.app.data.security.SecureCredentialStore
import com.airdropfarmer.app.worker.NotificationHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

data class BatchAnalysisSummary(
    val analyzedCount: Int,
    val highRiskCount: Int,
    val dangerousCount: Int,
    val flaggedNames: List<String>
)

@Singleton
class AnalystRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val analyst: AirdropAnalyst,
    private val intelligenceEngine: ProjectIntelligenceEngine,
    private val projectDao: AirdropProjectDao,
    private val taskDao: FarmingTaskDao,
    private val discoveryDao: ScannedDiscoveryDao,
    private val analysisDao: ProjectAnalysisDao,
    private val evidenceDao: ProjectEvidenceDao,
    private val findingDao: RiskFindingDao,
    private val scoreDao: ProjectScoreDao,
    private val recommendationDao: AnalystRecommendationDao,
    private val providerConfigDao: AIProviderConfigDao,
    private val credentialStore: SecureCredentialStore,
    private val preferencesRepository: AppPreferencesRepository
) {
    val analyses: Flow<List<ProjectAnalysis>> = analysisDao.observeAll()
    val allScores: Flow<List<ProjectScore>> = scoreDao.observeAll()
    val allFindings: Flow<List<RiskFinding>> = findingDao.observeAll()
    val providerConfigs: Flow<List<AIProviderConfiguration>> = providerConfigDao.observeAll()

    fun observeAnalysis(analysisId: Long): Flow<ProjectAnalysis?> = analysisDao.observeById(analysisId)
    fun observeEvidence(analysisId: Long): Flow<List<ProjectEvidence>> = evidenceDao.observeByAnalysis(analysisId)
    fun observeFindings(analysisId: Long): Flow<List<RiskFinding>> = findingDao.observeByAnalysis(analysisId)
    fun observeScores(analysisId: Long): Flow<List<ProjectScore>> = scoreDao.observeByAnalysis(analysisId)
    fun observeRecommendation(analysisId: Long): Flow<AnalystRecommendation?> = recommendationDao.observeByAnalysis(analysisId)
    fun observeHistory(subjectKey: String): Flow<List<ProjectAnalysis>> = analysisDao.observeHistoryBySubject(subjectKey)

    suspend fun ensureDefaultProvidersInitialized() {
        val defaults = listOf(
            AIProviderConfiguration(
                providerType = AIProviderType.LOCAL_RULES,
                isEnabled = true,
                isPreferred = true,
                modelName = "Deterministic Local Rules v3",
                status = ProviderStatus.READY
            ),
            AIProviderConfiguration(
                providerType = AIProviderType.GEMINI_FREE,
                isEnabled = false,
                isPreferred = false,
                modelName = GeminiFreeProvider.DEFAULT_MODEL,
                status = if (credentialStore.hasSecret(GeminiFreeProvider.KEY_SLOT)) {
                    ProviderStatus.READY
                } else {
                    ProviderStatus.NOT_CONFIGURED
                }
            ),
            AIProviderConfiguration(
                providerType = AIProviderType.CLOUDFLARE_FREE,
                isEnabled = false,
                isPreferred = false,
                modelName = CloudflareFreeProvider.DEFAULT_MODEL,
                status = if (credentialStore.hasSecret(CloudflareFreeProvider.KEY_SLOT)) {
                    ProviderStatus.READY
                } else {
                    ProviderStatus.NOT_CONFIGURED
                }
            )
        )
        providerConfigDao.insertAllIgnore(defaults)
    }

    fun hasKeyFor(type: AIProviderType): Boolean = when (type) {
        AIProviderType.LOCAL_RULES -> true
        AIProviderType.GEMINI_FREE -> credentialStore.hasSecret(GeminiFreeProvider.KEY_SLOT)
        AIProviderType.CLOUDFLARE_FREE -> credentialStore.hasSecret(CloudflareFreeProvider.KEY_SLOT)
    }

    suspend fun saveProviderConfig(
        type: AIProviderType,
        isEnabled: Boolean,
        isPreferred: Boolean,
        modelName: String,
        newKey: String? = null,
        clearKey: Boolean = false
    ) {
        ensureDefaultProvidersInitialized()
        val slotKey = when (type) {
            AIProviderType.GEMINI_FREE -> GeminiFreeProvider.KEY_SLOT
            AIProviderType.CLOUDFLARE_FREE -> CloudflareFreeProvider.KEY_SLOT
            AIProviderType.LOCAL_RULES -> null
        }

        if (slotKey != null) {
            if (clearKey) {
                credentialStore.clearSecret(slotKey)
            } else if (!newKey.isNullOrBlank()) {
                credentialStore.saveSecret(slotKey, newKey.trim())
            }
        }

        val allConfigs = providerConfigDao.observeAll().first()
        val hasCreds = hasKeyFor(type)
        val updatedStatus = when {
            type == AIProviderType.LOCAL_RULES -> ProviderStatus.READY
            !hasCreds -> ProviderStatus.NOT_CONFIGURED
            else -> ProviderStatus.READY
        }

        if (isPreferred) {
            allConfigs.filter { it.providerType != type && it.isPreferred }.forEach { other ->
                providerConfigDao.update(other.copy(isPreferred = false))
            }
        }

        val existing = providerConfigDao.getByType(type) ?: AIProviderConfiguration(providerType = type)
        val safeModel = modelName.trim().ifBlank {
            when (type) {
                AIProviderType.LOCAL_RULES -> "Deterministic Local Rules v3"
                AIProviderType.GEMINI_FREE -> GeminiFreeProvider.DEFAULT_MODEL
                AIProviderType.CLOUDFLARE_FREE -> CloudflareFreeProvider.DEFAULT_MODEL
            }
        }
        providerConfigDao.upsert(
            existing.copy(
                isEnabled = if (type == AIProviderType.LOCAL_RULES) true else isEnabled,
                isPreferred = isPreferred,
                modelName = safeModel,
                status = updatedStatus,
                quotaResetMillis = if (clearKey || !newKey.isNullOrBlank()) null else existing.quotaResetMillis,
                lastError = if (updatedStatus == ProviderStatus.READY) null else existing.lastError
            )
        )
    }

    suspend fun analyzeProject(projectId: Long, enrichNetwork: Boolean = true): FullAnalysisBundle? {
        val project = projectDao.getById(projectId) ?: return null
        val tasks = taskDao.observeByProject(projectId).first()
        val completed = tasks.count { it.status == TaskStatus.COMPLETED }
        val subject = intelligenceEngine.fromProject(project, tasks.size, completed)
        return runAndPersistAnalysis(subject, enrichNetwork)
    }

    suspend fun analyzeDiscovery(discoveryId: Long, enrichNetwork: Boolean = true): FullAnalysisBundle? {
        val discovery = discoveryDao.getAllOnce().firstOrNull { it.id == discoveryId } ?: return null
        val subject = intelligenceEngine.fromDiscovery(discovery)
        return runAndPersistAnalysis(subject, enrichNetwork)
    }

    suspend fun refreshAnalysis(existing: ProjectAnalysis, enrichNetwork: Boolean = true): FullAnalysisBundle? {
        return when {
            existing.discoveryId != null -> analyzeDiscovery(existing.discoveryId, enrichNetwork)
            existing.projectId != null -> analyzeProject(existing.projectId, enrichNetwork)
            else -> {
                val subject = AnalysisSubject(
                    subjectKey = existing.subjectKey,
                    projectName = existing.projectName,
                    websiteUrl = existing.websiteUrl,
                    sourceUrl = existing.sourceUrl,
                    blockchain = existing.blockchain,
                    estimatedCostUsd = existing.estimatedCostUsd,
                    deadlineMillis = existing.deadlineMillis
                )
                runAndPersistAnalysis(subject, enrichNetwork)
            }
        }
    }

    suspend fun analyzePendingDiscoveries(limit: Int = 5): BatchAnalysisSummary {
        ensureDefaultProvidersInitialized()
        val existingSubjectKeys = analysisDao.observeAll().first().map { it.subjectKey }.toSet()
        val pendingDiscoveries = discoveryDao.getAllOnce()
            .filter { "discovery:${it.id}" !in existingSubjectKeys }
            .sortedByDescending { it.discoveryDateMillis }
            .take(limit.coerceIn(1, 20))

        var highRisk = 0
        var dangerous = 0
        val flagged = mutableListOf<String>()

        for (discovery in pendingDiscoveries) {
            val bundle = runAndPersistAnalysis(intelligenceEngine.fromDiscovery(discovery), enrichNetwork = true)
            when (bundle.analysis.riskClassification) {
                RiskClassification.DANGEROUS -> {
                    dangerous++
                    flagged += "${bundle.analysis.projectName} (Dangerous)"
                }
                RiskClassification.HIGH_RISK -> {
                    highRisk++
                    flagged += "${bundle.analysis.projectName} (High Risk)"
                }
                else -> Unit
            }
        }

        return BatchAnalysisSummary(
            analyzedCount = pendingDiscoveries.size,
            highRiskCount = highRisk,
            dangerousCount = dangerous,
            flaggedNames = flagged
        )
    }

    suspend fun deleteAnalysis(analysis: ProjectAnalysis) {
        analysisDao.delete(analysis)
    }

    private suspend fun runAndPersistAnalysis(
        subject: AnalysisSubject,
        enrichNetwork: Boolean
    ): FullAnalysisBundle {
        ensureDefaultProvidersInitialized()
        val configs = providerConfigDao.observeAll().first()
        val preferred = configs.firstOrNull { it.isPreferred && (it.isEnabled || it.providerType == AIProviderType.LOCAL_RULES) }
            ?.providerType ?: AIProviderType.LOCAL_RULES
        val quotaMap = configs.associate { it.providerType to it.quotaResetMillis }

        val bundle = analyst.analyze(
            rawSubject = subject,
            preferredProvider = preferred,
            quotaResetMap = quotaMap,
            enrichNetwork = enrichNetwork
        )

        val analysisId = analysisDao.insert(bundle.analysis)
        evidenceDao.insertAll(bundle.evidence.map { it.copy(analysisId = analysisId) })
        findingDao.insertAll(bundle.findings.map { it.copy(analysisId = analysisId) })
        scoreDao.insertAll(bundle.scores.map { it.copy(analysisId = analysisId) })
        recommendationDao.insert(bundle.recommendation.copy(analysisId = analysisId))

        updateProviderTelemetry(bundle.providerTelemetry)

        val savedBundle = bundle.copy(
            analysis = bundle.analysis.copy(id = analysisId),
            evidence = bundle.evidence.map { it.copy(analysisId = analysisId) },
            findings = bundle.findings.map { it.copy(analysisId = analysisId) },
            scores = bundle.scores.map { it.copy(analysisId = analysisId) },
            recommendation = bundle.recommendation.copy(analysisId = analysisId)
        )

        maybeNotifySeriousRisk(savedBundle.analysis)
        return savedBundle
    }

    private suspend fun updateProviderTelemetry(telemetry: Map<AIProviderType, AIProviderResult>) {
        val now = System.currentTimeMillis()
        for ((type, result) in telemetry) {
            val current = providerConfigDao.getByType(type) ?: continue
            val updated = when (result) {
                is AIProviderResult.Success -> current.copy(
                    status = ProviderStatus.READY,
                    lastUsedMillis = now,
                    requestsToday = current.requestsToday + 1,
                    lastError = null,
                    quotaResetMillis = null
                )
                is AIProviderResult.Failure -> current.copy(
                    status = result.status,
                    lastError = result.message,
                    quotaResetMillis = result.quotaResetMillis ?: current.quotaResetMillis
                )
            }
            providerConfigDao.update(updated)
        }
    }

    private suspend fun maybeNotifySeriousRisk(analysis: ProjectAnalysis) {
        if (analysis.riskClassification != RiskClassification.HIGH_RISK &&
            analysis.riskClassification != RiskClassification.DANGEROUS
        ) return
        val settings = preferencesRepository.settingsFlow.first()
        if (!settings.notificationsEnabled) return

        val severityLabel = if (analysis.riskClassification == RiskClassification.DANGEROUS) {
            "DANGEROUS Signal"
        } else {
            "High Risk Warning"
        }
        NotificationHelper.showNotification(
            context = context,
            notificationId = 40_000 + (analysis.id.toInt() and 0x7FFF),
            channelId = NotificationHelper.CHANNEL_RISK_ALERTS,
            title = "$severityLabel: ${analysis.projectName}",
            body = "AI Analyst flagged ${analysis.projectName} as ${analysis.riskClassification.label}. Review risk findings before interacting or opening links."
        )
    }
}
