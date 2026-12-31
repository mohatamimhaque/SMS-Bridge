package com.mohatamim.smsbridge.ui.queue

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohatamim.smsbridge.data.database.DeliveryLogEntity
import com.mohatamim.smsbridge.data.database.SmsEventEntity
import com.mohatamim.smsbridge.data.model.SmsStatus
import com.mohatamim.smsbridge.data.preferences.PreferencesRepository
import com.mohatamim.smsbridge.data.repository.SmsBridgeRepository
import com.mohatamim.smsbridge.queue.QueueCoordinator
import com.mohatamim.smsbridge.queue.QueueWorkScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class QueueFilterTab(val label: String, val status: SmsStatus?) {
    ALL("All", null),
    PENDING("Pending", SmsStatus.PENDING),
    SENDING("Sending", SmsStatus.SENDING),
    RETRYING("Retrying", SmsStatus.RETRY_WAIT),
    FAILED("Failed", SmsStatus.FAILED),
    DELIVERED("Delivered", SmsStatus.DELIVERED)
}

data class QueueUiState(
    val events: List<SmsEventEntity> = emptyList(),
    val selectedTab: QueueFilterTab = QueueFilterTab.ALL,
    val searchQuery: String = "",
    val queuePaused: Boolean = false,
    val selectedEvent: SmsEventEntity? = null,
    val selectedEventLogs: List<DeliveryLogEntity> = emptyList(),
    val feedbackMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class QueueViewModel @Inject constructor(
    private val repository: SmsBridgeRepository,
    private val preferences: PreferencesRepository,
    private val queueCoordinator: QueueCoordinator,
    private val queueScheduler: QueueWorkScheduler
) : ViewModel() {

    private val selectedTab = MutableStateFlow(QueueFilterTab.ALL)
    private val searchQuery = MutableStateFlow("")
    private val selectedEventId = MutableStateFlow<String?>(null)
    private val feedback = MutableStateFlow<String?>(null)

    private val selectedEventLogsFlow = selectedEventId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeLogsForEvent(id)
    }

    val uiState: StateFlow<QueueUiState> = combine(
        repository.allEvents,
        preferences.settings,
        combine(selectedTab, searchQuery) { tab, q -> tab to q },
        combine(selectedEventId, selectedEventLogsFlow, feedback) { id, logs, fb ->
            Triple(id, logs, fb)
        }
    ) { allEvents, settings, filterPair, tail ->
        val tab = filterPair.first
        val query = filterPair.second.trim().lowercase()

        val filtered = allEvents.filter { ev ->
            val matchesTab = tab.status == null || ev.status == tab.status.name
            val matchesQuery = query.isEmpty() ||
                ev.eventId.lowercase().contains(query) ||
                ev.sender.lowercase().contains(query)
            matchesTab && matchesQuery
        }

        val selected = tail.first?.let { id -> allEvents.firstOrNull { it.eventId == id } }

        QueueUiState(
            events = filtered,
            selectedTab = tab,
            searchQuery = filterPair.second,
            queuePaused = settings.queuePaused,
            selectedEvent = selected,
            selectedEventLogs = tail.second,
            feedbackMessage = tail.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QueueUiState()
    )

    fun selectTab(tab: QueueFilterTab) {
        selectedTab.value = tab
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun openEventDetail(eventId: String) {
        selectedEventId.value = eventId
    }

    fun closeEventDetail() {
        selectedEventId.value = null
    }

    fun togglePause() {
        viewModelScope.launch {
            val paused = preferences.getSettings().queuePaused
            preferences.setQueuePaused(!paused)
            if (paused) {
                queueScheduler.scheduleImmediate(replace = true)
                feedback.value = "Queue resumed."
            } else {
                queueScheduler.cancelAll()
                feedback.value = "Queue paused."
            }
        }
    }

    fun sendNow(event: SmsEventEntity) {
        viewModelScope.launch {
            queueCoordinator.requestSendNow(event.id)
            feedback.value = "Triggered sequential delivery check."
        }
    }

    fun retryEvent(event: SmsEventEntity) {
        viewModelScope.launch {
            repository.resetEventForRetry(event.id)
            queueScheduler.scheduleImmediate(replace = true)
            feedback.value = "Event #${event.sequenceNumber} queued for retry."
        }
    }

    fun retryAllFailed() {
        viewModelScope.launch {
            val count = queueCoordinator.retryAllFailed()
            feedback.value = if (count > 0) "Re-queued $count failed event(s)." else "No failed events to retry."
        }
    }

    fun deleteEvent(event: SmsEventEntity) {
        viewModelScope.launch {
            repository.deleteEvent(event.id)
            if (selectedEventId.value == event.eventId) {
                selectedEventId.value = null
            }
            feedback.value = "Event #${event.sequenceNumber} deleted."
        }
    }

    fun clearDelivered() {
        viewModelScope.launch {
            val removed = repository.deleteEventsByStatus(SmsStatus.DELIVERED)
            feedback.value = "Cleared $removed delivered record(s)."
        }
    }

    fun clearFeedback() {
        feedback.value = null
    }
}
