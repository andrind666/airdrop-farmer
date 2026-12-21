package com.airdropfarmer.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.airdropfarmer.app.data.local.CampaignStatus
import com.airdropfarmer.app.data.local.RiskStatus
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "airdrop_projects")
data class AirdropProject(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val blockchain: String,
    val category: String,
    val campaignStatus: CampaignStatus = CampaignStatus.DISCOVERED,
    val deadlineMillis: Long? = null,
    val estimatedCostUsd: Double = 0.0,
    val infoSource: String = "Manual",
    val officialUrl: String = "",
    val riskStatus: RiskStatus = RiskStatus.MEDIUM,
    val isFollowed: Boolean = false,
    val isActiveFarming: Boolean = false,
    val progressPercent: Int = 0,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)
