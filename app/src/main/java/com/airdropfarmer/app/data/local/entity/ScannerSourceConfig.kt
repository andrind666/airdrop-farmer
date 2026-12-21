package com.airdropfarmer.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.airdropfarmer.app.data.local.SourceConnectionStatus
import com.airdropfarmer.app.data.local.SourcePlatform
import kotlinx.serialization.Serializable

/**
 * Stores non-secret configuration and runtime health for each Phase 2 social source adapter.
 * Secret API tokens and bot tokens are NEVER stored here; they live exclusively in
 * Android Keystore-backed AES-GCM encrypted storage (SecureCredentialStore).
 */
@Serializable
@Entity(tableName = "scanner_sources")
data class ScannerSourceConfig(
    @PrimaryKey val platform: SourcePlatform,
    val isEnabled: Boolean = false,
    val targetsCsv: String = "",
    val connectionStatus: SourceConnectionStatus = SourceConnectionStatus.NOT_CONFIGURED,
    val lastScanMillis: Long? = null,
    val lastSuccessMillis: Long? = null,
    val lastErrorMessage: String? = null,
    val rateLimitResetMillis: Long? = null,
    val itemsFoundLastScan: Int = 0
)
