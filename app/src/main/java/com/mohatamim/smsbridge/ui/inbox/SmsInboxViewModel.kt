package com.mohatamim.smsbridge.ui.inbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohatamim.smsbridge.core.util.TimeFormatter
import com.mohatamim.smsbridge.data.inbox.DeviceSmsMessage
import com.mohatamim.smsbridge.data.inbox.SmsInboxLoadResult
import com.mohatamim.smsbridge.data.inbox.SmsInboxReader
import com.mohatamim.smsbridge.data.repository.SmsBridgeRepository
import com.mohatamim.smsbridge.queue.QueueWorkScheduler
import com.mohatamim.smsbridge.service.ServiceController
import com.mohatamim.smsbridge.webhook.SmsWebhookPayload
import com.mohatamim.smsbridge.webhook.WebhookDeliveryResult
import com.mohatamim.smsbridge.webhook.WebhookSender
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

enum class InboxSendState {
    SENDING,
    SENT,
    QUEUED,
    FAILED
}

data class SenderGroup(
    val key: String,
    val sender: String,
    val latestMessage: DeviceSmsMessage,
    val messages: List<DeviceSmsMessage>
) {
    val count: Int get() = messages.size
}

data class SmsInboxUiState(
    val hasTelephonyFeature: Boolean = true,
    val hasReadSmsPermission: Boolean = false,
    val isLoading: Boolean = false,
    val isBatchQueueing: Boolean = false,
    val allMessages: List<DeviceSmsMessage> = emptyList(),
    val searchQuery: String = "",
    val selectedSenderKey: String? = null,
    val selectedMessage: DeviceSmsMessage? = null,
    val isSelectionMode: Boolean = false,
    val selectedMessageIds: Set<Long> = emptySet(),
    val sendStates: Map<Long, InboxSendState> = emptyMap(),
    val feedbackMessage: String? = null,
    val feedbackIsError: Boolean = false
) {
    val selectedCount: Int get() = selectedMessageIds.size

    val senderGroups: List<SenderGroup>
        get() {
            val q = searchQuery.trim()
            val matching = if (q.isEmpty()) {
                allMessages
            } else {
                allMessages.filter {
                    it.sender.contains(q, ignoreCase = true) ||
                        it.body.contains(q, ignoreCase = true)
                }
            }
            return matching
                .groupBy { normalizeSenderKey(it.sender) }
                .map { (key, list) ->
                    val sorted = list.sortedByDescending { it.receivedAt }
                    SenderGroup(
                        key = key,
                        sender = sorted.first().sender,
                        latestMessage = sorted.first(),
                        messages = sorted
                    )
                }
                .sortedByDescending { it.latestMessage.receivedAt }
        }

    val selectedSenderGroup: SenderGroup?
        get() {
            val key = selectedSenderKey ?: return null
            val list = allMessages
                .filter { normalizeSenderKey(it.sender) == key }
                .sortedByDescending { it.receivedAt }
            if (list.isEmpty()) return null
            return SenderGroup(
                key = key,
                sender = list.first().sender,
                latestMessage = list.first(),
                messages = list
            )
        }

    val visibleSenderMessages: List<DeviceSmsMessage>
        get() {
            val group = selectedSenderGroup ?: return emptyList()
            val q = searchQuery.trim()
            if (q.isEmpty()) return group.messages
            return group.messages.filter {
                it.body.contains(q, ignoreCase = true)
            }
        }

    val visibleSelectableMessageIds: Set<Long>
        get() = if (selectedSenderGroup != null) {
            visibleSenderMessages.map { it.id }.toSet()
        } else {
            senderGroups.flatMap { group -> group.messages.map { it.id } }.toSet()
        }

    val allVisibleSelected: Boolean
        get() {
            val visible = visibleSelectableMessageIds
            return visible.isNotEmpty() && selectedMessageIds.containsAll(visible)
        }

    companion object {
        fun normalizeSenderKey(sender: String): String =
            sender.trim().lowercase().ifEmpty { "unknown" }
    }
}

@HiltViewModel
class SmsInboxViewModel @Inject constructor(
    private val inboxReader: SmsInboxReader,
    private val repository: SmsBridgeRepository,
    private val webhookSender: WebhookSender,
    private val queueScheduler: QueueWorkScheduler,
    private val serviceController: ServiceController
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SmsInboxUiState(
            hasTelephonyFeature = serviceController.hasTelephonyFeature(),
            hasReadSmsPermission = serviceController.hasReadSmsPermission()
        )
    )
    val uiState: StateFlow<SmsInboxUiState> = _uiState.asStateFlow()

    init {
        if (_uiState.value.hasReadSmsPermission && _uiState.value.hasTelephonyFeature) {
            loadMessages()
        }
    }

    fun refreshPermissionAndLoad() {
        val granted = serviceController.hasReadSmsPermission()
        _uiState.update { it.copy(hasReadSmsPermission = granted) }
        if (granted && _uiState.value.hasTelephonyFeature) {
            loadMessages()
        }
    }

    fun loadMessages() {
        if (!serviceController.hasReadSmsPermission()) {
            _uiState.update { it.copy(hasReadSmsPermission = false, isLoading = false) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val result = inboxReader.loadRecentMessages()) {
                is SmsInboxLoadResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            hasReadSmsPermission = true,
                            allMessages = result.messages
                        )
                    }
                }
                SmsInboxLoadResult.PermissionDenied -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            hasReadSmsPermission = false,
                            feedbackMessage = "Read SMS permission denied.",
                            feedbackIsError = true
                        )
                    }
                }
                is SmsInboxLoadResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            feedbackMessage = result.message,
                            feedbackIsError = true
                        )
                    }
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun openSender(key: String) {
        _uiState.update { it.copy(selectedSenderKey = key, searchQuery = "") }
    }

    fun closeSender() {
        _uiState.update { it.copy(selectedSenderKey = null, searchQuery = "") }
    }

    fun openMessage(message: DeviceSmsMessage) {
        _uiState.update { it.copy(selectedMessage = message) }
    }

    fun closeMessage() {
        _uiState.update { it.copy(selectedMessage = null) }
    }

    fun enterSelectionMode(initialMessageId: Long? = null) {
        _uiState.update { state ->
            val updated = if (initialMessageId != null) {
                state.selectedMessageIds + initialMessageId
            } else {
                state.selectedMessageIds
            }
            state.copy(
                isSelectionMode = true,
                selectedMessageIds = updated,
                selectedMessage = null
            )
        }
    }

    fun exitSelectionMode() {
        _uiState.update {
            it.copy(
                isSelectionMode = false,
                selectedMessageIds = emptySet()
            )
        }
    }

    fun toggleMessageSelection(messageId: Long) {
        _uiState.update { state ->
            val updated = if (messageId in state.selectedMessageIds) {
                state.selectedMessageIds - messageId
            } else {
                state.selectedMessageIds + messageId
            }
            state.copy(
                isSelectionMode = updated.isNotEmpty(),
                selectedMessageIds = updated
            )
        }
    }

    fun toggleSenderGroupSelection(group: SenderGroup) {
        _uiState.update { state ->
            val groupIds = group.messages.map { it.id }.toSet()
            val allSelected = groupIds.isNotEmpty() && state.selectedMessageIds.containsAll(groupIds)
            val updated = if (allSelected) {
                state.selectedMessageIds - groupIds
            } else {
                state.selectedMessageIds + groupIds
            }
            state.copy(
                isSelectionMode = updated.isNotEmpty(),
                selectedMessageIds = updated
            )
        }
    }

    fun toggleSelectAllVisible() {
        _uiState.update { state ->
            val visible = state.visibleSelectableMessageIds
            if (visible.isEmpty()) return@update state
            val updated = if (state.selectedMessageIds.containsAll(visible)) {
                state.selectedMessageIds - visible
            } else {
                state.selectedMessageIds + visible
            }
            state.copy(
                isSelectionMode = true,
                selectedMessageIds = updated
            )
        }
    }

    fun enqueueSelected() {
        val currentState = _uiState.value
        val selectedIds = currentState.selectedMessageIds
        if (selectedIds.isEmpty() || currentState.isBatchQueueing) return

        val messagesToQueue = currentState.allMessages
            .filter { it.id in selectedIds }
            .sortedWith(compareBy<DeviceSmsMessage> { it.receivedAt }.thenBy { it.id })

        if (messagesToQueue.isEmpty()) {
            exitSelectionMode()
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isBatchQueueing = true) }

            val config = repository.getWebhookConfig()
            val hasWebhookUrl = !config?.url.isNullOrBlank()
            val newSendStates = mutableMapOf<Long, InboxSendState>()
            var queuedCount = 0
            var duplicateCount = 0

            for (msg in messagesToQueue) {
                val inserted = repository.enqueueSmsEvent(
                    sender = msg.sender,
                    message = msg.body,
                    receivedAt = msg.receivedAt,
                    simSlot = msg.simSlot
                )
                if (inserted != null) {
                    queuedCount += 1
                    newSendStates[msg.id] = InboxSendState.QUEUED
                } else {
                    duplicateCount += 1
                }
            }

            if (queuedCount > 0) {
                queueScheduler.scheduleImmediate(replace = false)
            }

            val summary = when {
                queuedCount == 0 && duplicateCount > 0 ->
                    if (duplicateCount == 1) "Already queued." else "All $duplicateCount already queued."
                !hasWebhookUrl ->
                    "Queued $queuedCount · Set webhook URL to send."
                duplicateCount > 0 ->
                    "Queued $queuedCount to send one by one · $duplicateCount skipped."
                queuedCount == 1 ->
                    "Queued 1 message to send."
                else ->
                    "Queued $queuedCount messages to send one by one."
            }

            _uiState.update { state ->
                state.copy(
                    isBatchQueueing = false,
                    isSelectionMode = false,
                    selectedMessageIds = emptySet(),
                    sendStates = state.sendStates + newSendStates,
                    feedbackMessage = summary,
                    feedbackIsError = queuedCount > 0 && !hasWebhookUrl
                )
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null, feedbackIsError = false) }
    }

    fun sendNow(message: DeviceSmsMessage) {
        viewModelScope.launch {
            val config = repository.getWebhookConfig()
            if (config == null || config.url.isBlank()) {
                _uiState.update {
                    it.copy(
                        selectedMessage = null,
                        feedbackMessage = "Set up a webhook URL first.",
                        feedbackIsError = true
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    selectedMessage = null,
                    sendStates = it.sendStates + (message.id to InboxSendState.SENDING),
                    feedbackMessage = "Sending…",
                    feedbackIsError = false
                )
            }

            val payload = SmsWebhookPayload(
                eventId = UUID.randomUUID().toString(),
                sender = message.sender,
                message = message.body,
                receivedAt = TimeFormatter.toIsoUtc(message.receivedAt),
                simSlot = message.simSlot
            )

            when (val result = webhookSender.sendSmsPayload(config, payload)) {
                is WebhookDeliveryResult.Success -> {
                    _uiState.update {
                        it.copy(
                            sendStates = it.sendStates + (message.id to InboxSendState.SENT),
                            feedbackMessage = "Sent · HTTP ${result.httpCode} · ${result.durationMs}ms",
                            feedbackIsError = false
                        )
                    }
                }
                is WebhookDeliveryResult.RetryableFailure -> {
                    _uiState.update {
                        it.copy(
                            sendStates = it.sendStates + (message.id to InboxSendState.FAILED),
                            feedbackMessage = "Failed: ${result.errorMessage}",
                            feedbackIsError = true
                        )
                    }
                }
                is WebhookDeliveryResult.PermanentFailure -> {
                    _uiState.update {
                        it.copy(
                            sendStates = it.sendStates + (message.id to InboxSendState.FAILED),
                            feedbackMessage = "Failed: ${result.errorMessage}",
                            feedbackIsError = true
                        )
                    }
                }
            }
        }
    }

    fun addToQueue(message: DeviceSmsMessage) {
        viewModelScope.launch {
            val inserted = repository.enqueueSmsEvent(
                sender = message.sender,
                message = message.body,
                receivedAt = message.receivedAt,
                simSlot = message.simSlot
            )
            if (inserted == null) {
                _uiState.update {
                    it.copy(
                        selectedMessage = null,
                        feedbackMessage = "Already queued.",
                        feedbackIsError = false
                    )
                }
                return@launch
            }
            queueScheduler.scheduleImmediate(replace = false)
            _uiState.update {
                it.copy(
                    selectedMessage = null,
                    sendStates = it.sendStates + (message.id to InboxSendState.QUEUED),
                    feedbackMessage = "Queued #${inserted.sequenceNumber}",
                    feedbackIsError = false
                )
            }
        }
    }
}
