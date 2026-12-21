package com.airdropfarmer.app.scanner.adapter

import com.airdropfarmer.app.data.local.SourceConnectionStatus
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.entity.ScannerSourceConfig
import com.airdropfarmer.app.data.security.SecureCredentialStore
import com.airdropfarmer.app.scanner.api.GitHubScannerApi
import com.airdropfarmer.app.scanner.engine.UrlValidator
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GitHubSourceAdapter @Inject constructor(
    private val api: GitHubScannerApi,
    private val credentialStore: SecureCredentialStore
) : AirdropSourceAdapter {

    override val platform: SourcePlatform = SourcePlatform.GITHUB

    private var cachedAtMillis: Long = 0L
    private var cachedQuery: String = ""
    private var cachedPosts: List<RawScannedPost> = emptyList()

    override fun evaluateConnectionStatus(config: ScannerSourceConfig, hasToken: Boolean): SourceConnectionStatus =
        if (!config.isEnabled) SourceConnectionStatus.IDLE else config.connectionStatus

    override suspend fun fetchLatestPosts(
        config: ScannerSourceConfig,
        keywords: List<String>
    ): AdapterScanResult {
        val topics = config.targetsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { DEFAULT_TOPICS }

        val query = topics.take(3).joinToString(" OR ")
        val now = System.currentTimeMillis()

        // Respect simple in-memory cache TTL to save GitHub unauthenticated rate limits
        if (cachedPosts.isNotEmpty() && cachedQuery == query && (now - cachedAtMillis) < CACHE_TTL_MS) {
            return AdapterScanResult(
                platform = platform,
                status = SourceConnectionStatus.CONNECTED,
                posts = cachedPosts,
                scannedAtMillis = now
            )
        }

        val token = credentialStore.getToken(platform)
        val authHeader = token?.takeIf { it.isNotBlank() }?.let { "Bearer $it" }

        return runCatching {
            val response = api.searchRepositories(query = query, authHeader = authHeader)
            val remaining = response.headers()["X-RateLimit-Remaining"]?.toIntOrNull()
            val resetHeader = response.headers()["X-RateLimit-Reset"]

            if (response.code() == 429 || (response.code() == 403 && remaining == 0)) {
                return AdapterScanResult(
                    platform = platform,
                    status = SourceConnectionStatus.RATE_LIMITED,
                    errorMessage = "GitHub rate limit reached. Add an optional PAT token or retry later.",
                    rateLimitResetMillis = AdapterHttpHelper.parseRateLimitResetMillis(
                        response.headers()["Retry-After"],
                        resetHeader
                    )
                )
            }

            if (!response.isSuccessful) {
                return AdapterScanResult(
                    platform = platform,
                    status = SourceConnectionStatus.ERROR,
                    errorMessage = "GitHub API HTTP ${response.code()}"
                )
            }

            val items = response.body()?.items.orEmpty()
            val posts = items.mapNotNull { repo ->
                if (repo.htmlUrl.isBlank() || !UrlValidator.isSafePublicUrl(repo.htmlUrl)) return@mapNotNull null
                val website = repo.homepage.orEmpty().takeIf { UrlValidator.isSafePublicUrl(it) }.orEmpty()
                val published = repo.updatedAt?.let {
                    runCatching { Instant.parse(it).toEpochMilli() }.getOrNull()
                } ?: now
                val topicsText = if (repo.topics.isNotEmpty()) " Topics: ${repo.topics.joinToString(", ")}" else ""
                RawScannedPost(
                    title = repo.name.ifBlank { repo.fullName },
                    description = (repo.description ?: "GitHub Web3 repository").trim() + topicsText,
                    sourceUrl = repo.htmlUrl,
                    websiteUrl = website,
                    socialHandle = repo.fullName.substringBefore("/"),
                    publishedAtMillis = published
                )
            }

            cachedAtMillis = now
            cachedQuery = query
            cachedPosts = posts

            AdapterScanResult(
                platform = platform,
                status = SourceConnectionStatus.CONNECTED,
                posts = posts,
                rateLimitResetMillis = if (remaining == 0) AdapterHttpHelper.parseRateLimitResetMillis(null, resetHeader) else null,
                scannedAtMillis = now
            )
        }.getOrElse { ex ->
            AdapterScanResult(
                platform = platform,
                status = SourceConnectionStatus.ERROR,
                errorMessage = ex.localizedMessage ?: "GitHub network error"
            )
        }
    }

    companion object {
        private const val CACHE_TTL_MS = 5 * 60_000L
        val DEFAULT_TOPICS = listOf("airdrop", "testnet", "web3")
    }
}
