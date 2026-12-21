package com.airdropfarmer.app.scanner.adapter

import com.airdropfarmer.app.data.local.SourceConnectionStatus
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.entity.ScannerSourceConfig
import com.airdropfarmer.app.data.security.SecureCredentialStore
import com.airdropfarmer.app.scanner.api.DiscordBotApi
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Uses the official Discord Bot REST API for user-allowlisted announcement Channel IDs.
 * NEVER asks for Discord user passwords or scrapes private servers.
 */
@Singleton
class DiscordSourceAdapter @Inject constructor(
    private val api: DiscordBotApi,
    private val credentialStore: SecureCredentialStore
) : AirdropSourceAdapter {

    override val platform: SourcePlatform = SourcePlatform.DISCORD

    override fun evaluateConnectionStatus(config: ScannerSourceConfig, hasToken: Boolean): SourceConnectionStatus {
        val hasChannels = parseChannelIds(config.targetsCsv).isNotEmpty()
        return if (!hasToken || !hasChannels) SourceConnectionStatus.NOT_CONFIGURED else config.connectionStatus
    }

    override suspend fun fetchLatestPosts(
        config: ScannerSourceConfig,
        keywords: List<String>
    ): AdapterScanResult {
        val token = credentialStore.getToken(platform)
        val channelIds = parseChannelIds(config.targetsCsv)
        if (token.isNullOrBlank() || channelIds.isEmpty()) {
            return AdapterScanResult(
                platform = platform,
                status = SourceConnectionStatus.NOT_CONFIGURED,
                errorMessage = "Configure Discord Bot Token and numeric Channel IDs in Sources."
            )
        }

        val collected = mutableListOf<RawScannedPost>()
        var lastError: String? = null

        for (channelId in channelIds.take(4)) {
            val result = runCatching {
                val response = api.getChannelMessages(botAuth = "Bot $token", channelId = channelId)
                if (response.code() == 429) {
                    return AdapterScanResult(
                        platform = platform,
                        status = SourceConnectionStatus.RATE_LIMITED,
                        posts = collected,
                        errorMessage = "Discord API rate limit reached.",
                        rateLimitResetMillis = AdapterHttpHelper.parseRateLimitResetMillis(
                            response.headers()["Retry-After"], null
                        )
                    )
                }
                if (!response.isSuccessful) {
                    lastError = "Discord channel $channelId HTTP ${response.code()}"
                    return@runCatching
                }
                response.body().orEmpty().forEach { msg ->
                    val content = msg.content.trim()
                    if (content.isNotEmpty()) {
                        val ts = msg.timestamp?.let {
                            runCatching { Instant.parse(it).toEpochMilli() }.getOrNull()
                        } ?: System.currentTimeMillis()
                        collected.add(
                            RawScannedPost(
                                title = content.lineSequence().firstOrNull().orEmpty().take(72),
                                description = content.take(400),
                                sourceUrl = "https://discord.com/channels/@me/$channelId/${msg.id}",
                                socialHandle = msg.author?.username.orEmpty(),
                                publishedAtMillis = ts
                            )
                        )
                    }
                }
            }
            if (result.isFailure) {
                lastError = result.exceptionOrNull()?.localizedMessage ?: "Discord API error"
            }
        }

        return if (collected.isEmpty() && lastError != null) {
            AdapterScanResult(platform = platform, status = SourceConnectionStatus.ERROR, errorMessage = lastError)
        } else {
            AdapterScanResult(platform = platform, status = SourceConnectionStatus.CONNECTED, posts = collected)
        }
    }

    private fun parseChannelIds(csv: String): List<String> =
        csv.split(",").map { it.trim() }.filter { it.matches(Regex("\\d{10,22}")) }
}
