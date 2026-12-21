package com.airdropfarmer.app.scanner.adapter

import com.airdropfarmer.app.data.local.SourceConnectionStatus
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.entity.ScannerSourceConfig
import com.airdropfarmer.app.data.security.SecureCredentialStore
import com.airdropfarmer.app.scanner.api.XOfficialApi
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Uses the official X (Twitter) API v2 recent search endpoint.
 * Displays NOT_CONFIGURED when no official Bearer Token has been provided by the user.
 */
@Singleton
class XSourceAdapter @Inject constructor(
    private val api: XOfficialApi,
    private val credentialStore: SecureCredentialStore
) : AirdropSourceAdapter {

    override val platform: SourcePlatform = SourcePlatform.X_TWITTER

    override fun evaluateConnectionStatus(config: ScannerSourceConfig, hasToken: Boolean): SourceConnectionStatus =
        if (!hasToken) SourceConnectionStatus.NOT_CONFIGURED else config.connectionStatus

    override suspend fun fetchLatestPosts(
        config: ScannerSourceConfig,
        keywords: List<String>
    ): AdapterScanResult {
        val token = credentialStore.getToken(platform)
        if (token.isNullOrBlank()) {
            return AdapterScanResult(
                platform = platform,
                status = SourceConnectionStatus.NOT_CONFIGURED,
                errorMessage = "Add an official X API v2 Bearer Token in Source Management."
            )
        }

        val handles = config.targetsCsv
            .split(",")
            .map { it.trim().removePrefix("@") }
            .filter { it.matches(Regex("[A-Za-z0-9_]{1,20}")) }

        val kwQuery = keywords.take(4).joinToString(" OR ") { "\"$it\"" }.ifEmpty { "airdrop OR testnet" }
        val fullQuery = if (handles.isNotEmpty()) {
            "(${handles.take(4).joinToString(" OR ") { "from:$it" }}) ($kwQuery)"
        } else "($kwQuery) -is:retweet lang:en"

        return runCatching {
            val response = api.searchRecentTweets(bearerAuth = "Bearer $token", query = fullQuery)
            if (response.code() == 429) {
                return AdapterScanResult(
                    platform = platform,
                    status = SourceConnectionStatus.RATE_LIMITED,
                    errorMessage = "X API rate limit reached.",
                    rateLimitResetMillis = AdapterHttpHelper.parseRateLimitResetMillis(
                        response.headers()["Retry-After"],
                        response.headers()["x-rate-limit-reset"]
                    )
                )
            }
            if (!response.isSuccessful) {
                return AdapterScanResult(
                    platform = platform,
                    status = SourceConnectionStatus.ERROR,
                    errorMessage = "X API HTTP ${response.code()}"
                )
            }
            val posts = response.body()?.data.orEmpty().map { tweet ->
                val published = tweet.createdAt?.let {
                    runCatching { Instant.parse(it).toEpochMilli() }.getOrNull()
                } ?: System.currentTimeMillis()
                RawScannedPost(
                    title = tweet.text.lineSequence().firstOrNull().orEmpty().take(72).ifBlank { "X Post" },
                    description = tweet.text.take(400),
                    sourceUrl = "https://x.com/i/web/status/${tweet.id}",
                    socialHandle = tweet.authorId.orEmpty(),
                    publishedAtMillis = published
                )
            }
            AdapterScanResult(
                platform = platform,
                status = SourceConnectionStatus.CONNECTED,
                posts = posts
            )
        }.getOrElse { ex ->
            AdapterScanResult(
                platform = platform,
                status = SourceConnectionStatus.ERROR,
                errorMessage = ex.localizedMessage ?: "X API network error"
            )
        }
    }
}
