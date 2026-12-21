package com.airdropfarmer.app.analyst

import com.airdropfarmer.app.data.local.ConfidenceLevel
import com.airdropfarmer.app.data.local.RecommendationLevel
import com.airdropfarmer.app.data.local.RiskClassification
import com.airdropfarmer.app.data.local.entity.AnalystRecommendation

object FarmingRecommendationEngine {

    fun generate(
        subject: AnalysisSubject,
        scoring: ScoringResult,
        risk: RiskClassification
    ): AnalystRecommendation {
        val score = scoring.overallScore
        val cost = subject.estimatedCostUsd
        val deadlineDays = subject.deadlineMillis?.let {
            ((it - System.currentTimeMillis()) / 86_400_000L)
        }

        if (risk == RiskClassification.DANGEROUS || risk == RiskClassification.HIGH_RISK) {
            return AnalystRecommendation(
                analysisId = 0,
                level = RecommendationLevel.AVOID,
                rationale = "Security assessment classified this project as ${risk.label}. Do not connect wallets or approve contracts.",
                suggestedNextStep = "Review the risk findings and avoid interacting with flagged URLs."
            )
        }

        if (score == null || scoring.confidence == ConfidenceLevel.UNKNOWN) {
            return AnalystRecommendation(
                analysisId = 0,
                level = RecommendationLevel.INSUFFICIENT_DATA,
                rationale = "Only ${scoring.knownWeight}/100 weight points have supporting evidence. Missing data never receives a high score.",
                suggestedNextStep = "Gather official HTTPS website, GitHub repo, and contract verification links before farming."
            )
        }

        val costEfficient = cost == null || cost <= 30.0
        val urgentValidDeadline = deadlineDays == null || deadlineDays >= 3L

        return when {
            score >= 70 && costEfficient && urgentValidDeadline &&
                (risk == RiskClassification.SAFE_SIGNAL || risk == RiskClassification.LOW_RISK) ->
                AnalystRecommendation(
                    analysisId = 0,
                    level = RecommendationLevel.HIGH_PRIORITY,
                    rationale = "Score $score/100 with ${risk.label} and reasonable cost profile (${cost?.let { "$$it" } ?: "unknown cost"}). Token rewards remain unguaranteed.",
                    suggestedNextStep = "Track official tasks carefully and set check-in reminders."
                )

            score >= 50 && urgentValidDeadline ->
                AnalystRecommendation(
                    analysisId = 0,
                    level = RecommendationLevel.MEDIUM_PRIORITY,
                    rationale = "Score $score/100 with ${scoring.confidence.label} data confidence. Monitor updates before committing large fees.",
                    suggestedNextStep = "Start with low-cost or testnet interactions only and verify contract audits."
                )

            else ->
                AnalystRecommendation(
                    analysisId = 0,
                    level = RecommendationLevel.LOW_PRIORITY,
                    rationale = "Score $score/100 or high farming cost/tight deadline reduces expected risk-adjusted efficiency.",
                    suggestedNextStep = "Keep in watchlist only; wait for stronger verifiable signals."
                )
        }
    }

    fun inferTaskDifficulty(subject: AnalysisSubject): String = when {
        subject.category.contains("Testnet", ignoreCase = true) -> "Easy (Low Cost)"
        subject.estimatedCostUsd != null && subject.estimatedCostUsd > 50.0 -> "Hard (Capital Intensive)"
        subject.taskCount >= 5 -> "Medium (Multi-Step)"
        subject.taskCount in 1..4 -> "Easy-Medium"
        else -> "Unknown"
    }
}
