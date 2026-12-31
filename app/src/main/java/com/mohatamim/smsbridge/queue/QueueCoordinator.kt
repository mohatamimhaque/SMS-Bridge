package com.mohatamim.smsbridge.queue

import com.mohatamim.smsbridge.core.util.PrivacySanitizer
import com.mohatamim.smsbridge.core.util.TimeFormatter
import com.mohatamim.smsbridge.data.model.SmsStatus
import com.mohatamim.smsbridge.data.preferences.PreferencesRepository
import com.mohatamim.smsbridge.data.repository.SmsBridgeRepository
import com.mohatamim.smsbridge.webhook.SmsWebhookPayload
import com.mohatamim.smsbridge.webhook.WebhookDeliveryResult
import com.mohatamim.smsbridge.webhook.WebhookSender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import javax.inject.Inject
import javax.inject.Singleton

sealed class QueueRunResult {
    data object Idle : QueueRunResult()
    data object Paused : QueueRunResult()
    data object ConsentMissing : QueueRunResult()
    data object NoWebhookConfigured : QueueRunResult()
    data object AlreadyRunning : QueueRunResult()
    data object DrainedAll : QueueRunResult()
    data class WaitingRetry(val eventId: String, val delayMs: Long) : QueueRunResult()
}

data class QueueRuntimeState(
    val isProcessing: Boolean = false,
    val currentEventId: String? = null,
    val statusMessage: String = "Idle"
)

/**
 * Coordinates strict sequential delivery across the entire application process.
 *
 * Guarantees:
 * - Only one active HTTP POST runs at any time (guarded by process-wide Mutex).
 * - Oldest eligible event (sequence_number ASC) is always processed first.
 * - Interrupted SENDING rows are recovered to RETRY_WAIT before claiming the next event.
 * - Transient failures (no internet, DNS, timeout, HTTP 429, HTTP 5xx) transition to RETRY_WAIT
 *   and halt advancement until the event succeeds or is manually resolved, preserving order.
 * - Permanent HTTP 4xx errors (excluding 429) mark that event FAILED and continue to the next
 *   event so a single rejected payload never deadlocks the queue.
 */
@Singleton
class QueueCoordinator @Inject constructor(
    private val repository: SmsBridgeRepository,
    private val preferences: PreferencesRepository,
    private val webhookSender: WebhookSender,
    private val scheduler: QueueWorkScheduler
) {
    private val mutex = Mutex()

    private val _runtimeState = MutableStateFlow(QueueRuntimeState())
    val runtimeState: StateFlow<QueueRuntimeState> = _runtimeState.asStateFlow()

    suspend fun processQueue(
        forceIgnoreRetryDelayForId: Long? = null,
        nowProvider: () -> Long = { System.currentTimeMillis() }
    ): QueueRunResult {
        if (!mutex.tryLock()) {
            return QueueRunResult.AlreadyRunning
        }

        try {
            // Recover any event stuck in SENDING after a crash or process kill.
            repository.recoverInterruptedSending(nowProvider())

            while (true) {
                val settings = preferences.getSettings()
                if (!settings.smsConsentGranted || !settings.forwardingEnabled) {
                    _runtimeState.value = QueueRuntimeState(false, null, "Forwarding disabled")
                    return QueueRunResult.ConsentMissing
                }
                if (settings.queuePaused) {
                    _runtimeState.value = QueueRuntimeState(false, null, "Queue paused")
                    return QueueRunResult.Paused
                }

                val webhookConfig = repository.getWebhookConfig()
                if (webhookConfig == null || webhookConfig.url.isBlank()) {
                    _runtimeState.value = QueueRuntimeState(false, null, "Webhook not configured")
                    return QueueRunResult.NoWebhookConfigured
                }

                val candidate = repository.getOldestActiveEvent()
                if (candidate == null) {
                    _runtimeState.value = QueueRuntimeState(false, null, "Idle — queue empty")
                    return QueueRunResult.DrainedAll
                }

                val now = nowProvider()
                val shouldRespectRetryWait = candidate.status == SmsStatus.RETRY_WAIT.name &&
                    candidate.nextRetryAt != null &&
                    candidate.nextRetryAt > now &&
                    candidate.id != forceIgnoreRetryDelayForId

                if (shouldRespectRetryWait) {
                    val delayMs = (candidate.nextRetryAt!! - now).coerceAtLeast(1_000L)
                    _runtimeState.value = QueueRuntimeState(
                        isProcessing = false,
                        currentEventId = candidate.eventId,
                        statusMessage = "Waiting to retry oldest event"
                    )
                    if (settings.autoRetryEnabled) {
                        scheduler.scheduleDelayed(delayMs)
                    }
                    return QueueRunResult.WaitingRetry(candidate.eventId, delayMs)
                }

                val claimed = repository.claimForSending(candidate.id)
                if (!claimed) {
                    continue
                }

                val activeEvent = candidate.copy(
                    status = SmsStatus.SENDING.name,
                    attemptCount = candidate.attemptCount + 1
                )

                _runtimeState.value = QueueRuntimeState(
                    isProcessing = true,
                    currentEventId = activeEvent.eventId,
                    statusMessage = "Sending event #${activeEvent.sequenceNumber}"
                )

                val payload = SmsWebhookPayload(
                    eventId = activeEvent.eventId,
                    sender = activeEvent.sender,
                    message = activeEvent.message,
                    receivedAt = TimeFormatter.toIsoUtc(activeEvent.receivedAt),
                    simSlot = activeEvent.simSlot
                )

                val senderForLog = PrivacySanitizer.maskSender(
                    activeEvent.sender,
                    settings.maskSendersInLogs
                )
                val endpointSanitized = PrivacySanitizer.sanitizeUrlForLog(webhookConfig.url)

                when (val result = webhookSender.sendSmsPayload(webhookConfig, payload)) {
                    is WebhookDeliveryResult.Success -> {
                        repository.markDeliveredWithLog(
                            event = activeEvent,
                            httpCode = result.httpCode,
                            requestAt = result.requestAt,
                            responseAt = result.responseAt,
                            durationMs = result.durationMs,
                            endpointSanitized = endpointSanitized,
                            senderForLog = senderForLog
                        )
                        // Continue immediately to the next event in sequence order.
                    }

                    is WebhookDeliveryResult.PermanentFailure -> {
                        // Permanent 4xx (excluding 429) or invalid config: mark FAILED and advance
                        // so subsequent queued SMS messages are not deadlocked.
                        repository.markFailedWithLog(
                            event = activeEvent,
                            httpCode = result.httpCode,
                            error = PrivacySanitizer.sanitizeError(result.errorMessage),
                            requestAt = result.requestAt,
                            responseAt = result.responseAt,
                            durationMs = result.durationMs,
                            endpointSanitized = endpointSanitized,
                            senderForLog = senderForLog
                        )
                    }

                    is WebhookDeliveryResult.RetryableFailure -> {
                        val delayMs = RetryPolicy.computeDelayMs(
                            attemptCount = activeEvent.attemptCount,
                            baseRetrySeconds = settings.baseRetrySeconds,
                            retryAfterMs = result.retryAfterMs
                        )
                        val nextRetryAt = result.responseAt + delayMs
                        repository.markRetryWaitWithLog(
                            event = activeEvent,
                            nextRetryAt = nextRetryAt,
                            httpCode = result.httpCode,
                            error = PrivacySanitizer.sanitizeError(result.errorMessage),
                            requestAt = result.requestAt,
                            responseAt = result.responseAt,
                            durationMs = result.durationMs,
                            endpointSanitized = endpointSanitized,
                            senderForLog = senderForLog
                        )
                        _runtimeState.value = QueueRuntimeState(
                            isProcessing = false,
                            currentEventId = activeEvent.eventId,
                            statusMessage = "Retry scheduled for event #${activeEvent.sequenceNumber}"
                        )
                        if (settings.autoRetryEnabled) {
                            scheduler.scheduleDelayed(delayMs)
                        }
                        return QueueRunResult.WaitingRetry(activeEvent.eventId, delayMs)
                    }
                }
            }
        } finally {
            mutex.unlock()
            if (_runtimeState.value.isProcessing) {
                _runtimeState.value = QueueRuntimeState(false, null, "Idle")
            }
        }
    }

    suspend fun requestSendNow(eventId: Long): QueueRunResult {
        repository.resetEventForRetry(eventId)
        // Always delegate to sequential processQueue so manual send never skips an older event.
        val oldest = repository.getOldestActiveEvent()
        val forceId = if (oldest?.id == eventId) eventId else null
        return processQueue(forceIgnoreRetryDelayForId = forceId)
    }

    suspend fun retryAllFailed(): Int {
        val count = repository.retryAllFailed()
        if (count > 0) {
            scheduler.scheduleImmediate(replace = true)
        }
        return count
    }
}
