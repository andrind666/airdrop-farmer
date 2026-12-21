package com.airdropfarmer.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.airdropfarmer.app.data.local.ScheduleFrequency
import kotlinx.serialization.Serializable

@Serializable
@Entity(
    tableName = "check_in_schedules",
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
data class CheckInSchedule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val title: String,
    val frequency: ScheduleFrequency = ScheduleFrequency.DAILY,
    val customIntervalHours: Long = 24L,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val isEnabled: Boolean = true,
    val nextDueMillis: Long = System.currentTimeMillis(),
    val lastCompletedMillis: Long? = null,
    val streakCount: Int = 0,
    val deadlineNotifyHoursBefore: Int = 24,
    val createdAtMillis: Long = System.currentTimeMillis()
)
