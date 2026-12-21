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
 * Optional Cloudflare Workers AI Free-Tier provider.
 * Expects user credential stored encrypted as "ACCOUNT_ID:API_TOKEN" in SecureCredentialStore.
 */
@Singleton
class CloudflareFreeProvider @Inject constructor(
    baseClient: OkHttpClient,
    private val credentialStore: SecureCredentialStore
) : AIProvider {

    override val providerType: AIProviderType = AIProviderType.CLOUDFLARE_FREE

    private val client: OkHttpClient = baseClient.newBuilder()
        .callTimeout(15, TimeUnit.SECONDS)
        .build()

    override fun isConfigured(): Boolean = parseCredential() != null

    private fun parseCredential(): Pair<String, String>? {
        val raw = credentialStore.getSecret(KEY_SLOT)?.trim().orEmpty()
        if (!raw.contains(":")) return null
        val accountId = raw.substringBefore(":").trim()
        val token = raw.substringAfter(":").trim()
        return if (accountId.matches(Regex("[a-fA-F0-9]{16,40}")) && token.isNotBlank()) {
            accountId to token
        } else null
    }

    override suspend fun generateSummary(context: AIAnalysisPromptContext): AIProviderResult =
        withContext(Dispatchers.IO) {
            val creds = parseCredential()
                ?: return@withContext AIProviderResult.Failure(
                    provider = providerType,
                    status = ProviderStatus.NOT_CONFIGURED,
                    message = "Cloudflare credential missing (expected ACCOUNT_ID:API_TOKEN)."
                )
            val (accountId, token) = creds
            val url = "https://api.cloudflare.com/client/v4/accounts/$accountId/ai/run/$DEFAULT_MODEL"
            val bodyJson = JSONObject().apply {
                put("messages", JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", "You are a cautious crypto security analyst. Never invent facts."))
                    put(JSONObject().put("role", "user").put("content", context.toSanitizedPromptText()))
                })
            }.toString()

            runCatching {
                val request = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $token")
                    .post(bodyJson.toRequestBody("application/json".toMediaType()))
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (resp.code == 429) {
                        return@withContext AIProviderResult.Failure(
                            provider = providerType,
                            status = ProviderStatus.QUOTA_LIMITED,
                            message = "Cloudflare AI quota reached (HTTP 429).",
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
                            message = "Cloudflare HTTP ${resp.code}",
                            retryable = resp.code in 500..599
                        )
                    }
                    val json = JSONObject(resp.body?.string().orEmpty())
                    val text = json.optJSONObject("result")?.optString("response")?.trim().orEmpty()
                    if (text.isBlank()) {
                        AIProviderResult.Failure(providerType, ProviderStatus.ERROR, "Empty Cloudflare AI response.")
                    } else {
                        AIProviderResult.Success(providerType, text)
                    }
                }
            }.getOrElse { ex ->
                AIProviderResult.Failure(
                    provider = providerType,
                    status = ProviderStatus.ERROR,
                    message = ex.localizedMessage ?: "Cloudflare network error",
                    retryable = true
                )
            }
        }

    companion object {
        const val KEY_SLOT = "ai_cloudflare_free_cred"
        const val DEFAULT_MODEL = "@cf/meta/llama-3.1-8b-instruct"
    }
}
