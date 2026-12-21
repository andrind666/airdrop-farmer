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
class ScannerScheduler @Inject constructor(
    private val workManager: WorkManager
) {
    fun schedulePeriodicScan(intervalMinutes: Long) {
        val safeMinutes = intervalMinutes.coerceAtLeast(15L)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<SocialScannerWorker>(safeMinutes, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .addTag(TAG_SCANNER)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelPeriodicScan() {
        workManager.cancelUniqueWork(UNIQUE_PERIODIC_NAME)
    }

    fun triggerOneTimeScan() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<SocialScannerWorker>()
            .setConstraints(constraints)
            .addTag(TAG_SCANNER)
            .build()
        workManager.enqueue(request)
    }

    companion object {
        private const val UNIQUE_PERIODIC_NAME = "social_scanner_periodic"
        private const val TAG_SCANNER = "social_scanner"
    }
}
