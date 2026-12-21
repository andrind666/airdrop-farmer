package com.airdropfarmer.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.airdropfarmer.app.data.local.CampaignType
import com.airdropfarmer.app.data.local.SourceConnectionStatus
import com.airdropfarmer.app.data.local.SourcePlatform
import com.airdropfarmer.app.data.local.entity.ScannedDiscovery
import com.airdropfarmer.app.data.local.entity.ScannerSourceConfig
import com.airdropfarmer.app.data.preferences.AppPreferencesRepository
import com.airdropfarmer.app.data.preferences.UserSettings
import com.airdropfarmer.app.data.repository.SocialScannerRepository
import com.airdropfarmer.app.worker.ScannerScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ScannerUiState(
    val sources: List<ScannerSourceConfig> = emptyList(),
    val configuredTokenMap: Map<SourcePlatform, Boolean> = emptyMap(),
    val discoveries: List<ScannedDiscovery> = emptyList(),
    val filteredDiscoveries: List<ScannedDiscovery> = emptyList(),
    val selectedPlatform: SourcePlatform? = null,
    val selectedCampaignType: CampaignType? = null,
    val settings: UserSettings = UserSettings(),
    val isScanningNow: Boolean = false,
    val statusBanner: String? = null
) {
    val totalSources: Int get() = sources.size
    val connectedSources: Int get() = sources.count { it.connectionStatus == SourceConnectionStatus.CONNECTED }
    val failedSources: Int
        get() = sources.count {
            it.connectionStatus == SourceConnectionStatus.ERROR ||
                it.connectionStatus == SourceConnectionStatus.RATE_LIMITED
        }
    val totalDiscoveries: Int get() = discoveries.size
    val newProjectsCount: Int get() = discoveries.count { it.isNew }
    val lastScanMillis: Long? get() = sources.mapNotNull { it.lastScanMillis }.maxOrNull()
}

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val scannerRepository: SocialScannerRepository,
    private val preferencesRepository: AppPreferencesRepository,
    private val scannerScheduler: ScannerScheduler
) : ViewModel() {

    private val platformFilter = MutableStateFlow<SourcePlatform?>(null)
    private val typeFilter = MutableStateFlow<CampaignType?>(null)
    private val scanningFlow = MutableStateFlow(false)
    private val bannerFlow = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            scannerRepository.ensureDefaultSourcesInitialized()
        }
    }

    val uiState: StateFlow<ScannerUiState> = combine(
        scannerRepository.sources,
        scannerRepository.discoveries,
        preferencesRepository.settingsFlow,
        combine(platformFilter, typeFilter) { p, t -> p to t },
        combine(scanningFlow, bannerFlow) { s, b -> s to b }
    ) { sources, discoveries, settings, (plat, type), (scanning, banner) ->
        val filtered = discoveries.filter { item ->
            (plat == null || item.sourcePlatform == plat) &&
                (type == null || item.campaignType == type)
        }
        ScannerUiState(
            sources = sources,
            configuredTokenMap = SourcePlatform.entries.associateWith { scannerRepository.hasCredential(it) },
            discoveries = discoveries,
            filteredDiscoveries = filtered,
            selectedPlatform = plat,
            selectedCampaignType = type,
            settings = settings,
            isScanningNow = scanning,
            statusBanner = banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ScannerUiState()
    )

    fun startScanner() {
        viewModelScope.launch {
            val interval = uiState.value.settings.scannerIntervalMinutes
            preferencesRepository.setScannerEnabled(true)
            scannerScheduler.schedulePeriodicScan(interval)
            bannerFlow.value = "Periodic scanner started (every ${interval}m when connected)."
        }
    }

    fun stopScanner() {
        viewModelScope.launch {
            preferencesRepository.setScannerEnabled(false)
            scannerScheduler.cancelPeriodicScan()
            bannerFlow.value = "Periodic scanner stopped."
        }
    }

    fun scanNow() {
        if (scanningFlow.value) return
        viewModelScope.launch {
            scanningFlow.value = true
            val summary = scannerRepository.scanAllEnabledSources()
            scanningFlow.value = false
            bannerFlow.value = if (summary.scannedSources == 0) {
                "No sources enabled. Configure sources first."
            } else {
                "Scanned ${summary.scannedSources} source(s): ${summary.newDiscoveries} new, ${summary.failedSources} issue(s)."
            }
        }
    }

    fun scanSingleSource(platform: SourcePlatform) {
        if (scanningFlow.value) return
        viewModelScope.launch {
            scanningFlow.value = true
            val summary = scannerRepository.scanSingleSource(platform)
            scanningFlow.value = false
            bannerFlow.value = if (summary.failedSources > 0) {
                "${platform.displayName} scan encountered an issue."
            } else {
                "${platform.displayName} scanned: ${summary.newDiscoveries} new signal(s)."
            }
        }
    }

    fun togglePlatformFilter(platform: SourcePlatform?) {
        platformFilter.value = if (platformFilter.value == platform) null else platform
    }

    fun toggleCampaignTypeFilter(type: CampaignType?) {
        typeFilter.value = if (typeFilter.value == type) null else type
    }

    fun addToFarming(discovery: ScannedDiscovery) {
        viewModelScope.launch {
            val (_, created) = scannerRepository.addDiscoveryToFarming(discovery)
            bannerFlow.value = if (created) {
                "Added '${discovery.projectName}' to Farming Manager."
            } else {
                "Linked to existing project (duplicate prevented)."
            }
        }
    }

    fun deleteDiscovery(discovery: ScannedDiscovery) {
        viewModelScope.launch { scannerRepository.deleteDiscovery(discovery) }
    }

    fun saveSource(
        platform: SourcePlatform,
        isEnabled: Boolean,
        targetsCsv: String,
        newToken: String?,
        clearExistingToken: Boolean
    ) {
        viewModelScope.launch {
            scannerRepository.saveSourceConfig(
                platform = platform,
                isEnabled = isEnabled,
                targetsCsv = targetsCsv,
                newToken = newToken,
                clearExistingToken = clearExistingToken
            )
            bannerFlow.value = "${platform.displayName} settings saved securely."
        }
    }

    fun saveKeywords(csv: String) {
        viewModelScope.launch {
            preferencesRepository.setScannerKeywordsCsv(csv)
            bannerFlow.value = "Detection keywords updated."
        }
    }

    fun resetKeywords() {
        viewModelScope.launch {
            preferencesRepository.setScannerKeywordsCsv(UserSettings.DEFAULT_KEYWORDS_CSV)
            bannerFlow.value = "Keywords reset to default 12."
        }
    }

    fun saveInterval(minutes: Long) {
        viewModelScope.launch {
            preferencesRepository.setScannerIntervalMinutes(minutes)
            if (uiState.value.settings.scannerEnabled) {
                scannerScheduler.schedulePeriodicScan(minutes)
            }
            bannerFlow.value = "Scan interval updated to ${minutes}m."
        }
    }

    fun consumeBanner() {
        bannerFlow.value = null
    }
}
