package com.airdropfarmer.app.analyst

import com.airdropfarmer.app.analyst.provider.AIAnalysisPromptContext
import com.airdropfarmer.app.analyst.provider.AIProviderChain
import com.airdropfarmer.app.analyst.provider.AIProviderResult
import com.airdropfarmer.app.analyst.provider.CloudflareFreeProvider
import com.airdropfarmer.app.analyst.provider.GeminiFreeProvider
import com.airdropfarmer.app.analyst.provider.LocalAnalysisProvider
import com.airdropfarmer.app.data.local.AIProviderType
import com.airdropfarmer.app.data.local.entity.AnalystRecommendation
import com.airdropfarmer.app.data.local.entity.ProjectAnalysis
import com.airdropfarmer.app.data.local.entity.ProjectEvidence
import com.airdropfarmer.app.data.local.entity.ProjectScore
import com.airdropfarmer.app.data.local.entity.RiskFinding
import javax.inject.Inject
import javax.inject.Singleton

data class FullAnalysisBundle(
    val analysis: ProjectAnalysis,
    val evidence: List<ProjectEvidence>,
    val findings: List<RiskFinding>,
    val scores: List<ProjectScore>,
    val recommendation: AnalystRecommendation,
    val providerTelemetry: Map<AIProviderType, AIProviderResult>
)

@Singleton
class AirdropAnalyst @Inject constructor(
    private val intelligenceEngine: ProjectIntelligenceEngine,
    private val localProvider: LocalAnalysisProvider,
    private val geminiFreeProvider: GeminiFreeProvider,
    private val cloudflareFreeProvider: CloudflareFreeProvider
) {
    private val providerChain = AIProviderChain(
        providers = mapOf(
            AIProviderType.LOCAL_RULES to localProvider,
            AIProviderType.GEMINI_FREE to geminiFreeProvider,
            AIProviderType.CLOUDFLARE_FREE to cloudflareFreeProvider
        ),
        fallbackProvider = localProvider
    )

    suspend fun analyze(
        rawSubject: AnalysisSubject,
        preferredProvider: AIProviderType,
        quotaResetMap: Map<AIProviderType, Long?> = emptyMap(),
        enrichNetwork: Boolean = true
    ): FullAnalysisBundle {
        val now = System.currentTimeMillis()
        val subject = if (enrichNetwork) {
            intelligenceEngine.enrichFromPublicGitHubIfApplicable(rawSubject)
        } else rawSubject

        val collected = EvidenceCollector.collect(subject, now)
        val findings = ScamDetectionEngine.inspect(subject)
        val riskSummary = RiskAssessmentEngine.assess(subject, findings)
        val scoring = ProjectScoringEngine.score(subject, riskSummary.classification)
        val recommendation = FarmingRecommendationEngine.generate(subject, scoring, riskSummary.classification)

        val promptContext = AIAnalysisPromptContext(
            projectName = subject.projectName,
            blockchain = subject.blockchain,
            overallScore = scoring.overallScore,
            knownWeight = scoring.knownWeight,
            riskClassification = riskSummary.classification,
            riskFindingsSummary = findings.map { "${it.severity.label}: ${it.title}" },
            evidenceSummary = collected.evidence.map { it.claim },
            missingInfo = collected.missingInformation,
            recommendationLevel = recommendation.level
        )

        val outcome = providerChain.execute(
            preferred = preferredProvider,
            quotaResetMap = quotaResetMap,
            context = promptContext,
            nowMillis = now
        )

        val analysis = ProjectAnalysis(
            subjectKey = subject.subjectKey,
            projectId = subject.projectId,
            discoveryId = subject.discoveryId,
            projectName = subject.projectName,
            websiteUrl = subject.websiteUrl,
            sourceUrl = subject.sourceUrl,
            blockchain = subject.blockchain,
            overallScore = scoring.overallScore,
            maxScoredWeight = scoring.knownWeight,
            riskClassification = riskSummary.classification,
            recommendationLevel = recommendation.level,
            confidenceLevel = scoring.confidence,
            dataFreshness = FreshnessHelper.evaluate(subject.lastUpdatedMillis, now),
            providerUsed = outcome.usedProvider,
            summary = outcome.summary,
            missingInfoCsv = collected.missingInformation.joinToString(" | "),
            estimatedCostUsd = subject.estimatedCostUsd,
            deadlineMillis = subject.deadlineMillis,
            taskDifficulty = FarmingRecommendationEngine.inferTaskDifficulty(subject),
            analyzedAtMillis = now
        )

        return FullAnalysisBundle(
            analysis = analysis,
            evidence = collected.evidence,
            findings = findings,
            scores = scoring.factors,
            recommendation = recommendation,
            providerTelemetry = outcome.attemptTelemetry
        )
    }
}
