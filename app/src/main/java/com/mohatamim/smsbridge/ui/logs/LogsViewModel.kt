package com.mohatamim.smsbridge.ui.logs

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohatamim.smsbridge.core.util.ExportHelper
import com.mohatamim.smsbridge.core.util.TimeFormatter
import com.mohatamim.smsbridge.data.database.DeliveryLogEntity
import com.mohatamim.smsbridge.data.model.SmsStatus
import com.mohatamim.smsbridge.data.repository.SmsBridgeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

enum class LogDateFilter(val label: String) {
    ALL("All dates"),
    TODAY("Today"),
    LAST_7_DAYS("Last 7 days"),
    LAST_30_DAYS("Last 30 days")
}

data class LogsUiState(
    val logs: List<DeliveryLogEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedStatus: SmsStatus? = null,
    val selectedDateFilter: LogDateFilter = LogDateFilter.ALL,
    val selectedLog: DeliveryLogEntity? = null,
    val feedbackMessage: String? = null
)

@HiltViewModel
class LogsViewModel @Inject constructor(
    private val repository: SmsBridgeRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedStatus = MutableStateFlow<SmsStatus?>(null)
    private val selectedDateFilter = MutableStateFlow(LogDateFilter.ALL)
    private val selectedLog = MutableStateFlow<DeliveryLogEntity?>(null)
    private val feedback = MutableStateFlow<String?>(null)

    val uiState: StateFlow<LogsUiState> = combine(
        repository.allLogs,
        combine(searchQuery, selectedStatus, selectedDateFilter) { q, s, d -> Triple(q, s, d) },
        combine(selectedLog, feedback) { l, f -> l to f }
    ) { allLogs, filters, tail ->
        val query = filters.first.trim().lowercase()
        val statusFilter = filters.second
        val dateFilter = filters.third
        val now = System.currentTimeMillis()
        val todayKey = TimeFormatter.formatDateKey(now)

        val filtered = allLogs.filter { log ->
            val matchesStatus = statusFilter == null || log.status == statusFilter.name
            val matchesDate = when (dateFilter) {
                LogDateFilter.ALL -> true
                LogDateFilter.TODAY -> TimeFormatter.formatDateKey(log.requestAt) == todayKey
                LogDateFilter.LAST_7_DAYS -> (now - log.requestAt) <= 7L * 24 * 60 * 60 * 1000
                LogDateFilter.LAST_30_DAYS -> (now - log.requestAt) <= 30L * 24 * 60 * 60 * 1000
            }
            val matchesQuery = query.isEmpty() ||
                log.eventId.lowercase().contains(query) ||
                log.sender.lowercase().contains(query) ||
                (log.errorDescription?.lowercase()?.contains(query) == true) ||
                (log.httpCode?.toString()?.contains(query) == true)
            matchesStatus && matchesDate && matchesQuery
        }

        LogsUiState(
            logs = filtered,
            searchQuery = filters.first,
            selectedStatus = statusFilter,
            selectedDateFilter = dateFilter,
            selectedLog = tail.first,
            feedbackMessage = tail.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LogsUiState()
    )

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun selectStatus(status: SmsStatus?) {
        selectedStatus.value = status
    }

    fun selectDateFilter(filter: LogDateFilter) {
        selectedDateFilter.value = filter
    }

    fun openLogDetail(log: DeliveryLogEntity) {
        selectedLog.value = log
    }

    fun closeLogDetail() {
        selectedLog.value = null
    }

    fun deleteLog(id: Long) {
        viewModelScope.launch {
            repository.deleteLog(id)
            if (selectedLog.value?.id == id) selectedLog.value = null
            feedback.value = "Log entry deleted."
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            repository.clearAllLogs()
            feedback.value = "All delivery logs cleared."
        }
    }

    fun exportLogs(context: Context, uri: Uri, asCsv: Boolean) {
        viewModelScope.launch {
            val content = withContext(Dispatchers.Default) {
                val snapshot = uiState.value.logs
                if (asCsv) ExportHelper.toCsv(snapshot) else ExportHelper.toJson(snapshot)
            }
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(content.toByteArray(Charsets.UTF_8))
                    } != null
                }.getOrDefault(false)
            }
            feedback.value = if (success) {
                "Exported ${uiState.value.logs.size} sanitized log(s) as ${if (asCsv) "CSV" else "JSON"}."
            } else {
                "Failed to write export file."
            }
        }
    }

    fun clearFeedback() {
        feedback.value = null
    }
}
