package com.airdropfarmer.app.data.local

import kotlinx.serialization.Serializable

@Serializable
enum class RiskClassification(val label: String) {
    SAFE_SIGNAL("Safe Signal"),
    LOW_RISK("Low Risk"),
    MEDIUM_RISK("Medium Risk"),
    HIGH_RISK("High Risk"),
    DANGEROUS("Dangerous"),
    UNKNOWN("Unknown")
}

@Serializable
enum class RecommendationLevel(val label: String) {
    HIGH_PRIORITY("High Priority"),
    MEDIUM_PRIORITY("Medium Priority"),
    LOW_PRIORITY("Low Priority"),
    AVOID("Avoid"),
    INSUFFICIENT_DATA("Insufficient Data")
}

@Serializable
enum class ConfidenceLevel(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low"),
    UNKNOWN("Unknown")
}

@Serializable
enum class EvidenceFreshness(val label: String) {
    FRESH("Fresh (<24h)"),
    RECENT("Recent (<7d)"),
    STALE("Stale (>7d)"),
    UNKNOWN("Unknown")
}

@Serializable
enum class ScoringFactorType(val label: String, val weight: Int) {
    PROJECT_REPUTATION("Project Reputation", 15),
    DEVELOPER_ACTIVITY("Developer Activity", 15),
    FUNDING_INVESTORS("Funding & Investors", 10),
    COMMUNITY_ACTIVITY("Community Activity", 10),
    BLOCKCHAIN_ACTIVITY("Blockchain Activity", 15),
    REWARD_POTENTIAL("Reward Potential", 15),
    TRANSPARENCY("Transparency", 10),
    SECURITY("Security", 10);

    companion object {
        val TOTAL_WEIGHT: Int = entries.sumOf { it.weight } // 100
    }
}

@Serializable
enum class AIProviderType(val displayName: String, val requiresApiKey: Boolean, val keyHint: String) {
    LOCAL_RULES("Local Rule Engine", false, "Runs 100% on-device — no API key needed"),
    GEMINI_FREE("Gemini (Free Tier)", true, "Optional user Gemini API key (free quota)"),
    CLOUDFLARE_FREE("Cloudflare AI (Free)", true, "Optional Account ID:API Token")
}

@Serializable
enum class ProviderStatus(val label: String) {
    READY("Ready"),
    NOT_CONFIGURED("Not Configured"),
    QUOTA_LIMITED("Quota Limited"),
    ERROR("Error")
}
