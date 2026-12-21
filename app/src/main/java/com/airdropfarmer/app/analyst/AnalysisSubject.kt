package com.airdropfarmer.app.analyst

import com.airdropfarmer.app.data.local.EvidenceFreshness
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.VerificationStatus

/**
 * Pure factual input passed to the AI Analyst & Scam Detection engines.
 * Nullable fields explicitly represent UNKNOWN / missing data — never fabricated defaults.
 */
data class AnalysisSubject(
    val subjectKey: String,
    val projectId: Long? = null,
    val discoveryId: Long? = null,
    val projectName: String,
    val description: String = "",
    val websiteUrl: String = "",
    val sourceUrl: String = "",
    val socialHandle: String = "",
    val sourcePlatform: SourcePlatform? = null,
    val verificationStatus: VerificationStatus = VerificationStatus.UNVERIFIED,
    val blockchain: String = "Unknown",
    val category: String = "",
    val infoSource: String = "",
    val estimatedCostUsd: Double? = null,
    val deadlineMillis: Long? = null,
    val lastUpdatedMillis: Long? = null,
    val taskCount: Int = 0,
    val completedTaskCount: Int = 0,
    val activeGitHubRepoStars: Int? = null,
    val activeGitHubOpenIssues: Int? = null,
    val hasVerifiedContractLink: Boolean = false,
    val fundingNote: String? = null,
    val communitySignalText: String? = null
)

object FreshnessHelper {
    private const val DAY_MS = 86_400_000L

    fun evaluate(timestampMillis: Long?, nowMillis: Long = System.currentTimeMillis()): EvidenceFreshness {
        if (timestampMillis == null || timestampMillis <= 0L) return EvidenceFreshness.UNKNOWN
        val age = (nowMillis - timestampMillis).coerceAtLeast(0L)
        return when {
            age <= DAY_MS -> EvidenceFreshness.FRESH
            age <= 7 * DAY_MS -> EvidenceFreshness.RECENT
            else -> EvidenceFreshness.STALE
        }
    }
}
