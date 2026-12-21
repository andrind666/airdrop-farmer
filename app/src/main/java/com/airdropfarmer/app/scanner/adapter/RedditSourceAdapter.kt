package com.airdropfarmer.app.scanner.adapter

import com.airdropfarmer.app.data.local.SourceConnectionStatus
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.entity.ScannerSourceConfig
import com.airdropfarmer.app.scanner.api.RedditScannerApi
import com.airdropfarmer.app.scanner.engine.UrlValidator
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RedditSourceAdapter @Inject constructor(
    private val api: RedditScannerApi
) : AirdropSourceAdapter {

    override val platform: SourcePlatform = SourcePlatform.REDDIT

    override fun evaluateConnectionStatus(config: ScannerSourceConfig, hasToken: Boolean): SourceConnectionStatus =
        if (!config.isEnabled) SourceConnectionStatus.IDLE else config.connectionStatus

    override suspend fun fetchLatestPosts(
        config: ScannerSourceConfig,
        keywords: List<String>
    ): AdapterScanResult {
        val subreddits = config.targetsCsv
            .split(",")
            .map { it.trim().removePrefix("r/").removePrefix("/r/") }
            .filter { it.matches(Regex("[A-Za-z0-9_]{2,32}")) }
            .ifEmpty { DEFAULT_SUBREDDITS }

        val collected = mutableListOf<RawScannedPost>()
        var lastError: String? = null

        for (sub in subreddits.take(3)) {
            val result = runCatching {
                val response = api.fetchSubredditNew(subreddit = sub)
                if (response.code() == 429) {
                    return AdapterScanResult(
                        platform = platform,
                        status = SourceConnectionStatus.RATE_LIMITED,
                        posts = collected,
                        errorMessage = "Reddit rate limit reached (HTTP 429).",
                        rateLimitResetMillis = AdapterHttpHelper.parseRateLimitResetMillis(
                            response.headers()["Retry-After"],
                            null
                        )
                    )
                }
                if (!response.isSuccessful) {
                    lastError = "r/$sub returned HTTP ${response.code()}"
                    return@runCatching
                }
                val children = response.body()?.data?.children.orEmpty()
                children.mapNotNull { wrapper ->
                    val data = wrapper.data ?: return@mapNotNull null
                    val permalink = if (data.permalink.startsWith("/")) {
                        "https://www.reddit.com${data.permalink}"
                    } else data.permalink
                    if (!UrlValidator.isSafePublicUrl(permalink)) return@mapNotNull null
                    val external = data.url.takeIf {
                        UrlValidator.isSafePublicUrl(it) && !it.contains("reddit.com")
                    }.orEmpty()
                    collected.add(
                        RawScannedPost(
                            title = data.title.trim(),
                            description = data.selftext.take(400).ifBlank { "Shared in r/$sub" },
                            sourceUrl = permalink,
                            websiteUrl = external,
                            socialHandle = data.author,
                            publishedAtMillis = (data.createdUtc * 1000.0).toLong().takeIf { it > 0L }
                                ?: System.currentTimeMillis()
                        )
                    )
                }
            }
            if (result.isFailure) {
                lastError = result.exceptionOrNull()?.localizedMessage ?: "Reddit connection error"
            }
        }

        return if (collected.isEmpty() && lastError != null) {
            AdapterScanResult(
                platform = platform,
                status = SourceConnectionStatus.ERROR,
                errorMessage = lastError
            )
        } else {
            AdapterScanResult(
                platform = platform,
                status = SourceConnectionStatus.CONNECTED,
                posts = collected
            )
        }
    }

    companion object {
        val DEFAULT_SUBREDDITS = listOf("CryptoCurrency", "CryptoAirdrops")
    }
}
