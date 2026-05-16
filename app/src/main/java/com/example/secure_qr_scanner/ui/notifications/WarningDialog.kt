package com.example.secure_qr_scanner.ui.notifications

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun WarningDialog(
    qrContent: String,
    onDismiss: () -> Unit,
    onProceed: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "⚠️ Unsafe QR Code Detected",
                color = MaterialTheme.colorScheme.error
            )
        },
        text = {
            Text(
                text = "This QR code has been flagged as potentially unsafe:\n\n$qrContent\n\nDo you want to proceed anyway?"
            )
        },
        confirmButton = {
            TextButton(
                onClick = onProceed,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = Color.Red
                )
            ) {
                Text("Proceed Anyway")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Go Back")
            }
        }
    )
}