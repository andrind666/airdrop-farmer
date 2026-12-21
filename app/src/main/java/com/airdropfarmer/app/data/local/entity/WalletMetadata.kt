package com.airdropfarmer.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.airdropfarmer.app.data.local.WalletType
import kotlinx.serialization.Serializable

/**
 * Stores ONLY public, non-secret wallet metadata.
 * SECURITY RULE: Never store private keys, seed phrases, mnemonics, or keystore passwords here.
 * Phase 2 Internal Wallet will use local Android Keystore hardware-backed encryption.
 */
@Serializable
@Entity(tableName = "wallet_metadata")
data class WalletMetadata(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val publicAddress: String,
    val primaryChain: String,
    val walletType: WalletType = WalletType.WATCH_ONLY,
    val isKeystoreBacked: Boolean = false,
    val note: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
