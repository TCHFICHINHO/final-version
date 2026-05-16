package com.example.secure_qr_scanner.ui.registration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secure_qr_scanner.ui.settings.SettingsDataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RegistrationViewModel @Inject constructor(
    private val dataStore: SettingsDataStore
) : ViewModel() {

    val isRegistered: StateFlow<Boolean> = dataStore.settingsFlow
        .map { it.isRegistered }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun registerWithGoogle() {
        // Mock registration
        viewModelScope.launch {
            dataStore.saveIsRegistered(true)
        }
    }

    fun continueAsGuest() {
        // No action needed for now
    }
}
