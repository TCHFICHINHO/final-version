package com.example.secure_qr_scanner.ui.audit

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AuditLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: AuditLog)

    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<AuditLog>>

    @Query("DELETE FROM audit_logs")
    suspend fun clearAll()

    @Query("SELECT * FROM audit_logs WHERE isSafe = 0 ORDER BY timestamp DESC")
    fun getUnsafeLogs(): Flow<List<AuditLog>>
}