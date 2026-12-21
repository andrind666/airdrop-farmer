package com.airdropfarmer.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.airdropfarmer.app.data.local.CurrencyOption
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "airdrop_farmer_prefs")

data class UserSettings(
    val darkThemeEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val deadlineAlertsEnabled: Boolean = true,
    val currency: CurrencyOption = CurrencyOption.USD,
    val scannerEnabled: Boolean = false,
    val scannerIntervalMinutes: Long = 60L,
    val scannerKeywordsCsv: String = DEFAULT_KEYWORDS_CSV,
    val autoAnalyzeNewDiscoveries: Boolean = true
) {
    val scannerKeywords: List<String>
        get() = scannerKeywordsCsv.split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .distinct()

    companion object {
        val DEFAULT_KEYWORDS = listOf(
            "airdrop",
            "testnet",
            "mainnet",
            "token rewards",
            "points farming",
            "retroactive rewards",
            "snapshot",
            "claim",
            "early access",
            "community rewards",
            "incentives",
            "quest campaign"
        )
        val DEFAULT_KEYWORDS_CSV = DEFAULT_KEYWORDS.joinToString(", ")
    }
}

@Singleton
class AppPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DEADLINE_ALERTS_ENABLED = booleanPreferencesKey("deadline_alerts_enabled")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val SCANNER_ENABLED = booleanPreferencesKey("scanner_enabled")
        val SCANNER_INTERVAL_MINUTES = longPreferencesKey("scanner_interval_minutes")
        val SCANNER_KEYWORDS_CSV = stringPreferencesKey("scanner_keywords_csv")
        val AUTO_ANALYZE = booleanPreferencesKey("auto_analyze_new_discoveries")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val code = prefs[Keys.CURRENCY_CODE] ?: CurrencyOption.USD.code
        val currency = CurrencyOption.entries.firstOrNull { it.code == code } ?: CurrencyOption.USD
        UserSettings(
            darkThemeEnabled = prefs[Keys.DARK_THEME] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            deadlineAlertsEnabled = prefs[Keys.DEADLINE_ALERTS_ENABLED] ?: true,
            currency = currency,
            scannerEnabled = prefs[Keys.SCANNER_ENABLED] ?: false,
            scannerIntervalMinutes = (prefs[Keys.SCANNER_INTERVAL_MINUTES] ?: 60L).coerceAtLeast(15L),
            scannerKeywordsCsv = prefs[Keys.SCANNER_KEYWORDS_CSV] ?: UserSettings.DEFAULT_KEYWORDS_CSV,
            autoAnalyzeNewDiscoveries = prefs[Keys.AUTO_ANALYZE] ?: true
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setDeadlineAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEADLINE_ALERTS_ENABLED] = enabled }
    }

    suspend fun setCurrency(currency: CurrencyOption) {
        context.dataStore.edit { it[Keys.CURRENCY_CODE] = currency.code }
    }

    suspend fun setScannerEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SCANNER_ENABLED] = enabled }
    }

    suspend fun setScannerIntervalMinutes(minutes: Long) {
        context.dataStore.edit { it[Keys.SCANNER_INTERVAL_MINUTES] = minutes.coerceAtLeast(15L) }
    }

    suspend fun setScannerKeywordsCsv(csv: String) {
        context.dataStore.edit {
            it[Keys.SCANNER_KEYWORDS_CSV] = csv.ifBlank { UserSettings.DEFAULT_KEYWORDS_CSV }
        }
    }

    suspend fun setAutoAnalyzeNewDiscoveries(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_ANALYZE] = enabled }
    }
}
