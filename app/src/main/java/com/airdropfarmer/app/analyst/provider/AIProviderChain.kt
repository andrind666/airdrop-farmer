package com.airdropfarmer.app.analyst.provider

import com.airdropfarmer.app.data.local.AIProviderType
import com.airdropfarmer.app.data.local.ProviderStatus

data class ProviderExecutionOutcome(
    val usedProvider: AIProviderType,
    val summary: String,
    val attemptTelemetry: Map<AIProviderType, AIProviderResult>
)

/**
 * Executes preferred AI provider with single retry for transient failures, respects quota cooldowns,
 * and ALWAYS falls back to LocalAnalysisProvider if external providers fail or are unconfigured.
 */
class AIProviderChain(
    private val providers: Map<AIProviderType, AIProvider>,
    private val fallbackProvider: AIProvider
) {
    suspend fun execute(
        preferred: AIProviderType,
        quotaResetMap: Map<AIProviderType, Long?>,
        context: AIAnalysisPromptContext,
        nowMillis: Long = System.currentTimeMillis()
    ): ProviderExecutionOutcome {
        val telemetry = mutableMapOf<AIProviderType, AIProviderResult>()
        val order = buildList {
            add(preferred)
            providers.keys.filter { it != preferred && it != AIProviderType.LOCAL_RULES }.forEach { add(it) }
        }

        for (type in order) {
            if (type == AIProviderType.LOCAL_RULES) break
            val provider = providers[type] ?: continue
            if (!provider.isConfigured()) {
                telemetry[type] = AIProviderResult.Failure(
                    provider = type,
                    status = ProviderStatus.NOT_CONFIGURED,
                    message = "${type.displayName} is not configured."
                )
                continue
            }
            val resetAt = quotaResetMap[type]
            if (resetAt != null && resetAt > nowMillis) {
                telemetry[type] = AIProviderResult.Failure(
                    provider = type,
                    status = ProviderStatus.QUOTA_LIMITED,
                    message = "${type.displayName} is cooling down after quota limit.",
                    quotaResetMillis = resetAt
                )
                continue
            }

            var result = provider.generateSummary(context)
            if (result is AIProviderResult.Failure && result.retryable) {
                result = provider.generateSummary(context) // single retry on transient 5xx / network drop
            }
            telemetry[type] = result

            if (result is AIProviderResult.Success) {
                return ProviderExecutionOutcome(
                    usedProvider = type,
                    summary = result.summary,
                    attemptTelemetry = telemetry
                )
            }
        }

        val localResult = fallbackProvider.generateSummary(context) as AIProviderResult.Success
        telemetry[AIProviderType.LOCAL_RULES] = localResult
        return ProviderExecutionOutcome(
            usedProvider = AIProviderType.LOCAL_RULES,
            summary = localResult.summary,
            attemptTelemetry = telemetry
        )
    }
}
