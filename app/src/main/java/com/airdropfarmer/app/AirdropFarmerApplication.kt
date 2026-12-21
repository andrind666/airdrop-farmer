package com.airdropfarmer.app

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.airdropfarmer.app.data.repository.AirdropRepository
import com.airdropfarmer.app.data.repository.AnalystRepository
import com.airdropfarmer.app.data.repository.SocialScannerRepository
import com.airdropfarmer.app.worker.NotificationHelper
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class AirdropFarmerApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var repository: AirdropRepository
    @Inject lateinit var scannerRepository: SocialScannerRepository
    @Inject lateinit var analystRepository: AnalystRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        appScope.launch {
            repository.ensureSeededIfEmpty()
            scannerRepository.ensureDefaultSourcesInitialized()
            analystRepository.ensureDefaultProvidersInitialized()
        }
    }
}
