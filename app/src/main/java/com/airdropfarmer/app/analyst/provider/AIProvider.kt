package com.airdropfarmer.app.analyst.provider

import com.airdropfarmer.app.data.local.AIProviderType
import com.airdropfarmer.app.data.local.ProviderStatus
import com.airdropfarmer.app.data.local.RecommendationLevel
import com.airdropfarmer.app.data.local.RiskClassification

data class AIAnalysisPromptContext(
    val projectName: String,
    val blockchain: String,
    val overallScore: Int?,
    val knownWeight: Int,
    val riskClassification: RiskClassification,
    val riskFindingsSummary: List<String>,
    val evidenceSummary: List<String>,
    val missingInfo: List<String>,
    val recommendationLevel: RecommendationLevel
) {
    /**
     * Strips anything resembling a private key hex string or seed phrase before leaving device.
     */
    fun toSanitizedPromptText(): String {
        val raw = buildString {
            appendLine("Analyze this crypto airdrop project strictly using the facts below. Do NOT invent investors, funding, partnerships, or token allocations. Keep it under 4 sentences.")
            appendLine("Project: $projectName | Chain: $blockchain")
            appendLine("Score: ${overallScore?.let { "$it/100" } ?: "UNKNOWN"} (evidence weight: $knownWeight/100)")
            appendLine("Risk: ${riskClassification.label}")
            if (riskFindingsSummary.isNotEmpty()) appendLine("Warnings: ${riskFindingsSummary.joinToString("; ")}")
            if (evidenceSummary.isNotEmpty()) appendLine("Facts: ${evidenceSummary.joinToString("; ")}")
            if (missingInfo.isNotEmpty()) appendLine("Missing: ${missingInfo.joinToString("; ")}")
            appendLine("Recommendation: ${recommendationLevel.label}")
        }
        return PromptSanitizer.redactSensitiveData(raw)
    }
}

object PromptSanitizer {
    private val HEX_PRIVATE_KEY = Regex("""\b(0x)?[a-fA-F0-9]{64}\b""")

    fun redactSensitiveData(input: String): String =
        input.replace(HEX_PRIVATE_KEY, "[REDACTED_HEX]")
            .replace(Regex("(?i)(seed phrase|mnemonic|private key)\\s*[:=]\\s*[^\\n]+"), "$1: [REDACTED]")
}

sealed class AIProviderResult {
    data class Success(
        val provider: AIProviderType,
        val summary: String
    ) : AIProviderResult()

    data class Failure(
        val provider: AIProviderType,
        val status: ProviderStatus,
        val message: String,
        val quotaResetMillis: Long? = null,
        val retryable: Boolean = false
    ) : AIProviderResult()
}

interface AIProvider {
    val providerType: AIProviderType
    fun isConfigured(): Boolean
    suspend fun generateSummary(context: AIAnalysisPromptContext): AIProviderResult
}
