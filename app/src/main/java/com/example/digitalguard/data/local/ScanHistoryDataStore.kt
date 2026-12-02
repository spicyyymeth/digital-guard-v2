package com.example.digitalguard.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.digitalguard.domain.model.ScanRecord
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.digitalGuardDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "digital_guard_prefs"
)

data class UserPreferences(
    val hasPromptedDefaultBrowser: Boolean = false,
    val autoOpenLowRisk: Boolean = true,
    val adGuardEnabled: Boolean = true
)

class ScanHistoryDataStore(private val context: Context) {

    private val gson = Gson()
    private val historyListType = object : TypeToken<List<ScanRecord>>() {}.type

    val scanHistory: Flow<List<ScanRecord>> = context.digitalGuardDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            val rawJson = prefs[KEY_SCAN_HISTORY]
            if (rawJson.isNullOrBlank()) {
                emptyList()
            } else {
                runCatching {
                    gson.fromJson<List<ScanRecord>>(rawJson, historyListType) ?: emptyList()
                }.getOrDefault(emptyList())
            }
        }

    val userPreferences: Flow<UserPreferences> = context.digitalGuardDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            UserPreferences(
                hasPromptedDefaultBrowser = prefs[KEY_HAS_PROMPTED_DEFAULT_BROWSER] ?: false,
                autoOpenLowRisk = prefs[KEY_AUTO_OPEN_LOW_RISK] ?: true,
                adGuardEnabled = prefs[KEY_ADGUARD_ENABLED] ?: true
            )
        }

    suspend fun addScanRecord(record: ScanRecord) {
        context.digitalGuardDataStore.edit { prefs ->
            val current = prefs[KEY_SCAN_HISTORY]?.let { json ->
                runCatching {
                    gson.fromJson<List<ScanRecord>>(json, historyListType) ?: emptyList()
                }.getOrDefault(emptyList())
            } ?: emptyList()

            val updated = (listOf(record) + current)
                .distinctBy { "${it.url}_${it.timestampMillis}" }
                .take(MAX_HISTORY_ITEMS)

            prefs[KEY_SCAN_HISTORY] = gson.toJson(updated)
        }
    }

    suspend fun clearScanHistory() {
        context.digitalGuardDataStore.edit { prefs ->
            prefs.remove(KEY_SCAN_HISTORY)
        }
    }

    suspend fun markDefaultBrowserPrompted() {
        context.digitalGuardDataStore.edit { prefs ->
            prefs[KEY_HAS_PROMPTED_DEFAULT_BROWSER] = true
        }
    }

    suspend fun setAutoOpenLowRisk(enabled: Boolean) {
        context.digitalGuardDataStore.edit { prefs ->
            prefs[KEY_AUTO_OPEN_LOW_RISK] = enabled
        }
    }

    suspend fun setAdGuardEnabled(enabled: Boolean) {
        context.digitalGuardDataStore.edit { prefs ->
            prefs[KEY_ADGUARD_ENABLED] = enabled
        }
    }

    private companion object {
        const val MAX_HISTORY_ITEMS = 30
        val KEY_SCAN_HISTORY = stringPreferencesKey("scan_history_json")
        val KEY_HAS_PROMPTED_DEFAULT_BROWSER = booleanPreferencesKey("has_prompted_default_browser")
        val KEY_AUTO_OPEN_LOW_RISK = booleanPreferencesKey("auto_open_low_risk")
        val KEY_ADGUARD_ENABLED = booleanPreferencesKey("adguard_family_dns_enabled")
    }
}
