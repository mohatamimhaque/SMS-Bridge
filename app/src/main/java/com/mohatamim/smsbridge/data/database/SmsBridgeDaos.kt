package com.mohatamim.smsbridge.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SmsEventDao {
    @Query("SELECT * FROM sms_events ORDER BY sequence_number DESC")
    fun observeAllEvents(): Flow<List<SmsEventEntity>>

    @Query("SELECT * FROM sms_events WHERE event_id = :eventId LIMIT 1")
    fun observeByEventId(eventId: String): Flow<SmsEventEntity?>

    @Query("SELECT * FROM sms_events WHERE event_id = :eventId LIMIT 1")
    suspend fun getByEventId(eventId: String): SmsEventEntity?

    @Query("SELECT * FROM sms_events WHERE dedup_hash = :dedupHash LIMIT 1")
    suspend fun getByDedupHash(dedupHash: String): SmsEventEntity?

    @Query("SELECT COALESCE(MAX(sequence_number), 0) FROM sms_events")
    suspend fun getMaxSequenceNumber(): Long

    @Query(
        """
        SELECT * FROM sms_events
        WHERE status IN ('PENDING', 'RETRY_WAIT', 'SENDING')
        ORDER BY sequence_number ASC
        LIMIT 1
        """
    )
    suspend fun getOldestActiveEvent(): SmsEventEntity?

    @Query("SELECT * FROM sms_events WHERE status = 'SENDING'")
    suspend fun getSendingEvents(): List<SmsEventEntity>

    @Query("SELECT COUNT(*) FROM sms_events")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sms_events WHERE status = :status")
    fun observeCountByStatus(status: String): Flow<Int>

    @Query("SELECT MAX(delivered_at) FROM sms_events WHERE status = 'DELIVERED'")
    fun observeLastDeliveredAt(): Flow<Long?>

    @Query("SELECT last_http_code FROM sms_events WHERE last_http_code IS NOT NULL ORDER BY sequence_number DESC LIMIT 1")
    fun observeLastHttpCode(): Flow<Int?>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(event: SmsEventEntity): Long

    @Update
    suspend fun update(event: SmsEventEntity)

    @Query(
        """
        UPDATE sms_events
        SET status = 'SENDING', attempt_count = attempt_count + 1
        WHERE id = :id AND status IN ('PENDING', 'RETRY_WAIT')
        """
    )
    suspend fun claimForSending(id: Long): Int

    @Query(
        """
        UPDATE sms_events
        SET status = 'DELIVERED', delivered_at = :deliveredAt, next_retry_at = NULL,
            last_http_code = :httpCode, last_error = NULL
        WHERE id = :id
        """
    )
    suspend fun markDelivered(id: Long, deliveredAt: Long, httpCode: Int)

    @Query(
        """
        UPDATE sms_events
        SET status = 'RETRY_WAIT', next_retry_at = :nextRetryAt,
            last_http_code = :httpCode, last_error = :error
        WHERE id = :id
        """
    )
    suspend fun markRetryWait(id: Long, nextRetryAt: Long, httpCode: Int?, error: String?)

    @Query(
        """
        UPDATE sms_events
        SET status = 'FAILED', next_retry_at = NULL,
            last_http_code = :httpCode, last_error = :error
        WHERE id = :id
        """
    )
    suspend fun markFailed(id: Long, httpCode: Int?, error: String?)

    @Query(
        """
        UPDATE sms_events
        SET status = 'RETRY_WAIT', next_retry_at = :nowMillis, last_error = :reason
        WHERE status = 'SENDING'
        """
    )
    suspend fun recoverInterruptedSending(nowMillis: Long, reason: String): Int

    @Query(
        """
        UPDATE sms_events
        SET status = 'PENDING', next_retry_at = NULL
        WHERE id = :id AND status IN ('FAILED', 'RETRY_WAIT', 'CANCELLED')
        """
    )
    suspend fun resetForRetry(id: Long): Int

    @Query(
        """
        UPDATE sms_events
        SET status = 'PENDING', next_retry_at = NULL
        WHERE status = 'FAILED'
        """
    )
    suspend fun retryAllFailed(): Int

    @Query("UPDATE sms_events SET status = 'CANCELLED', next_retry_at = NULL WHERE id = :id AND status IN ('PENDING', 'RETRY_WAIT', 'FAILED')")
    suspend fun cancelEvent(id: Long): Int

    @Query("DELETE FROM sms_events WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM sms_events WHERE status = :status")
    suspend fun deleteByStatus(status: String): Int

    @Query("DELETE FROM sms_events")
    suspend fun deleteAll()
}

@Dao
interface DeliveryLogDao {
    @Query("SELECT * FROM delivery_logs ORDER BY request_at DESC")
    fun observeAllLogs(): Flow<List<DeliveryLogEntity>>

    @Query("SELECT * FROM delivery_logs WHERE event_id = :eventId ORDER BY request_at DESC")
    fun observeLogsForEvent(eventId: String): Flow<List<DeliveryLogEntity>>

    @Query("SELECT * FROM delivery_logs ORDER BY request_at DESC")
    suspend fun getAllLogs(): List<DeliveryLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: DeliveryLogEntity): Long

    @Query("DELETE FROM delivery_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM delivery_logs WHERE status = :status")
    suspend fun deleteByStatus(status: String): Int

    @Query("DELETE FROM delivery_logs")
    suspend fun deleteAll()
}

@Dao
interface WebhookConfigDao {
    @Query("SELECT * FROM webhook_configs WHERE id = 1 LIMIT 1")
    fun observeConfig(): Flow<WebhookConfigEntity?>

    @Query("SELECT * FROM webhook_configs WHERE id = 1 LIMIT 1")
    suspend fun getConfig(): WebhookConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: WebhookConfigEntity)

    @Query("DELETE FROM webhook_configs")
    suspend fun deleteAll()
}

@Dao
interface FilterRuleDao {
    @Query("SELECT * FROM filter_rules ORDER BY priority ASC, id ASC")
    fun observeAllRules(): Flow<List<FilterRuleEntity>>

    @Query("SELECT * FROM filter_rules WHERE enabled = 1 ORDER BY priority ASC, id ASC")
    suspend fun getEnabledRules(): List<FilterRuleEntity>

    @Query("SELECT * FROM filter_rules WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FilterRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: FilterRuleEntity): Long

    @Query("UPDATE filter_rules SET enabled = :enabled, updated_at = :updatedAt WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean, updatedAt: Long)

    @Delete
    suspend fun delete(rule: FilterRuleEntity)

    @Query("DELETE FROM filter_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM filter_rules")
    suspend fun deleteAll()
}
