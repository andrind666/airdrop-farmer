package com.airdropfarmer.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.airdropfarmer.app.data.local.CurrencyOption
import com.airdropfarmer.app.data.local.entity.WalletMetadata
import com.airdropfarmer.app.data.preferences.AppPreferencesRepository
import com.airdropfarmer.app.data.preferences.UserSettings
import com.airdropfarmer.app.data.repository.AirdropRepository
import com.airdropfarmer.app.worker.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val wallets: List<WalletMetadata> = emptyList(),
    val statusMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: AirdropRepository,
    private val preferencesRepository: AppPreferencesRepository,
    private val reminderScheduler: ReminderScheduler
) : ViewModel() {

    private val messageFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.settingsFlow,
        repository.wallets,
        messageFlow
    ) { settings, wallets, msg ->
        SettingsUiState(settings = settings, wallets = wallets, statusMessage = msg)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDarkTheme(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationsEnabled(enabled)
            if (!enabled) reminderScheduler.cancelAllReminders()
        }
    }

    fun setDeadlineAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDeadlineAlertsEnabled(enabled) }
    }

    fun setCurrency(currency: CurrencyOption) {
        viewModelScope.launch { preferencesRepository.setCurrency(currency) }
    }

    fun saveWallet(wallet: WalletMetadata) {
        viewModelScope.launch {
            repository.saveWallet(wallet)
            messageFlow.value = "Public wallet metadata saved locally."
        }
    }

    fun deleteWallet(wallet: WalletMetadata) {
        viewModelScope.launch { repository.deleteWallet(wallet) }
    }

    fun exportData(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val json = repository.exportSnapshotJson()
            onReady(json)
            messageFlow.value = "Exported local JSON snapshot."
        }
    }

    fun reloadStarterData() {
        viewModelScope.launch {
            repository.clearAllLocalData()
            repository.seedStarterData()
            messageFlow.value = "Starter airdrop dataset restored."
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            reminderScheduler.cancelAllReminders()
            repository.clearAllLocalData()
            messageFlow.value = "All local database records cleared."
        }
    }

    fun consumeMessage() {
        messageFlow.value = null
    }
}
