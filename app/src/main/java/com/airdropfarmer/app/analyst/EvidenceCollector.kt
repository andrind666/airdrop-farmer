package com.airdropfarmer.app.analyst

import com.airdropfarmer.app.data.local.entity.ProjectEvidence
import com.airdropfarmer.app.scanner.engine.UrlValidator

data class CollectedEvidenceResult(
    val evidence: List<ProjectEvidence>,
    val missingInformation: List<String>
)

object EvidenceCollector {

    fun collect(subject: AnalysisSubject, nowMillis: Long = System.currentTimeMillis()): CollectedEvidenceResult {
        val items = mutableListOf<ProjectEvidence>()
        val missing = mutableListOf<String>()
        val freshness = FreshnessHelper.evaluate(subject.lastUpdatedMillis, nowMillis)

        // Website / official announcement
        if (subject.websiteUrl.isNotBlank() && UrlValidator.isSafePublicUrl(subject.websiteUrl, requireHttps = true)) {
            items += ProjectEvidence(
                analysisId = 0,
                category = "Official Website",
                claim = "Public HTTPS domain recorded: ${UrlValidator.extractDomain(subject.websiteUrl)}. Note: HTTPS alone does not prove legitimacy.",
                sourceUrl = subject.websiteUrl,
                isVerifiedFact = true,
                freshness = freshness,
                collectedAtMillis = nowMillis
            )
        } else if (subject.websiteUrl.isBlank()) {
            missing += "Official HTTPS website"
        }

        // Source origin
        if (subject.sourceUrl.isNotBlank()) {
            items += ProjectEvidence(
                analysisId = 0,
                category = "Source Announcement",
                claim = "Discovered via ${subject.sourcePlatform?.displayName ?: subject.infoSource.ifBlank { "Manual entry" }} (${subject.verificationStatus.label}).",
                sourceUrl = subject.sourceUrl,
                isVerifiedFact = subject.verificationStatus.name == "OFFICIAL_SOURCE" || subject.verificationStatus.name == "DEVELOPER_REPO",
                freshness = freshness,
                collectedAtMillis = nowMillis
            )
        } else {
            missing += "Verifiable announcement source URL"
        }

        // GitHub / Developer activity
        if (subject.activeGitHubRepoStars != null) {
            items += ProjectEvidence(
                analysisId = 0,
                category = "Developer Activity",
                claim = "Public GitHub repo observed with ${subject.activeGitHubRepoStars} stars and ${subject.activeGitHubOpenIssues ?: 0} open issues.",
                sourceUrl = subject.sourceUrl,
                isVerifiedFact = true,
                freshness = freshness,
                collectedAtMillis = nowMillis
            )
        } else {
            missing += "Verified GitHub repository activity"
        }

        // Funding & Investors (never fabricated)
        if (!subject.fundingNote.isNullOrBlank()) {
            items += ProjectEvidence(
                analysisId = 0,
                category = "Funding & Investors",
                claim = subject.fundingNote,
                sourceUrl = subject.sourceUrl,
                isVerifiedFact = false,
                freshness = freshness,
                collectedAtMillis = nowMillis
            )
        } else {
            missing += "Verified funding and investor disclosures"
        }

        // Community activity
        if (!subject.communitySignalText.isNullOrBlank()) {
            items += ProjectEvidence(
                analysisId = 0,
                category = "Community Activity",
                claim = subject.communitySignalText,
                sourceUrl = subject.sourceUrl,
                isVerifiedFact = false,
                freshness = freshness,
                collectedAtMillis = nowMillis
            )
        } else if (subject.socialHandle.isNotBlank()) {
            items += ProjectEvidence(
                analysisId = 0,
                category = "Community Activity",
                claim = "Social handle recorded: @${subject.socialHandle.removePrefix("@")}. Follower authenticity not independently audited.",
                sourceUrl = subject.sourceUrl,
                isVerifiedFact = false,
                freshness = freshness,
                collectedAtMillis = nowMillis
            )
        } else {
            missing += "Independent community activity metrics"
        }

        // Blockchain & smart contract
        if (subject.blockchain.isNotBlank() && !subject.blockchain.equals("Unknown", ignoreCase = true)) {
            items += ProjectEvidence(
                analysisId = 0,
                category = "Blockchain Activity",
                claim = "Associated ecosystem: ${subject.blockchain}. On-chain TVL/tx volume requires live RPC/explorer verification.",
                sourceUrl = subject.websiteUrl.ifBlank { subject.sourceUrl },
                isVerifiedFact = true,
                freshness = freshness,
                collectedAtMillis = nowMillis
            )
        } else {
            missing += "Confirmed blockchain network"
        }

        if (subject.hasVerifiedContractLink) {
            items += ProjectEvidence(
                analysisId = 0,
                category = "Smart Contract",
                claim = "Public explorer/contract reference present. Audit status still requires manual review.",
                sourceUrl = subject.sourceUrl,
                isVerifiedFact = false,
                freshness = freshness,
                collectedAtMillis = nowMillis
            )
        } else {
            missing += "Verified smart contract address & audit report"
        }

        if (subject.estimatedCostUsd == null) {
            missing += "Estimated farming cost"
        }
        if (subject.deadlineMillis == null) {
            missing += "Confirmed campaign deadline"
        }
        missing += "Confirmed tokenomics / allocation rules"

        return CollectedEvidenceResult(
            evidence = items,
            missingInformation = missing.distinct()
        )
    }
}
