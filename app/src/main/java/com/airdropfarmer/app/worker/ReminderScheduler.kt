package com.airdropfarmer.app.worker

import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.airdropfarmer.app.data.local.entity.CheckInSchedule
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderScheduler @Inject constructor(
    private val workManager: WorkManager
) {
    fun scheduleCheckIn(schedule: CheckInSchedule, projectName: String) {
        val uniqueName = checkInWorkName(schedule.id)
        if (!schedule.isEnabled) {
            workManager.cancelUniqueWork(uniqueName)
            return
        }

        val repeatHours = schedule.customIntervalHours.coerceAtLeast(1L)
        val initialDelayMs = (schedule.nextDueMillis - System.currentTimeMillis()).coerceAtLeast(60_000L)
        val input = Data.Builder()
            .putLong(CheckInReminderWorker.KEY_SCHEDULE_ID, schedule.id)
            .putString(CheckInReminderWorker.KEY_TITLE, schedule.title)
            .putString(CheckInReminderWorker.KEY_PROJECT, projectName)
            .build()

        val request = PeriodicWorkRequestBuilder<CheckInReminderWorker>(repeatHours, TimeUnit.HOURS)
            .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
            .setInputData(input)
            .addTag(TAG_CHECK_IN)
            .build()

        workManager.enqueueUniquePeriodicWork(
            uniqueName,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelCheckIn(scheduleId: Long) {
        workManager.cancelUniqueWork(checkInWorkName(scheduleId))
    }

    fun scheduleDeadlineAlert(
        refId: Long,
        title: String,
        deadlineMillis: Long,
        hoursBefore: Int = 24
    ) {
        val triggerAt = deadlineMillis - (hoursBefore * 3_600_000L)
        val delayMs = triggerAt - System.currentTimeMillis()
        if (delayMs <= 0L) return

        val input = Data.Builder()
            .putLong(DeadlineNotificationWorker.KEY_REF_ID, refId)
            .putString(DeadlineNotificationWorker.KEY_TITLE, title)
            .putString(
                DeadlineNotificationWorker.KEY_MESSAGE,
                "$title deadline is within $hoursBefore hours. Check progress in AI Airdrop Farmer."
            )
            .build()

        val request = OneTimeWorkRequestBuilder<DeadlineNotificationWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setInputData(input)
            .addTag(TAG_DEADLINE)
            .build()

        workManager.enqueueUniqueWork(
            "deadline_alert_$refId",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelAllReminders() {
        workManager.cancelAllWorkByTag(TAG_CHECK_IN)
        workManager.cancelAllWorkByTag(TAG_DEADLINE)
    }

    private fun checkInWorkName(id: Long) = "checkin_schedule_$id"

    companion object {
        private const val TAG_CHECK_IN = "airdrop_checkin"
        private const val TAG_DEADLINE = "airdrop_deadline"
    }
}
