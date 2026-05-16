package com.example.secure_qr_scanner.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secure_qr_scanner.ui.settings.SettingsDataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationUiState(
    val showWarningDialog: Boolean = false,
    val currentQrContent: String = ""
)

@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val notificationHelper: NotificationHelper,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationUiState())
    val uiState: StateFlow<NotificationUiState> = _uiState.asStateFlow()

    fun onQrScanned(qrContent: String, isSafe: Boolean) {
        viewModelScope.launch {
            val settings = settingsDataStore.settingsFlow.first()
            if (!settings.notificationsEnabled) return@launch

            if (isSafe) {
                notificationHelper.showSafeNotification(qrContent)
            } else {
                notificationHelper.showUnsafeNotification(qrContent)
                _uiState.update {
                    it.copy(
                        showWarningDialog = true,
                        currentQrContent = qrContent
                    )
                }
            }
        }
    }

    fun dismissWarning() {
        _uiState.update { it.copy(showWarningDialog = false) }
    }
}