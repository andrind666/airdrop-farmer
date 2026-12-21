package com.airdropfarmer.app.scanner.adapter

import com.airdropfarmer.app.data.local.SourceConnectionStatus
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.entity.ScannerSourceConfig

data class RawScannedPost(
    val title: String,
    val description: String,
    val sourceUrl: String,
    val websiteUrl: String = "",
    val socialHandle: String = "",
    val publishedAtMillis: Long = System.currentTimeMillis(),
    val deadlineMillis: Long? = null,
    val estimatedCostUsd: Double? = null
)

data class AdapterScanResult(
    val platform: SourcePlatform,
    val status: SourceConnectionStatus,
    val posts: List<RawScannedPost> = emptyList(),
    val errorMessage: String? = null,
    val rateLimitResetMillis: Long? = null,
    val scannedAtMillis: Long = System.currentTimeMillis()
)

interface AirdropSourceAdapter {
    val platform: SourcePlatform
    val sourceName: String
        get() = platform.displayName

    fun evaluateConnectionStatus(config: ScannerSourceConfig, hasToken: Boolean): SourceConnectionStatus

    suspend fun fetchLatestPosts(
        config: ScannerSourceConfig,
        keywords: List<String>
    ): AdapterScanResult
}

object AdapterHttpHelper {
    fun parseRateLimitResetMillis(retryAfterHeader: String?, resetEpochSecondsHeader: String?): Long? {
        retryAfterHeader?.trim()?.toLongOrNull()?.let { seconds ->
            return System.currentTimeMillis() + seconds.coerceAtLeast(1L) * 1000L
        }
        resetEpochSecondsHeader?.trim()?.toLongOrNull()?.let { epochSec ->
            val ms = epochSec * 1000L
            if (ms > System.currentTimeMillis()) return ms
        }
        return System.currentTimeMillis() + 15 * 60_000L
    }
}
