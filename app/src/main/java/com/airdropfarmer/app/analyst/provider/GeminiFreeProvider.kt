package com.airdropfarmer.app.analyst.provider

import com.airdropfarmer.app.data.local.AIProviderType
import com.airdropfarmer.app.data.local.ProviderStatus
import com.airdropfarmer.app.data.security.SecureCredentialStore
import com.airdropfarmer.app.scanner.adapter.AdapterHttpHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Optional Gemini Free-Tier REST provider using user-supplied API key stored encrypted via Android Keystore.
 * Zero Firebase, zero hardcoded keys. Falls back automatically when unconfigured or quota-limited.
 */
@Singleton
class GeminiFreeProvider @Inject constructor(
    baseClient: OkHttpClient,
    private val credentialStore: SecureCredentialStore
) : AIProvider {

    override val providerType: AIProviderType = AIProviderType.GEMINI_FREE

    private val client: OkHttpClient = baseClient.newBuilder()
        .callTimeout(15, TimeUnit.SECONDS)
        .build()

    override fun isConfigured(): Boolean = !credentialStore.getSecret(KEY_SLOT).isNullOrBlank()

    override suspend fun generateSummary(context: AIAnalysisPromptContext): AIProviderResult =
        withContext(Dispatchers.IO) {
            val apiKey = credentialStore.getSecret(KEY_SLOT)
            if (apiKey.isNullOrBlank()) {
                return@withContext AIProviderResult.Failure(
                    provider = providerType,
                    status = ProviderStatus.NOT_CONFIGURED,
                    message = "Gemini free-tier API key is not configured."
                )
            }

            val bodyJson = JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().apply {
                        put("text", context.toSanitizedPromptText())
                    }))
                }))
            }.toString()

            val url = "https://generativelanguage.googleapis.com/v1beta/models/$DEFAULT_MODEL:generateContent"
            runCatching {
                val request = Request.Builder()
                    .url(url)
                    .header("x-goog-api-key", apiKey)
                    .post(bodyJson.toRequestBody("application/json".toMediaType()))
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (resp.code == 429) {
                        return@withContext AIProviderResult.Failure(
                            provider = providerType,
                            status = ProviderStatus.QUOTA_LIMITED,
                            message = "Gemini free quota exceeded (HTTP 429).",
                            quotaResetMillis = AdapterHttpHelper.parseRateLimitResetMillis(
                                resp.header("Retry-After"), null
                            ),
                            retryable = false
                        )
                    }
                    if (!resp.isSuccessful) {
                        return@withContext AIProviderResult.Failure(
                            provider = providerType,
                            status = ProviderStatus.ERROR,
                            message = "Gemini HTTP ${resp.code}",
                            retryable = resp.code in 500..599
                        )
                    }
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val text = json.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text")
                        ?.trim()
                        .orEmpty()

                    if (text.isBlank()) {
                        AIProviderResult.Failure(
                            provider = providerType,
                            status = ProviderStatus.ERROR,
                            message = "Gemini returned an empty response."
                        )
                    } else {
                        AIProviderResult.Success(provider = providerType, summary = text)
                    }
                }
            }.getOrElse { ex ->
                AIProviderResult.Failure(
                    provider = providerType,
                    status = ProviderStatus.ERROR,
                    message = ex.localizedMessage ?: "Gemini network error",
                    retryable = true
                )
            }
        }

    companion object {
        const val KEY_SLOT = "ai_gemini_free_key"
        const val DEFAULT_MODEL = "gemini-2.0-flash"
    }
}
