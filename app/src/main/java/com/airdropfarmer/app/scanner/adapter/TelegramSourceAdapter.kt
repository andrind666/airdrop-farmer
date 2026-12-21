package com.airdropfarmer.app.scanner.adapter

import com.airdropfarmer.app.data.local.SourceConnectionStatus
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.entity.ScannerSourceConfig
import com.airdropfarmer.app.data.security.SecureCredentialStore
import com.airdropfarmer.app.scanner.api.TelegramBotApi
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Uses the official Telegram Bot API (getUpdates) for public channels where the user's own
 * bot has been added. NEVER asks for Telegram user passwords or scrapes private chats.
 */
@Singleton
class TelegramSourceAdapter @Inject constructor(
    private val api: TelegramBotApi,
    private val credentialStore: SecureCredentialStore
) : AirdropSourceAdapter {

    override val platform: SourcePlatform = SourcePlatform.TELEGRAM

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
                errorMessage = "Configure an official Telegram Bot Token in Source Management."
            )
        }

        val allowlistedChannels = config.targetsCsv
            .split(",")
            .map { it.trim().removePrefix("@").lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()

        return runCatching {
            val response = api.getUpdates(botToken = token)
            if (response.code() == 429) {
                return AdapterScanResult(
                    platform = platform,
                    status = SourceConnectionStatus.RATE_LIMITED,
                    errorMessage = "Telegram Bot API rate limit reached.",
                    rateLimitResetMillis = AdapterHttpHelper.parseRateLimitResetMillis(
                        response.headers()["Retry-After"], null
                    )
                )
            }
            if (!response.isSuccessful || response.body()?.ok != true) {
                return AdapterScanResult(
                    platform = platform,
                    status = SourceConnectionStatus.ERROR,
                    errorMessage = "Telegram API HTTP ${response.code()}"
                )
            }

            val posts = response.body()?.result.orEmpty().mapNotNull { upd ->
                val msg = upd.channelPost ?: return@mapNotNull null
                val text = (msg.text ?: msg.caption).orEmpty().trim()
                if (text.isEmpty()) return@mapNotNull null
                val username = msg.chat?.username?.lowercase().orEmpty()
                if (allowlistedChannels.isNotEmpty() && username.isNotEmpty() && username !in allowlistedChannels) {
                    return@mapNotNull null
                }
                val titleLine = text.lineSequence().firstOrNull().orEmpty().take(80)
                val sourceUrl = if (username.isNotEmpty()) {
                    "https://t.me/$username/${msg.messageId}"
                } else "https://t.me"
                RawScannedPost(
                    title = titleLine.ifBlank { msg.chat?.title ?: "Telegram Announcement" },
                    description = text.take(400),
                    sourceUrl = sourceUrl,
                    socialHandle = username,
                    publishedAtMillis = if (msg.date > 0L) msg.date * 1000L else System.currentTimeMillis()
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
                errorMessage = ex.localizedMessage ?: "Telegram Bot API error"
            )
        }
    }
}
