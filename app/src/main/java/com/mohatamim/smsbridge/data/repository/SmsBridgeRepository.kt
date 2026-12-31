package com.mohatamim.smsbridge.data.repository

import androidx.room.withTransaction
import com.mohatamim.smsbridge.core.security.HashUtil
import com.mohatamim.smsbridge.data.database.DeliveryLogEntity
import com.mohatamim.smsbridge.data.database.FilterRuleEntity
import com.mohatamim.smsbridge.data.database.SmsBridgeDatabase
import com.mohatamim.smsbridge.data.database.SmsEventEntity
import com.mohatamim.smsbridge.data.database.WebhookConfigEntity
import com.mohatamim.smsbridge.data.model.DashboardStats
import com.mohatamim.smsbridge.data.model.SmsStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SmsBridgeRepository @Inject constructor(
    private val database: SmsBridgeDatabase
) {
    private val smsDao = database.smsEventDao()
    private val logDao = database.deliveryLogDao()
    private val webhookDao = database.webhookConfigDao()
    private val filterDao = database.filterRuleDao()

    val allEvents: Flow<List<SmsEventEntity>> = smsDao.observeAllEvents()
    val allLogs: Flow<List<DeliveryLogEntity>> = logDao.observeAllLogs()
    val webhookConfig: Flow<WebhookConfigEntity?> = webhookDao.observeConfig()
    val allFilterRules: Flow<List<FilterRuleEntity>> = filterDao.observeAllRules()

    val dashboardStats: Flow<DashboardStats> = combine(
        combine(
            smsDao.observeTotalCount(),
            smsDao.observeCountByStatus(SmsStatus.DELIVERED.name),
            smsDao.observeCountByStatus(SmsStatus.PENDING.name),
            smsDao.observeCountByStatus(SmsStatus.RETRY_WAIT.name)
        ) { total, delivered, pending, retrying ->
            intArrayOf(total, delivered, pending, retrying)
        },
        combine(
            smsDao.observeCountByStatus(SmsStatus.SENDING.name),
            smsDao.observeCountByStatus(SmsStatus.FAILED.name),
            smsDao.observeLastDeliveredAt(),
            smsDao.observeLastHttpCode()
        ) { sending, failed, lastDeliveredAt, lastHttpCode ->
            Triple(sending to failed, lastDeliveredAt, lastHttpCode)
        }
    ) { counts, tail ->
        DashboardStats(
            totalReceived = counts[0],
            deliveredCount = counts[1],
            pendingCount = counts[2],
            retryingCount = counts[3],
            sendingCount = tail.first.first,
            failedCount = tail.first.second,
            lastDeliveredAt = tail.second,
            lastHttpCode = tail.third
        )
    }

    fun observeEvent(eventId: String): Flow<SmsEventEntity?> = smsDao.observeByEventId(eventId)
    fun observeLogsForEvent(eventId: String): Flow<List<DeliveryLogEntity>> =
        logDao.observeLogsForEvent(eventId)

    /**
     * Atomically inserts an incoming SMS event if not a duplicate, assigning a strictly
     * monotonic sequence_number inside a Room transaction.
     *
     * @return the newly inserted event, or null if a duplicate broadcast was ignored.
     */
    suspend fun enqueueSmsEvent(
        sender: String,
        message: String,
        receivedAt: Long,
        simSlot: Int?,
        eventId: String = UUID.randomUUID().toString()
    ): SmsEventEntity? = database.withTransaction {
        val dedupHash = HashUtil.smsDedupHash(sender, message, receivedAt, simSlot)
        if (smsDao.getByDedupHash(dedupHash) != null) {
            return@withTransaction null
        }
        val nextSeq = smsDao.getMaxSequenceNumber() + 1L
        val entity = SmsEventEntity(
            eventId = eventId,
            sequenceNumber = nextSeq,
            dedupHash = dedupHash,
            sender = sender,
            message = message,
            receivedAt = receivedAt,
            simSlot = simSlot,
            status = SmsStatus.PENDING.name,
            attemptCount = 0
        )
        val rowId = smsDao.insertIgnore(entity)
        if (rowId == -1L) null else entity.copy(id = rowId)
    }

    suspend fun getOldestActiveEvent(): SmsEventEntity? = smsDao.getOldestActiveEvent()

    suspend fun claimForSending(id: Long): Boolean = database.withTransaction {
        smsDao.claimForSending(id) > 0
    }

    suspend fun markDeliveredWithLog(
        event: SmsEventEntity,
        httpCode: Int,
        requestAt: Long,
        responseAt: Long,
        durationMs: Long,
        endpointSanitized: String,
        senderForLog: String
    ) = database.withTransaction {
        smsDao.markDelivered(event.id, responseAt, httpCode)
        logDao.insert(
            DeliveryLogEntity(
                eventId = event.eventId,
                sender = senderForLog,
                requestAt = requestAt,
                responseAt = responseAt,
                httpCode = httpCode,
                durationMs = durationMs,
                retryCount = event.attemptCount,
                status = SmsStatus.DELIVERED.name,
                errorDescription = null,
                endpointSanitized = endpointSanitized
            )
        )
    }

    suspend fun markRetryWaitWithLog(
        event: SmsEventEntity,
        nextRetryAt: Long,
        httpCode: Int?,
        error: String?,
        requestAt: Long,
        responseAt: Long,
        durationMs: Long,
        endpointSanitized: String,
        senderForLog: String
    ) = database.withTransaction {
        smsDao.markRetryWait(event.id, nextRetryAt, httpCode, error)
        logDao.insert(
            DeliveryLogEntity(
                eventId = event.eventId,
                sender = senderForLog,
                requestAt = requestAt,
                responseAt = responseAt,
                httpCode = httpCode,
                durationMs = durationMs,
                retryCount = event.attemptCount,
                status = SmsStatus.RETRY_WAIT.name,
                errorDescription = error,
                endpointSanitized = endpointSanitized
            )
        )
    }

    suspend fun markFailedWithLog(
        event: SmsEventEntity,
        httpCode: Int?,
        error: String?,
        requestAt: Long,
        responseAt: Long,
        durationMs: Long,
        endpointSanitized: String,
        senderForLog: String
    ) = database.withTransaction {
        smsDao.markFailed(event.id, httpCode, error)
        logDao.insert(
            DeliveryLogEntity(
                eventId = event.eventId,
                sender = senderForLog,
                requestAt = requestAt,
                responseAt = responseAt,
                httpCode = httpCode,
                durationMs = durationMs,
                retryCount = event.attemptCount,
                status = SmsStatus.FAILED.name,
                errorDescription = error,
                endpointSanitized = endpointSanitized
            )
        )
    }

    suspend fun recoverInterruptedSending(nowMillis: Long = System.currentTimeMillis()): Int =
        smsDao.recoverInterruptedSending(nowMillis, "Recovered after interruption")

    suspend fun resetEventForRetry(id: Long): Boolean = smsDao.resetForRetry(id) > 0
    suspend fun retryAllFailed(): Int = smsDao.retryAllFailed()
    suspend fun cancelEvent(id: Long): Boolean = smsDao.cancelEvent(id) > 0
    suspend fun deleteEvent(id: Long) = smsDao.deleteById(id)
    suspend fun deleteEventsByStatus(status: SmsStatus): Int = smsDao.deleteByStatus(status.name)
    suspend fun clearAllEvents() = smsDao.deleteAll()

    suspend fun getAllLogs(): List<DeliveryLogEntity> = logDao.getAllLogs()
    suspend fun deleteLog(id: Long) = logDao.deleteById(id)
    suspend fun deleteLogsByStatus(status: SmsStatus): Int = logDao.deleteByStatus(status.name)
    suspend fun clearAllLogs() = logDao.deleteAll()

    suspend fun getWebhookConfig(): WebhookConfigEntity? = webhookDao.getConfig()
    suspend fun saveWebhookConfig(config: WebhookConfigEntity) = webhookDao.upsert(config)
    suspend fun deleteWebhookConfig() = webhookDao.deleteAll()

    suspend fun getEnabledFilterRules(): List<FilterRuleEntity> = filterDao.getEnabledRules()
    suspend fun saveFilterRule(rule: FilterRuleEntity): Long = filterDao.upsert(rule)
    suspend fun setFilterRuleEnabled(id: Long, enabled: Boolean) =
        filterDao.setEnabled(id, enabled, System.currentTimeMillis())
    suspend fun deleteFilterRule(id: Long) = filterDao.deleteById(id)

    suspend fun clearAllAppData() = database.withTransaction {
        smsDao.deleteAll()
        logDao.deleteAll()
        webhookDao.deleteAll()
        filterDao.deleteAll()
    }
}
