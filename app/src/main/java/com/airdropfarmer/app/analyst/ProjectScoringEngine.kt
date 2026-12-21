package com.airdropfarmer.app.analyst

import com.airdropfarmer.app.data.local.ConfidenceLevel
import com.airdropfarmer.app.data.local.RiskClassification
import com.airdropfarmer.app.data.local.ScoringFactorType
import com.airdropfarmer.app.data.local.VerificationStatus
import com.airdropfarmer.app.data.local.entity.ProjectScore
import com.airdropfarmer.app.scanner.engine.UrlValidator
import kotlin.math.roundToInt

data class ScoringResult(
    val overallScore: Int?, // Normalized 0..100 across known evidence, null if insufficient data
    val knownWeight: Int,
    val confidence: ConfidenceLevel,
    val factors: List<ProjectScore>
)

/**
 * Transparent 100-point scoring system across 8 weighted factors:
 * Reputation (15) + Developer (15) + Funding (10) + Community (10) +
 * Blockchain (15) + Reward Potential (15) + Transparency (10) + Security (10) = 100.
 *
 * RULE: Missing evidence NEVER receives a high score. Factors with insufficient evidence
 * return score = null (displayed as UNKNOWN in UI).
 */
object ProjectScoringEngine {

    fun score(
        subject: AnalysisSubject,
        risk: RiskClassification
    ): ScoringResult {
        val hasHttpsSite = subject.websiteUrl.isNotBlank() &&
            UrlValidator.isSafePublicUrl(subject.websiteUrl, requireHttps = true)

        val factors = listOf(
            buildReputation(subject, hasHttpsSite),
            buildDeveloper(subject),
            buildFunding(subject),
            buildCommunity(subject),
            buildBlockchain(subject),
            buildRewardPotential(subject),
            buildTransparency(subject, hasHttpsSite),
            buildSecurity(risk, hasHttpsSite)
        )

        val knownFactors = factors.filter { it.score != null }
        val knownWeight = knownFactors.sumOf { it.weight }
        val rawSum = knownFactors.sumOf { it.score ?: 0 }

        // Require at least 35 weight points of real evidence before computing a 100-point overall score
        val overallScore = if (knownWeight >= 35) {
            ((rawSum.toDouble() / knownWeight.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
        } else null

        val confidence = when {
            knownWeight >= 75 -> ConfidenceLevel.HIGH
            knownWeight >= 50 -> ConfidenceLevel.MEDIUM
            knownWeight >= 25 -> ConfidenceLevel.LOW
            else -> ConfidenceLevel.UNKNOWN
        }

        return ScoringResult(
            overallScore = overallScore,
            knownWeight = knownWeight,
            confidence = confidence,
            factors = factors
        )
    }

    private fun buildReputation(subject: AnalysisSubject, hasHttpsSite: Boolean): ProjectScore {
        val w = ScoringFactorType.PROJECT_REPUTATION.weight
        return when {
            hasHttpsSite && subject.verificationStatus == VerificationStatus.OFFICIAL_SOURCE ->
                ProjectScore(0, 0, ScoringFactorType.PROJECT_REPUTATION, 11, w, ConfidenceLevel.MEDIUM,
                    "Official HTTPS source recorded", "Matches official domain signal; external reputation audits still recommended.")
            subject.verificationStatus == VerificationStatus.DEVELOPER_REPO ->
                ProjectScore(0, 0, ScoringFactorType.PROJECT_REPUTATION, 9, w, ConfidenceLevel.LOW,
                    "Developer repository source", "Open-source presence noted without independent reputation rating.")
            else ->
                ProjectScore(0, 0, ScoringFactorType.PROJECT_REPUTATION, null, w, ConfidenceLevel.UNKNOWN,
                    "UNKNOWN", "Insufficient independent reputation evidence.")
        }
    }

    private fun buildDeveloper(subject: AnalysisSubject): ProjectScore {
        val w = ScoringFactorType.DEVELOPER_ACTIVITY.weight
        val stars = subject.activeGitHubRepoStars
        return if (stars != null) {
            val pts = when {
                stars >= 500 -> 13
                stars >= 100 -> 10
                stars >= 10 -> 7
                else -> 4
            }
            ProjectScore(0, 0, ScoringFactorType.DEVELOPER_ACTIVITY, pts, w, ConfidenceLevel.MEDIUM,
                "$stars GitHub stars", "Derived from live public GitHub repository metadata.")
        } else {
            ProjectScore(0, 0, ScoringFactorType.DEVELOPER_ACTIVITY, null, w, ConfidenceLevel.UNKNOWN,
                "UNKNOWN", "No verified public GitHub repository data collected yet.")
        }
    }

    private fun buildFunding(subject: AnalysisSubject): ProjectScore {
        val w = ScoringFactorType.FUNDING_INVESTORS.weight
        return if (!subject.fundingNote.isNullOrBlank()) {
            ProjectScore(0, 0, ScoringFactorType.FUNDING_INVESTORS, 5, w, ConfidenceLevel.LOW,
                "Unverified funding note", "User/source note present; investor disclosures are NOT independently verified.")
        } else {
            ProjectScore(0, 0, ScoringFactorType.FUNDING_INVESTORS, null, w, ConfidenceLevel.UNKNOWN,
                "UNKNOWN", "No verified funding or investor data available.")
        }
    }

    private fun buildCommunity(subject: AnalysisSubject): ProjectScore {
        val w = ScoringFactorType.COMMUNITY_ACTIVITY.weight
        return when {
            !subject.communitySignalText.isNullOrBlank() ->
                ProjectScore(0, 0, ScoringFactorType.COMMUNITY_ACTIVITY, 7, w, ConfidenceLevel.LOW,
                    "Community signal observed", "Qualitative discussion detected; bot/sybil filtering not audited.")
            subject.socialHandle.isNotBlank() ->
                ProjectScore(0, 0, ScoringFactorType.COMMUNITY_ACTIVITY, 5, w, ConfidenceLevel.LOW,
                    "Handle @${subject.socialHandle.removePrefix("@")}", "Social account exists; engagement quality is unknown.")
            else ->
                ProjectScore(0, 0, ScoringFactorType.COMMUNITY_ACTIVITY, null, w, ConfidenceLevel.UNKNOWN,
                    "UNKNOWN", "No verified community engagement metrics available.")
        }
    }

    private fun buildBlockchain(subject: AnalysisSubject): ProjectScore {
        val w = ScoringFactorType.BLOCKCHAIN_ACTIVITY.weight
        val knownChain = subject.blockchain.isNotBlank() && !subject.blockchain.equals("Unknown", ignoreCase = true)
        return when {
            knownChain && subject.hasVerifiedContractLink ->
                ProjectScore(0, 0, ScoringFactorType.BLOCKCHAIN_ACTIVITY, 10, w, ConfidenceLevel.MEDIUM,
                    "${subject.blockchain} + contract ref", "Network and explorer reference recorded; TVL not live-verified.")
            knownChain ->
                ProjectScore(0, 0, ScoringFactorType.BLOCKCHAIN_ACTIVITY, 7, w, ConfidenceLevel.LOW,
                    "Network: ${subject.blockchain}", "Blockchain identified; live on-chain transaction volume unknown.")
            else ->
                ProjectScore(0, 0, ScoringFactorType.BLOCKCHAIN_ACTIVITY, null, w, ConfidenceLevel.UNKNOWN,
                    "UNKNOWN", "Target blockchain and on-chain activity are unknown.")
        }
    }

    private fun buildRewardPotential(subject: AnalysisSubject): ProjectScore {
        val w = ScoringFactorType.REWARD_POTENTIAL.weight
        val cost = subject.estimatedCostUsd
        return if (cost != null) {
            val pts = when {
                cost == 0.0 -> 10
                cost <= 25.0 -> 8
                cost <= 75.0 -> 6
                else -> 4
            }
            ProjectScore(0, 0, ScoringFactorType.REWARD_POTENTIAL, pts, w, ConfidenceLevel.LOW,
                "Est. cost $${"%.2f".format(cost)}", "Scored solely on capital efficiency (token reward value is NOT fabricated).")
        } else {
            ProjectScore(0, 0, ScoringFactorType.REWARD_POTENTIAL, null, w, ConfidenceLevel.UNKNOWN,
                "UNKNOWN", "Token reward and farming cost are unknown.")
        }
    }

    private fun buildTransparency(subject: AnalysisSubject, hasHttpsSite: Boolean): ProjectScore {
        val w = ScoringFactorType.TRANSPARENCY.weight
        var pts = 0
        var signals = 0
        if (hasHttpsSite) { pts += 3; signals++ }
        if (subject.sourceUrl.isNotBlank()) { pts += 3; signals++ }
        if (subject.activeGitHubRepoStars != null) { pts += 2; signals++ }
        if (subject.deadlineMillis != null) { pts += 1; signals++ }

        return if (signals >= 2) {
            ProjectScore(0, 0, ScoringFactorType.TRANSPARENCY, pts.coerceAtMost(w), w, ConfidenceLevel.MEDIUM,
                "$signals transparency signals", "Based on public HTTPS URL, traceable source, repo, and deadline visibility.")
        } else {
            ProjectScore(0, 0, ScoringFactorType.TRANSPARENCY, null, w, ConfidenceLevel.UNKNOWN,
                "UNKNOWN", "Too few verifiable disclosure links.")
        }
    }

    private fun buildSecurity(risk: RiskClassification, hasHttpsSite: Boolean): ProjectScore {
        val w = ScoringFactorType.SECURITY.weight
        return when (risk) {
            RiskClassification.DANGEROUS ->
                ProjectScore(0, 0, ScoringFactorType.SECURITY, 0, w, ConfidenceLevel.HIGH,
                    "Critical scam indicators", "Severe security findings detected — avoid interaction.")
            RiskClassification.HIGH_RISK ->
                ProjectScore(0, 0, ScoringFactorType.SECURITY, 2, w, ConfidenceLevel.MEDIUM,
                    "High-risk findings", "Phishing, impersonation, or suspicious claim warnings detected.")
            RiskClassification.MEDIUM_RISK ->
                ProjectScore(0, 0, ScoringFactorType.SECURITY, 5, w, ConfidenceLevel.MEDIUM,
                    "Moderate caution", "Missing verification or non-HTTPS link warning detected.")
            RiskClassification.LOW_RISK ->
                ProjectScore(0, 0, ScoringFactorType.SECURITY, 7, w, ConfidenceLevel.LOW,
                    "Minor caution signals", "No critical warning found; manual contract review still required.")
            RiskClassification.SAFE_SIGNAL ->
                ProjectScore(0, 0, ScoringFactorType.SECURITY, if (hasHttpsSite) 8 else 6, w, ConfidenceLevel.LOW,
                    "No known warning matched", "Not a safety guarantee — smart contract audit status is unverified.")
            RiskClassification.UNKNOWN ->
                ProjectScore(0, 0, ScoringFactorType.SECURITY, null, w, ConfidenceLevel.UNKNOWN,
                    "UNKNOWN", "Insufficient evidence for security assessment.")
        }
    }
}
