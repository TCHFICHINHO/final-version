package com.example.secure_qr_scanner.ui.settings

data class SettingsUiState(
    val darkMode: Boolean = false,
    val autoScan: Boolean = false,
    val flashlight: Boolean = false,
    val saveScanHistory: Boolean = true,
    val highContrast: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val sensitivity: Float = 1f,
    val syncInterval: Float = 24f,
    val isRegistered: Boolean = false
)