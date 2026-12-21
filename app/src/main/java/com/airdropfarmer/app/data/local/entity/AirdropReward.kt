package com.airdropfarmer.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.airdropfarmer.app.data.local.ClaimStatus
import com.airdropfarmer.app.data.local.EligibilityStatus
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "airdrop_rewards",
    foreignKeys = [
        ForeignKey(
            entity = AirdropProject::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class AirdropReward(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val eligibilityStatus: EligibilityStatus = EligibilityStatus.UNKNOWN,
    val tokenSymbol: String = "",
    val allocationAmount: Double = 0.0,
    val claimStatus: ClaimStatus = ClaimStatus.UNCLAIMED,
    val receivedAmount: Double = 0.0,
    val estimatedUsdValue: Double = 0.0,
    val transactionHash: String = "",
    val recordedAtMillis: Long = System.currentTimeMillis()
)
