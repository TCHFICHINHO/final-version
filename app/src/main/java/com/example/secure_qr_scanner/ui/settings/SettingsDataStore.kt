package com.example.secure_qr_scanner.ui.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val AUTO_SCAN = booleanPreferencesKey("auto_scan")
        val FLASHLIGHT = booleanPreferencesKey("flashlight")
        val SAVE_SCAN_HISTORY = booleanPreferencesKey("save_scan_history")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
        val SENSITIVITY = floatPreferencesKey("sensitivity")
        val SYNC_INTERVAL = floatPreferencesKey("sync_interval")
        val IS_REGISTERED = booleanPreferencesKey("is_registered")
    }

    val settingsFlow: Flow<SettingsUiState> = context.dataStore.data.map { prefs ->
        SettingsUiState(
            darkMode = prefs[DARK_MODE] ?: false,
            autoScan = prefs[AUTO_SCAN] ?: false,
            flashlight = prefs[FLASHLIGHT] ?: false,
            saveScanHistory = prefs[SAVE_SCAN_HISTORY] ?: true,
            highContrast = prefs[HIGH_CONTRAST] ?: false,
            notificationsEnabled = prefs[NOTIFICATIONS] ?: true,
            sensitivity = prefs[SENSITIVITY] ?: 1f,
            syncInterval = prefs[SYNC_INTERVAL] ?: 24f,
            isRegistered = prefs[IS_REGISTERED] ?: false
        )
    }

    suspend fun saveDarkMode(value: Boolean) = context.dataStore.edit { it[DARK_MODE] = value }
    suspend fun saveAutoScan(value: Boolean) = context.dataStore.edit { it[AUTO_SCAN] = value }
    suspend fun saveFlashlight(value: Boolean) = context.dataStore.edit { it[FLASHLIGHT] = value }
    suspend fun saveScanHistory(value: Boolean) = context.dataStore.edit { it[SAVE_SCAN_HISTORY] = value }
    suspend fun saveHighContrast(value: Boolean) = context.dataStore.edit { it[HIGH_CONTRAST] = value }
    suspend fun saveNotifications(value: Boolean) = context.dataStore.edit { it[NOTIFICATIONS] = value }
    suspend fun saveSensitivity(value: Float) = context.dataStore.edit { it[SENSITIVITY] = value }
    suspend fun saveSyncInterval(value: Float) = context.dataStore.edit { it[SYNC_INTERVAL] = value }
    suspend fun saveIsRegistered(value: Boolean) = context.dataStore.edit { it[IS_REGISTERED] = value }
}