package com.airdropfarmer.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.airdropfarmer.app.data.local.ExpenseCategory
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "farming_expenses",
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
data class FarmingExpense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val category: ExpenseCategory = ExpenseCategory.GAS,
    val amountUsd: Double,
    val nativeAmount: String = "",
    val description: String = "",
    val transactionHash: String = "",
    val spentAtMillis: Long = System.currentTimeMillis()
)
