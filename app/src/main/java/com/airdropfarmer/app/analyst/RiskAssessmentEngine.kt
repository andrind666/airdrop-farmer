package com.airdropfarmer.app.analyst

import com.airdropfarmer.app.data.local.RiskClassification
import com.airdropfarmer.app.data.local.entity.RiskFinding

data class RiskAssessmentSummary(
    val classification: RiskClassification,
    val note: String
)

object RiskAssessmentEngine {

    /**
     * Evaluates overall risk classification from detected findings.
     * IMPORTANT: Never declares a project "guaranteed safe" solely from absence of warnings.
     */
    fun assess(
        subject: AnalysisSubject,
        findings: List<RiskFinding>
    ): RiskAssessmentSummary {
        if (findings.any { it.severity == RiskClassification.DANGEROUS }) {
            return RiskAssessmentSummary(
                classification = RiskClassification.DANGEROUS,
                note = "Critical scam or secret-request indicators detected. Do NOT connect wallets or sign transactions."
            )
        }
        if (findings.any { it.severity == RiskClassification.HIGH_RISK }) {
            return RiskAssessmentSummary(
                classification = RiskClassification.HIGH_RISK,
                note = "Serious phishing, impersonation, or unrealistic reward warnings detected. Manual verification required."
            )
        }
        if (findings.any { it.severity == RiskClassification.MEDIUM_RISK }) {
            return RiskAssessmentSummary(
                classification = RiskClassification.MEDIUM_RISK,
                note = "Moderate warnings or missing official domain verification detected."
            )
        }
        if (findings.any { it.severity == RiskClassification.LOW_RISK }) {
            return RiskAssessmentSummary(
                classification = RiskClassification.LOW_RISK,
                note = "Minor caution signals present. Absence of major warnings does not guarantee safety."
            )
        }

        val hasMinimumEvidence = subject.websiteUrl.isNotBlank() && subject.sourceUrl.isNotBlank()
        return if (!hasMinimumEvidence) {
            RiskAssessmentSummary(
                classification = RiskClassification.UNKNOWN,
                note = "Insufficient public evidence to classify risk. No automated check guarantees safety."
            )
        } else {
            RiskAssessmentSummary(
                classification = RiskClassification.SAFE_SIGNAL,
                note = "No known warning patterns matched local rules. This is NOT a guarantee of safety — always verify contracts manually."
            )
        }
    }
}
