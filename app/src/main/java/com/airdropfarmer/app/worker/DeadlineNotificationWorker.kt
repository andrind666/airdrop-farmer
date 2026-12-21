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
class DeadlineNotificationWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val preferencesRepository: AppPreferencesRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val settings = preferencesRepository.settingsFlow.first()
        if (!settings.notificationsEnabled || !settings.deadlineAlertsEnabled) {
            return Result.success()
        }

        val itemTitle = inputData.getString(KEY_TITLE) ?: "Campaign Deadline"
        val message = inputData.getString(KEY_MESSAGE) ?: "Deadline is approaching soon."
        val refId = inputData.getLong(KEY_REF_ID, 0L)

        NotificationHelper.showNotification(
            context = applicationContext,
            notificationId = (20_000L + refId).toInt(),
            channelId = NotificationHelper.CHANNEL_DEADLINE,
            title = "Deadline Alert: $itemTitle",
            body = message
        )
        return Result.success()
    }

    companion object {
        const val KEY_REF_ID = "ref_id"
        const val KEY_TITLE = "title"
        const val KEY_MESSAGE = "message"
    }
}
