package com.example.secure_qr_scanner.data

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.secure_qr_scanner.ui.audit.AuditLog
import com.example.secure_qr_scanner.ui.audit.AuditLogDao

@Database(entities = [AuditLog::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun auditLogDao(): AuditLogDao
}