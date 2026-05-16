package com.example.secure_qr_scanner.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val dataStore: SettingsDataStore
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = dataStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun toggleDarkMode(enabled: Boolean) = viewModelScope.launch { dataStore.saveDarkMode(enabled) }
    fun toggleAutoScan(enabled: Boolean) = viewModelScope.launch { dataStore.saveAutoScan(enabled) }
    fun toggleFlashlight(enabled: Boolean) = viewModelScope.launch { dataStore.saveFlashlight(enabled) }
    fun toggleSaveScanHistory(enabled: Boolean) = viewModelScope.launch { dataStore.saveScanHistory(enabled) }
    fun toggleHighContrast(enabled: Boolean) = viewModelScope.launch { dataStore.saveHighContrast(enabled) }
    fun toggleNotifications(enabled: Boolean) = viewModelScope.launch { dataStore.saveNotifications(enabled) }
    fun setSensitivity(value: Float) = viewModelScope.launch { dataStore.saveSensitivity(value) }
    fun setSyncInterval(value: Float) = viewModelScope.launch { dataStore.saveSyncInterval(value) }
}