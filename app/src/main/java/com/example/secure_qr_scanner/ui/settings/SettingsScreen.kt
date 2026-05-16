package com.example.secure_qr_scanner.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            // General
            SettingsSectionHeader("General")
            SettingItem(
                title = "Dark Mode",
                subtitle = "Switch between light and dark theme",
                checked = state.darkMode,
                onCheckedChange = viewModel::toggleDarkMode
            )
            HorizontalDivider()
            SettingItem(
                title = "Auto Scan",
                subtitle = "Automatically scan detected QR codes",
                checked = state.autoScan,
                onCheckedChange = viewModel::toggleAutoScan
            )

            // Scanner
            SettingsSectionHeader("Scanner")
            SettingItem(
                title = "Flashlight",
                subtitle = "Turn on flash while scanning",
                checked = state.flashlight,
                onCheckedChange = viewModel::toggleFlashlight
            )

            // History
            SettingsSectionHeader("History")
            SettingItem(
                title = "Save Scan History",
                subtitle = "Keep a log of all scanned QR codes",
                checked = state.saveScanHistory,
                onCheckedChange = viewModel::toggleSaveScanHistory
            )

            // Appearance
            SettingsSectionHeader("Appearance")
            SettingItem(
                title = "High Contrast",
                subtitle = "Improve visibility for accessibility",
                checked = state.highContrast,
                onCheckedChange = viewModel::toggleHighContrast
            )

            // Notifications
            SettingsSectionHeader("Notifications")
            SettingItem(
                title = "Notifications",
                subtitle = "Receive alerts for scan activity",
                checked = state.notificationsEnabled,
                onCheckedChange = viewModel::toggleNotifications
            )
            HorizontalDivider()

            // Sensitivity Slider
            SliderSettingItem(
                title = "Sensitivity",
                subtitle = "Current: ${
                    when (state.sensitivity.toInt()) {
                        0 -> "Low"
                        1 -> "Medium"
                        else -> "High"
                    }
                }",
                value = state.sensitivity,
                valueRange = 0f..2f,
                steps = 1,
                onValueChange = viewModel::setSensitivity
            )
            HorizontalDivider()

            // Sync Interval Slider
            SliderSettingItem(
                title = "Sync Interval",
                subtitle = "Every ${state.syncInterval.toInt()} hours",
                value = state.syncInterval,
                valueRange = 1f..72f,
                steps = 0,
                onValueChange = viewModel::setSyncInterval
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp)
    )
}

@Composable
fun SettingItem(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun SliderSettingItem(
    title: String,
    subtitle: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = valueRange.start.toInt().toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueRange.endInclusive.toInt().toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true)
@Composable
fun SettingsScreenPreview() {
    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Settings") },
                    navigationIcon = {
                        IconButton(onClick = {}) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                SettingsSectionHeader("General")
                SettingItem(title = "Dark Mode", subtitle = "Switch between light and dark theme", checked = false, onCheckedChange = {})
                SettingsSectionHeader("Notifications")
                SettingItem(title = "Notifications", subtitle = "Receive alerts for scan activity", checked = true, onCheckedChange = {})
                HorizontalDivider()
                SliderSettingItem(title = "Sensitivity", subtitle = "Current: Medium", value = 1f, valueRange = 0f..2f, steps = 1, onValueChange = {})
                HorizontalDivider()
                SliderSettingItem(title = "Sync Interval", subtitle = "Every 24 hours", value = 24f, valueRange = 1f..72f, steps = 0, onValueChange = {})
            }
        }
    }
}