package com.example.secure_qr_scanner.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.secure_qr_scanner.security.DetectionEngine
import com.example.secure_qr_scanner.security.SafetyRating
import com.example.secure_qr_scanner.ui.audit.AuditLog
import com.example.secure_qr_scanner.ui.audit.AuditLogDao
import com.example.secure_qr_scanner.ui.notifications.NotificationHelper
import com.example.secure_qr_scanner.ui.settings.SettingsDataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ScanViewModel @Inject constructor(
    private val detectionEngine: DetectionEngine,
    private val auditLogDao: AuditLogDao,
    private val notificationHelper: NotificationHelper,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _scanResult = MutableStateFlow<SafetyRating?>(null)
    val scanResult: StateFlow<SafetyRating?> = _scanResult.asStateFlow()

    private val _flashlightEnabled = MutableStateFlow(false)
    val flashlightEnabled: StateFlow<Boolean> = _flashlightEnabled.asStateFlow()

    private var lastScannedUrl: String? = null
    private var isProcessing = false

    init {
        viewModelScope.launch {
            settingsDataStore.settingsFlow.collect { settings ->
                _flashlightEnabled.value = settings.flashlight
            }
        }
    }

    fun onScanResult(rawUrl: String) {
        if (isProcessing || rawUrl == lastScannedUrl) return

        viewModelScope.launch {
            isProcessing = true
            lastScannedUrl = rawUrl

            val settings = settingsDataStore.settingsFlow.first()
            val rawRating = detectionEngine.analyse(rawUrl)
            val adjustedRating = applySensitivity(rawRating, settings.sensitivity)

            // Save to audit log only if enabled
            if (settings.saveScanHistory) {
                auditLogDao.insert(
                    AuditLog(
                        qrContent = rawUrl,
                        isSafe = adjustedRating.isSafe,
                        timestamp = System.currentTimeMillis()
                    )
                )
            }

            // Send notification if enabled
            if (settings.notificationsEnabled) {
                if (adjustedRating.isSafe) {
                    notificationHelper.showSafeNotification(rawUrl)
                } else {
                    notificationHelper.showUnsafeNotification(rawUrl)
                }
            }

            if (settings.autoScan) {
                lastScannedUrl = null
                isProcessing = false
            } else {
                _scanResult.value = adjustedRating
            }
        }
    }

    private fun applySensitivity(rating: SafetyRating, sensitivity: Float): SafetyRating {
        val newLabel = when (sensitivity.toInt()) {
            0 -> when {
                rating.score < 20 -> SafetyRating.Label.UNSAFE
                rating.score < 50 -> SafetyRating.Label.SUSPICIOUS
                else -> SafetyRating.Label.SAFE
            }
            2 -> when {
                rating.score < 60 -> SafetyRating.Label.UNSAFE
                rating.score < 80 -> SafetyRating.Label.SUSPICIOUS
                else -> SafetyRating.Label.SAFE
            }
            else -> when {
                rating.score < 40 -> SafetyRating.Label.UNSAFE
                rating.score < 70 -> SafetyRating.Label.SUSPICIOUS
                else -> SafetyRating.Label.SAFE
            }
        }
        return rating.copy(label = newLabel)
    }

    fun clearResult() {
        _scanResult.value = null
        lastScannedUrl = null
        isProcessing = false
    }
}