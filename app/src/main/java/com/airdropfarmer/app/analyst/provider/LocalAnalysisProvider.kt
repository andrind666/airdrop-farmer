package com.airdropfarmer.app.analyst.provider

import com.airdropfarmer.app.data.local.AIProviderType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Guaranteed on-device rule-based analyst synthesis.
 * Zero network calls, zero API key required, zero fabricated claims.
 */
@Singleton
class LocalAnalysisProvider @Inject constructor() : AIProvider {

    override val providerType: AIProviderType = AIProviderType.LOCAL_RULES

    override fun isConfigured(): Boolean = true

    override suspend fun generateSummary(context: AIAnalysisPromptContext): AIProviderResult {
        val scorePart = context.overallScore?.let {
            "Evidence-backed score is $it/100 (covering ${context.knownWeight}/100 weighted points)."
        } ?: "Overall score is UNKNOWN because only ${context.knownWeight}/100 weighted points have verifiable evidence."

        val riskPart = if (context.riskFindingsSummary.isEmpty()) {
            "Risk status: ${context.riskClassification.label} (no local warning patterns matched, which does NOT guarantee safety)."
        } else {
            "Risk status: ${context.riskClassification.label}. Warnings: ${context.riskFindingsSummary.take(2).joinToString("; ")}."
        }

        val missingPart = if (context.missingInfo.isNotEmpty()) {
            "Missing data: ${context.missingInfo.take(3).joinToString(", ")}."
        } else {
            "Primary public links recorded."
        }

        val summary = "${context.projectName} (${context.blockchain}): $scorePart $riskPart $missingPart Recommendation: ${context.recommendationLevel.label}."
        return AIProviderResult.Success(provider = providerType, summary = summary)
    }
}
