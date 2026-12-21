package com.airdropfarmer.app.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.airdropfarmer.app.data.preferences.AppPreferencesRepository
import com.airdropfarmer.app.data.repository.SocialScannerRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/**
 * WorkManager periodic background worker for Social Scanner Engine.
 * Respects Android background execution limits (minimum 15-minute interval, NetworkType.CONNECTED).
 * Does NOT guarantee continuous 24/7 uninterrupted real-time scanning.
 */
@HiltWorker
class SocialScannerWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val scannerRepository: SocialScannerRepository,
    private val preferencesRepository: AppPreferencesRepository,
    private val analysisScheduler: AnalysisScheduler
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val settings = preferencesRepository.settingsFlow.first()
        if (!settings.scannerEnabled) return Result.success()

        val summary = scannerRepository.scanAllEnabledSources()

        if (settings.notificationsEnabled) {
            if (summary.newDiscoveries > 0) {
                NotificationHelper.showNotification(
                    context = applicationContext,
                    notificationId = 30_001,
                    channelId = NotificationHelper.CHANNEL_SCANNER,
                    title = "${summary.newDiscoveries} New Airdrop Signal(s)",
                    body = "Social Scanner discovered ${summary.newDiscoveries} new project(s) across ${summary.succeededSources} source(s)."
                )
            }
            if (summary.failedSources > 0) {
                NotificationHelper.showNotification(
                    context = applicationContext,
                    notificationId = 30_002,
                    channelId = NotificationHelper.CHANNEL_SCANNER,
                    title = "Scanner Source Issue",
                    body = "Issues on: ${summary.failedPlatformNames.joinToString(", ")}. Open Source Management for details."
                )
            }
        }
        if (settings.autoAnalyzeNewDiscoveries && summary.newDiscoveries > 0) {
            analysisScheduler.enqueuePendingAnalysis()
        }
        return Result.success()
    }
}
