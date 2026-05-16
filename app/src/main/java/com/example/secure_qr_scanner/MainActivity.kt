package com.example.secure_qr_scanner

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.secure_qr_scanner.ui.audit.AuditHistoryScreen
import com.example.secure_qr_scanner.ui.home.HomeScreen
import com.example.secure_qr_scanner.ui.home.ScanScreen
import com.example.secure_qr_scanner.ui.registration.RegisterScreen
import com.example.secure_qr_scanner.ui.settings.SettingsScreen
import com.example.secure_qr_scanner.ui.settings.SettingsViewModel
import com.example.secure_qr_scanner.ui.theme.Secure_qr_scannerTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                0
            )
        }

        setContent {
            val state by settingsViewModel.uiState.collectAsState()
            val navController = rememberNavController()

            Secure_qr_scannerTheme(
                darkTheme = state.darkMode,
                highContrast = state.highContrast
            ) {
                NavHost(
                    navController = navController,
                    startDestination = "register"
                ) {
                    composable("register") {
                        RegisterScreen(
                            onRegisterSuccess = {
                                navController.navigate("home") {
                                    popUpTo("register") { inclusive = true }
                                }
                            }
                        )
                    }

                    composable("home") {
                        HomeScreen(
                            onScanClick = { navController.navigate("scan") },
                            onHistoryClick = { navController.navigate("history") },
                            onSettingsClick = {
                                navController.navigate("settings") {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable("scan") {
                        ScanScreen(
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable("history") {
                        AuditHistoryScreen(
                            onBackClick = { navController.popBackStack() }
                        )
                    }

                    composable("settings") {
                        SettingsScreen(
                            onBackClick = {
                                if (!navController.popBackStack()) {
                                    navController.navigate("home") {
                                        popUpTo(navController.graph.startDestinationId) {
                                            inclusive = true
                                        }
                                    }
                                }
                            }
                        )
                    }

                    composable("audit") {
                        AuditHistoryScreen(
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}
