package com.airdropfarmer.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.airdropfarmer.app.data.local.AIProviderType
import com.airdropfarmer.app.data.local.ConfidenceLevel
import com.airdropfarmer.app.data.local.RecommendationLevel
import com.airdropfarmer.app.data.local.RiskClassification
import com.airdropfarmer.app.data.local.ScoringFactorType
import com.airdropfarmer.app.data.local.entity.AIProviderConfiguration
import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.data.local.entity.AnalystRecommendation
import com.airdropfarmer.app.data.local.entity.ProjectAnalysis
import com.airdropfarmer.app.data.local.entity.ProjectEvidence
import com.airdropfarmer.app.data.local.entity.ProjectScore
import com.airdropfarmer.app.data.local.entity.RiskFinding
import com.airdropfarmer.app.data.local.entity.ScannedDiscovery
import com.airdropfarmer.app.data.preferences.AppPreferencesRepository
import com.airdropfarmer.app.data.preferences.UserSettings
import com.airdropfarmer.app.data.repository.AirdropRepository
import com.airdropfarmer.app.data.repository.AnalystRepository
import com.airdropfarmer.app.data.repository.SocialScannerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ComparisonColumn(
    val analysis: ProjectAnalysis,
    val scoresByFactor: Map<ScoringFactorType, ProjectScore>
)

data class AnalystUiState(
    val analyses: List<ProjectAnalysis> = emptyList(),
    val latestPerSubject: List<ProjectAnalysis> = emptyList(),
    val projects: List<AirdropProject> = emptyList(),
    val discoveries: List<ScannedDiscovery> = emptyList(),
    val providerConfigs: List<AIProviderConfiguration> = emptyList(),
    val allScoresByAnalysis: Map<Long, List<ProjectScore>> = emptyMap(),
    val allFindingsByAnalysis: Map<Long, List<RiskFinding>> = emptyMap(),
    val settings: UserSettings = UserSettings(),
    val selectedComparisonIds: List<Long> = emptyList(),
    val isAnalyzing: Boolean = false,
    val riskFilter: RiskClassification? = null,
    val bannerMessage: String? = null
) {
    val totalAnalyzed: Int get() = latestPerSubject.size
    val highPriorityCount: Int get() = latestPerSubject.count { it.recommendationLevel == RecommendationLevel.HIGH_PRIORITY }
    val mediumPriorityCount: Int get() = latestPerSubject.count { it.recommendationLevel == RecommendationLevel.MEDIUM_PRIORITY }
    val highRiskCount: Int get() = latestPerSubject.count { it.riskClassification == RiskClassification.HIGH_RISK }
    val dangerousCount: Int get() = latestPerSubject.count { it.riskClassification == RiskClassification.DANGEROUS }
    val unknownCount: Int get() = latestPerSubject.count {
        it.riskClassification == RiskClassification.UNKNOWN ||
            it.recommendationLevel == RecommendationLevel.INSUFFICIENT_DATA ||
            it.confidenceLevel == ConfidenceLevel.UNKNOWN
    }
    val latestAnalysis: ProjectAnalysis? get() = analyses.maxByOrNull { it.analyzedAtMillis }
    val activeProvider: AIProviderConfiguration? get() =
        providerConfigs.firstOrNull { it.isPreferred } ?: providerConfigs.firstOrNull { it.providerType == AIProviderType.LOCAL_RULES }

    val filteredLatest: List<ProjectAnalysis>
        get() = if (riskFilter == null) latestPerSubject else latestPerSubject.filter { it.riskClassification == riskFilter }

    val comparisonColumns: List<ComparisonColumn>
        get() = selectedComparisonIds.mapNotNull { id ->
            val a = analyses.firstOrNull { it.id == id } ?: return@mapNotNull null
            val factorMap = allScoresByAnalysis[id].orEmpty().associateBy { it.factorType }
            ComparisonColumn(analysis = a, scoresByFactor = factorMap)
        }
}

data class AnalysisDetailState(
    val analysis: ProjectAnalysis? = null,
    val evidence: List<ProjectEvidence> = emptyList(),
    val findings: List<RiskFinding> = emptyList(),
    val scores: List<ProjectScore> = emptyList(),
    val recommendation: AnalystRecommendation? = null,
    val history: List<ProjectAnalysis> = emptyList()
)

@HiltViewModel
class AnalystViewModel @Inject constructor(
    private val analystRepository: AnalystRepository,
    private val airdropRepository: AirdropRepository,
    private val scannerRepository: SocialScannerRepository,
    private val preferencesRepository: AppPreferencesRepository
) : ViewModel() {

    private val isAnalyzing = MutableStateFlow(false)
    private val selectedComparisonIds = MutableStateFlow<List<Long>>(emptyList())
    private val riskFilter = MutableStateFlow<RiskClassification?>(null)
    private val bannerMessage = MutableStateFlow<String?>(null)

    private val baseDataFlow = combine(
        analystRepository.analyses,
        analystRepository.allScores,
        analystRepository.allFindings,
        analystRepository.providerConfigs,
        preferencesRepository.settingsFlow
    ) { analyses, scores, findings, configs, settings ->
        Tuple5(analyses, scores, findings, configs, settings)
    }

    private val sourcesFlow = combine(
        airdropRepository.projects,
        scannerRepository.discoveries
    ) { projects, discoveries -> projects to discoveries }

    private val controlsFlow = combine(
        isAnalyzing,
        selectedComparisonIds,
        riskFilter,
        bannerMessage
    ) { busy, compareIds, filter, banner ->
        Tuple4(busy, compareIds, filter, banner)
    }

    val uiState: StateFlow<AnalystUiState> = combine(
        baseDataFlow,
        sourcesFlow,
        controlsFlow
    ) { base, (projects, discoveries), ctrl ->
        val latest = base.a
            .groupBy { it.subjectKey }
            .values
            .mapNotNull { group -> group.maxByOrNull { it.analyzedAtMillis } }
            .sortedByDescending { it.analyzedAtMillis }
        AnalystUiState(
            analyses = base.a,
            latestPerSubject = latest,
            projects = projects,
            discoveries = discoveries,
            providerConfigs = base.d,
            allScoresByAnalysis = base.b.groupBy { it.analysisId },
            allFindingsByAnalysis = base.c.groupBy { it.analysisId },
            settings = base.e,
            selectedComparisonIds = ctrl.b,
            isAnalyzing = ctrl.a,
            riskFilter = ctrl.c,
            bannerMessage = ctrl.d
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AnalystUiState()
    )

    fun observeDetail(analysisId: Long): StateFlow<AnalysisDetailState> {
        val coreFlow = combine(
            analystRepository.observeAnalysis(analysisId),
            analystRepository.observeEvidence(analysisId),
            analystRepository.observeFindings(analysisId),
            analystRepository.observeScores(analysisId),
            analystRepository.observeRecommendation(analysisId)
        ) { analysis, evidence, findings, scores, rec ->
            AnalysisDetailState(
                analysis = analysis,
                evidence = evidence,
                findings = findings,
                scores = scores,
                recommendation = rec
            )
        }
        return combine(coreFlow, analystRepository.analyses) { detail, all ->
            val history = detail.analysis?.let { current ->
                all.filter { it.subjectKey == current.subjectKey }
                    .sortedByDescending { it.analyzedAtMillis }
            }.orEmpty()
            detail.copy(history = history)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AnalysisDetailState()
        )
    }

    fun setRiskFilter(risk: RiskClassification?) {
        riskFilter.value = if (riskFilter.value == risk) null else risk
    }

    fun toggleComparisonSelection(analysisId: Long) {
        val current = selectedComparisonIds.value.toMutableList()
        if (current.contains(analysisId)) {
            current.remove(analysisId)
        } else {
            if (current.size >= 5) {
                bannerMessage.value = "You can compare up to 5 projects at once."
                return
            }
            current.add(analysisId)
        }
        selectedComparisonIds.value = current
    }

    fun clearComparisonSelection() {
        selectedComparisonIds.value = emptyList()
    }

    fun analyzeProject(projectId: Long, onCreated: (Long) -> Unit = {}) {
        if (isAnalyzing.value) return
        viewModelScope.launch {
            isAnalyzing.value = true
            runCatching {
                analystRepository.analyzeProject(projectId)
            }.onSuccess { bundle ->
                if (bundle != null) {
                    bannerMessage.value = "Analyzed ${bundle.analysis.projectName} via ${bundle.analysis.providerUsed.displayName}."
                    onCreated(bundle.analysis.id)
                } else {
                    bannerMessage.value = "Project not found."
                }
            }.onFailure { ex ->
                bannerMessage.value = ex.localizedMessage ?: "Analysis failed."
            }
            isAnalyzing.value = false
        }
    }

    fun analyzeDiscovery(discoveryId: Long, onCreated: (Long) -> Unit = {}) {
        if (isAnalyzing.value) return
        viewModelScope.launch {
            isAnalyzing.value = true
            runCatching {
                analystRepository.analyzeDiscovery(discoveryId)
            }.onSuccess { bundle ->
                if (bundle != null) {
                    bannerMessage.value = "Analyzed ${bundle.analysis.projectName} (${bundle.analysis.riskClassification.label})."
                    onCreated(bundle.analysis.id)
                } else {
                    bannerMessage.value = "Discovery not found."
                }
            }.onFailure { ex ->
                bannerMessage.value = ex.localizedMessage ?: "Analysis failed."
            }
            isAnalyzing.value = false
        }
    }

    fun analyzePendingDiscoveries() {
        if (isAnalyzing.value) return
        viewModelScope.launch {
            isAnalyzing.value = true
            runCatching {
                analystRepository.analyzePendingDiscoveries(limit = 5)
            }.onSuccess { summary ->
                bannerMessage.value = if (summary.analyzedCount == 0) {
                    "All current scanner discoveries are already analyzed."
                } else {
                    "Analyzed ${summary.analyzedCount} discovery(s). Flagged: ${summary.dangerousCount + summary.highRiskCount}."
                }
            }.onFailure { ex ->
                bannerMessage.value = ex.localizedMessage ?: "Batch analysis failed."
            }
            isAnalyzing.value = false
        }
    }

    fun refreshAnalysis(existing: ProjectAnalysis, onCreated: (Long) -> Unit = {}) {
        if (isAnalyzing.value) return
        viewModelScope.launch {
            isAnalyzing.value = true
            runCatching {
                analystRepository.refreshAnalysis(existing)
            }.onSuccess { bundle ->
                if (bundle != null) {
                    bannerMessage.value = "Updated analysis saved (previous version kept in history)."
                    onCreated(bundle.analysis.id)
                }
            }.onFailure { ex ->
                bannerMessage.value = ex.localizedMessage ?: "Refresh failed."
            }
            isAnalyzing.value = false
        }
    }

    fun deleteAnalysis(analysis: ProjectAnalysis) {
        viewModelScope.launch {
            analystRepository.deleteAnalysis(analysis)
            selectedComparisonIds.value = selectedComparisonIds.value.filterNot { it == analysis.id }
            bannerMessage.value = "Removed analysis record."
        }
    }

    fun saveProviderConfig(
        type: AIProviderType,
        isEnabled: Boolean,
        isPreferred: Boolean,
        modelName: String,
        newKey: String? = null,
        clearKey: Boolean = false
    ) {
        viewModelScope.launch {
            analystRepository.saveProviderConfig(
                type = type,
                isEnabled = isEnabled,
                isPreferred = isPreferred,
                modelName = modelName,
                newKey = newKey,
                clearKey = clearKey
            )
            bannerMessage.value = "${type.displayName} settings saved locally."
        }
    }

    fun hasKeyFor(type: AIProviderType): Boolean = analystRepository.hasKeyFor(type)

    fun setAutoAnalyzeNewDiscoveries(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoAnalyzeNewDiscoveries(enabled)
        }
    }

    fun consumeBanner() {
        bannerMessage.value = null
    }
}

private data class Tuple4<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
