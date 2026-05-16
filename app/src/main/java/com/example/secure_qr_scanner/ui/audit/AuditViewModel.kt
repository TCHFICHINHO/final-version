package com.example.secure_qr_scanner.ui.audit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuditViewModel @Inject constructor(
    private val dao: AuditLogDao
) : ViewModel() {

    val logs: StateFlow<List<AuditLog>> = dao.getAllLogs().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun addLog(qrContent: String, isSafe: Boolean) = viewModelScope.launch {
        dao.insert(AuditLog(qrContent = qrContent, isSafe = isSafe))
    }

    fun clearLogs() = viewModelScope.launch {
        dao.clearAll()
    }
}