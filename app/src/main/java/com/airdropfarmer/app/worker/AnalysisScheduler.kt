package com.airdropfarmer.app.worker

import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AnalysisScheduler @Inject constructor(
    private val workManager: WorkManager
) {
    fun enqueuePendingAnalysis() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<ProjectAnalysisWorker>()
            .setConstraints(constraints)
            .addTag(TAG_ANALYST)
            .build()
        workManager.enqueue(request)
    }

    fun schedulePeriodicAnalysis(intervalHours: Long = 6L) {
        val safeHours = intervalHours.coerceAtLeast(1L)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<ProjectAnalysisWorker>(safeHours, TimeUnit.HOURS)
            .setConstraints(constraints)
            .addTag(TAG_ANALYST)
            .build()
        workManager.enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelPeriodicAnalysis() {
        workManager.cancelUniqueWork(UNIQUE_PERIODIC_NAME)
    }

    companion object {
        private const val UNIQUE_PERIODIC_NAME = "project_analysis_periodic"
        private const val TAG_ANALYST = "ai_analyst"
    }
}
