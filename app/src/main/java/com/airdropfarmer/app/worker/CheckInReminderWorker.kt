package com.airdropfarmer.app.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.airdropfarmer.app.data.preferences.AppPreferencesRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

@HiltWorker
class CheckInReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val preferencesRepository: AppPreferencesRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val settings = preferencesRepository.settingsFlow.first()
        if (!settings.notificationsEnabled) return Result.success()

        val title = inputData.getString(KEY_TITLE) ?: "Airdrop Check-In Due"
        val project = inputData.getString(KEY_PROJECT) ?: "Active Campaign"
        val scheduleId = inputData.getLong(KEY_SCHEDULE_ID, 0L)

        NotificationHelper.showNotification(
            context = applicationContext,
            notificationId = (10_000L + scheduleId).toInt(),
            channelId = NotificationHelper.CHANNEL_CHECK_IN,
            title = "Check-In: $title",
            body = "Time to complete your farming check-in for $project."
        )
        return Result.success()
    }

    companion object {
        const val KEY_SCHEDULE_ID = "schedule_id"
        const val KEY_TITLE = "title"
        const val KEY_PROJECT = "project_name"
    }
}
