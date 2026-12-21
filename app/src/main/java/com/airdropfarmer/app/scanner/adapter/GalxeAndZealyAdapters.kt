package com.airdropfarmer.app.scanner.adapter

import com.airdropfarmer.app.data.local.SourceConnectionStatus
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.entity.ScannerSourceConfig
import com.airdropfarmer.app.data.security.SecureCredentialStore
import com.airdropfarmer.app.scanner.api.ZealyOfficialApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Galxe official GraphQL adapter. Queries public active campaign lists when enabled by the user.
 */
@Singleton
class GalxeSourceAdapter @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val credentialStore: SecureCredentialStore
) : AirdropSourceAdapter {

    override val platform: SourcePlatform = SourcePlatform.GALXE

    override fun evaluateConnectionStatus(config: ScannerSourceConfig, hasToken: Boolean): SourceConnectionStatus =
        if (!config.isEnabled) SourceConnectionStatus.NOT_CONFIGURED else config.connectionStatus

    override suspend fun fetchLatestPosts(
        config: ScannerSourceConfig,
        keywords: List<String>
    ): AdapterScanResult = withContext(Dispatchers.IO) {
        if (!config.isEnabled) {
            return@withContext AdapterScanResult(
                platform = platform,
                status = SourceConnectionStatus.NOT_CONFIGURED,
                errorMessage = "Enable Galxe and optionally set a space alias in Source Management."
            )
        }

        val searchTerm = config.targetsCsv.split(",").firstOrNull()?.trim().orEmpty()
        val graphqlBody = JSONObject().apply {
            put(
                "query",
                """query { campaigns(input: { first: 15, listType: Newest, status: Active, searchString: "${searchTerm.replace("\"", "")}" }) { list { id name description } } }"""
            )
        }.toString()

        runCatching {
            val reqBuilder = Request.Builder()
                .url(GALXE_GRAPHQL_URL)
                .post(graphqlBody.toRequestBody("application/json".toMediaType()))
            credentialStore.getToken(platform)?.takeIf { it.isNotBlank() }?.let {
                reqBuilder.header("access-token", it)
            }
            okHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.code == 429) {
                    return@withContext AdapterScanResult(
                        platform = platform,
                        status = SourceConnectionStatus.RATE_LIMITED,
                        errorMessage = "Galxe API rate limit reached.",
                        rateLimitResetMillis = AdapterHttpHelper.parseRateLimitResetMillis(
                            resp.header("Retry-After"), null
                        )
                    )
                }
                if (!resp.isSuccessful) {
                    return@withContext AdapterScanResult(
                        platform = platform,
                        status = SourceConnectionStatus.ERROR,
                        errorMessage = "Galxe HTTP ${resp.code}"
                    )
                }
                val text = resp.body?.string().orEmpty()
                val json = JSONObject(text)
                val list = json.optJSONObject("data")?.optJSONObject("campaigns")?.optJSONArray("list")
                val posts = buildList {
                    if (list != null) {
                        for (i in 0 until list.length()) {
                            val item = list.optJSONObject(i) ?: continue
                            val id = item.optString("id")
                            val name = item.optString("name").trim()
                            if (name.isEmpty()) continue
                            val desc = item.optString("description").trim()
                            add(
                                RawScannedPost(
                                    title = name,
                                    description = desc.ifBlank { "Active Galxe quest campaign" },
                                    sourceUrl = if (id.isNotBlank()) "https://app.galxe.com/quest/$id" else "https://app.galxe.com",
                                    socialHandle = "galxe"
                                )
                            )
                        }
                    }
                }
                AdapterScanResult(
                    platform = platform,
                    status = SourceConnectionStatus.CONNECTED,
                    posts = posts
                )
            }
        }.getOrElse { ex ->
            AdapterScanResult(
                platform = platform,
                status = SourceConnectionStatus.ERROR,
                errorMessage = ex.localizedMessage ?: "Galxe connection error"
            )
        }
    }

    companion object {
        private const val GALXE_GRAPHQL_URL = "https://graphigo.prd.galaxy.eco/query"
    }
}

/**
 * Zealy official REST API adapter. Requires user API key and community subdomains.
 */
@Singleton
class ZealySourceAdapter @Inject constructor(
    private val api: ZealyOfficialApi,
    private val credentialStore: SecureCredentialStore
) : AirdropSourceAdapter {

    override val platform: SourcePlatform = SourcePlatform.ZEALY

    override fun evaluateConnectionStatus(config: ScannerSourceConfig, hasToken: Boolean): SourceConnectionStatus {
        val hasCommunities = config.targetsCsv.split(",").any { it.trim().isNotEmpty() }
        return if (!hasToken || !hasCommunities) SourceConnectionStatus.NOT_CONFIGURED else config.connectionStatus
    }

    override suspend fun fetchLatestPosts(
        config: ScannerSourceConfig,
        keywords: List<String>
    ): AdapterScanResult {
        val token = credentialStore.getToken(platform)
        val subdomains = config.targetsCsv.split(",")
            .map { it.trim().lowercase() }
            .filter { it.matches(Regex("[a-z0-9-]{2,40}")) }

        if (token.isNullOrBlank() || subdomains.isEmpty()) {
            return AdapterScanResult(
                platform = platform,
                status = SourceConnectionStatus.NOT_CONFIGURED,
                errorMessage = "Configure Zealy API Key and community subdomains in Source Management."
            )
        }

        val collected = mutableListOf<RawScannedPost>()
        var lastError: String? = null

        for (sub in subdomains.take(4)) {
            val result = runCatching {
                val resp = api.getCommunityQuests(apiKey = token, subdomain = sub)
                if (resp.code() == 429) {
                    return AdapterScanResult(
                        platform = platform,
                        status = SourceConnectionStatus.RATE_LIMITED,
                        posts = collected,
                        errorMessage = "Zealy API rate limit reached.",
                        rateLimitResetMillis = AdapterHttpHelper.parseRateLimitResetMillis(
                            resp.headers()["Retry-After"], null
                        )
                    )
                }
                if (!resp.isSuccessful) {
                    lastError = "Zealy '$sub' HTTP ${resp.code()}"
                    return@runCatching
                }
                resp.body().orEmpty().forEach { quest ->
                    if (quest.name.isNotBlank()) {
                        collected.add(
                            RawScannedPost(
                                title = "$sub: ${quest.name}",
                                description = quest.description.orEmpty().ifBlank { "Zealy quest campaign" },
                                sourceUrl = "https://zealy.io/cw/$sub/questboard",
                                socialHandle = sub
                            )
                        )
                    }
                }
            }
            if (result.isFailure) {
                lastError = result.exceptionOrNull()?.localizedMessage ?: "Zealy API error"
            }
        }

        return if (collected.isEmpty() && lastError != null) {
            AdapterScanResult(platform = platform, status = SourceConnectionStatus.ERROR, errorMessage = lastError)
        } else {
            AdapterScanResult(platform = platform, status = SourceConnectionStatus.CONNECTED, posts = collected)
        }
    }
}
