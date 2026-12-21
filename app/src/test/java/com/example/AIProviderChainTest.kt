package com.example

import com.airdropfarmer.app.analyst.provider.AIAnalysisPromptContext
import com.airdropfarmer.app.analyst.provider.AIProvider
import com.airdropfarmer.app.analyst.provider.AIProviderChain
import com.airdropfarmer.app.analyst.provider.AIProviderResult
import com.airdropfarmer.app.analyst.provider.PromptSanitizer
import com.airdropfarmer.app.data.local.AIProviderType
import com.airdropfarmer.app.data.local.ProviderStatus
import com.airdropfarmer.app.data.local.RecommendationLevel
import com.airdropfarmer.app.data.local.RiskClassification
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AIProviderChainTest {

    private class FakeProvider(
        override val providerType: AIProviderType,
        private val configured: Boolean = true,
        private val behavior: () -> AIProviderResult
    ) : AIProvider {
        var calls: Int = 0
        override fun isConfigured(): Boolean = configured
        override suspend fun generateSummary(context: AIAnalysisPromptContext): AIProviderResult {
            calls++
            return behavior()
        }
    }

    private fun sampleContext() = AIAnalysisPromptContext(
        projectName = "Test Protocol",
        blockchain = "Base",
        overallScore = 68,
        knownWeight = 60,
        riskClassification = RiskClassification.LOW_RISK,
        riskFindingsSummary = emptyList(),
        evidenceSummary = listOf("Public GitHub repo observed"),
        missingInfo = listOf("Funding undisclosed"),
        recommendationLevel = RecommendationLevel.MEDIUM_PRIORITY
    )

    @Test
    fun preferredProviderSucceedsWithoutFallback() = runTest {
        val gemini = FakeProvider(AIProviderType.GEMINI_FREE) {
            AIProviderResult.Success(AIProviderType.GEMINI_FREE, "Gemini analysis")
        }
        val local = FakeProvider(AIProviderType.LOCAL_RULES) {
            AIProviderResult.Success(AIProviderType.LOCAL_RULES, "Local analysis")
        }
        val chain = AIProviderChain(
            providers = mapOf(AIProviderType.GEMINI_FREE to gemini, AIProviderType.LOCAL_RULES to local),
            fallbackProvider = local
        )

        val outcome = chain.execute(AIProviderType.GEMINI_FREE, emptyMap(), sampleContext())
        assertEquals(AIProviderType.GEMINI_FREE, outcome.usedProvider)
        assertEquals("Gemini analysis", outcome.summary)
        assertEquals(1, gemini.calls)
        assertEquals(0, local.calls)
    }

    @Test
    fun quotaCooldownSkipsRateLimitedProviderAndFallsBack() = runTest {
        val now = 1_000_000L
        val gemini = FakeProvider(AIProviderType.GEMINI_FREE) {
            AIProviderResult.Success(AIProviderType.GEMINI_FREE, "Should not run")
        }
        val local = FakeProvider(AIProviderType.LOCAL_RULES) {
            AIProviderResult.Success(AIProviderType.LOCAL_RULES, "Local fallback")
        }
        val chain = AIProviderChain(
            providers = mapOf(AIProviderType.GEMINI_FREE to gemini, AIProviderType.LOCAL_RULES to local),
            fallbackProvider = local
        )

        val outcome = chain.execute(
            preferred = AIProviderType.GEMINI_FREE,
            quotaResetMap = mapOf(AIProviderType.GEMINI_FREE to now + 60_000L),
            context = sampleContext(),
            nowMillis = now
        )
        assertEquals(AIProviderType.LOCAL_RULES, outcome.usedProvider)
        assertEquals(0, gemini.calls)
        val telemetry = outcome.attemptTelemetry[AIProviderType.GEMINI_FREE] as AIProviderResult.Failure
        assertEquals(ProviderStatus.QUOTA_LIMITED, telemetry.status)
    }

    @Test
    fun transientFailureRetriesOnceThenSucceeds() = runTest {
        var attempt = 0
        val gemini = FakeProvider(AIProviderType.GEMINI_FREE) {
            attempt++
            if (attempt == 1) {
                AIProviderResult.Failure(AIProviderType.GEMINI_FREE, ProviderStatus.ERROR, "HTTP 503", retryable = true)
            } else {
                AIProviderResult.Success(AIProviderType.GEMINI_FREE, "Recovered on retry")
            }
        }
        val local = FakeProvider(AIProviderType.LOCAL_RULES) {
            AIProviderResult.Success(AIProviderType.LOCAL_RULES, "Local")
        }
        val chain = AIProviderChain(
            providers = mapOf(AIProviderType.GEMINI_FREE to gemini, AIProviderType.LOCAL_RULES to local),
            fallbackProvider = local
        )

        val outcome = chain.execute(AIProviderType.GEMINI_FREE, emptyMap(), sampleContext())
        assertEquals(AIProviderType.GEMINI_FREE, outcome.usedProvider)
        assertEquals("Recovered on retry", outcome.summary)
        assertEquals(2, gemini.calls)
    }

    @Test
    fun allExternalFailuresGuaranteeLocalFallback() = runTest {
        val gemini = FakeProvider(AIProviderType.GEMINI_FREE) {
            AIProviderResult.Failure(AIProviderType.GEMINI_FREE, ProviderStatus.QUOTA_LIMITED, "HTTP 429", retryable = false)
        }
        val cloudflare = FakeProvider(AIProviderType.CLOUDFLARE_FREE) {
            AIProviderResult.Failure(AIProviderType.CLOUDFLARE_FREE, ProviderStatus.ERROR, "Timeout", retryable = true)
        }
        val local = FakeProvider(AIProviderType.LOCAL_RULES) {
            AIProviderResult.Success(AIProviderType.LOCAL_RULES, "Deterministic local output")
        }
        val chain = AIProviderChain(
            providers = mapOf(
                AIProviderType.GEMINI_FREE to gemini,
                AIProviderType.CLOUDFLARE_FREE to cloudflare,
                AIProviderType.LOCAL_RULES to local
            ),
            fallbackProvider = local
        )

        val outcome = chain.execute(AIProviderType.GEMINI_FREE, emptyMap(), sampleContext())
        assertEquals(AIProviderType.LOCAL_RULES, outcome.usedProvider)
        assertEquals(1, gemini.calls)
        assertEquals(2, cloudflare.calls) // retried once
        assertEquals(1, local.calls)
    }

    @Test
    fun promptSanitizerRedactsPrivateKeysAndSeedPhrases() {
        val raw = "Check my key 0x" + "a1b2c3d4".repeat(8) + "\nseed phrase: word1 word2 word3"
        val sanitized = PromptSanitizer.redactSensitiveData(raw)
        assertFalse(sanitized.contains("a1b2c3d4".repeat(8)))
        assertFalse(sanitized.contains("word1 word2 word3"))
        assertTrue(sanitized.contains("[REDACTED_HEX]"))
        assertTrue(sanitized.contains("[REDACTED]"))
    }
}
