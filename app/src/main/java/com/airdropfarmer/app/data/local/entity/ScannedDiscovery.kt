package com.airdropfarmer.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.airdropfarmer.app.data.local.CampaignType
import com.airdropfarmer.app.data.local.RiskStatus
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.VerificationStatus
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "scanned_discoveries",
    indices = [Index(value = ["dedupeKey"], unique = true)]
)
data class ScannedDiscovery(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectName: String,
    val description: String,
    val websiteUrl: String = "",
    val blockchain: String = "Unknown",
    val campaignType: CampaignType = CampaignType.UNCLASSIFIED,
    val sourcePlatform: SourcePlatform,
    val sourceUrl: String,
    val socialHandle: String = "",
    val discoveryDateMillis: Long = System.currentTimeMillis(),
    val deadlineMillis: Long? = null,
    val estimatedCostUsd: Double? = null,
    val verificationStatus: VerificationStatus = VerificationStatus.UNVERIFIED,
    val riskStatus: RiskStatus = RiskStatus.UNVERIFIED,
    val matchedKeywordsCsv: String = "",
    val dedupeKey: String,
    val isNew: Boolean = true,
    val addedToFarmingProjectId: Long? = null
)
