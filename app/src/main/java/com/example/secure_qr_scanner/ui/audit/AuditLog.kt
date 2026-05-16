package com.example.secure_qr_scanner.ui.audit

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "audit_logs")
data class AuditLog(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val qrContent: String,
    val isSafe: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)