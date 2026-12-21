package com.airdropfarmer.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.airdropfarmer.app.data.local.TaskMethod
import com.airdropfarmer.app.data.local.TaskStatus
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "farming_tasks",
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
data class FarmingTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val title: String,
    val instructions: String,
    val targetUrl: String = "",
    val deadlineMillis: Long? = null,
    val status: TaskStatus = TaskStatus.PENDING,
    val method: TaskMethod = TaskMethod.MANUAL,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)
