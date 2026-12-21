package com.airdropfarmer.app.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.airdropfarmer.app.data.preferences.AppPreferencesRepository
import com.airdropfarmer.app.data.repository.AnalystRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/**
 * Background WorkManager worker that analyzes newly discovered Social Scanner projects.
 * Falls back cleanly to LocalAnalysisProvider when offline or when external free quotas are exhausted.
 */
@HiltWorker
class ProjectAnalysisWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val analystRepository: AnalystRepository,
    private val preferencesRepository: AppPreferencesRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val settings = preferencesRepository.settingsFlow.first()
        if (!settings.autoAnalyzeNewDiscoveries) return Result.success()

        val summary = analystRepository.analyzePendingDiscoveries(limit = 5)
        if (settings.notificationsEnabled && summary.analyzedCount > 0 && summary.flaggedNames.isNotEmpty()) {
            NotificationHelper.showNotification(
                context = applicationContext,
                notificationId = 40_999,
                channelId = NotificationHelper.CHANNEL_RISK_ALERTS,
                title = "${summary.dangerousCount + summary.highRiskCount} Risky Project(s) Flagged",
                body = "Flagged during auto-analysis: ${summary.flaggedNames.take(3).joinToString(", ")}."
            )
        }
        return Result.success()
    }
}
