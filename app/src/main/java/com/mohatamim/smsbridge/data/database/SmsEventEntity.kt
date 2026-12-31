package com.mohatamim.smsbridge.data.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "sms_events",
    indices = [
        Index(value = ["event_id"], unique = true),
        Index(value = ["dedup_hash"], unique = true),
        Index(value = ["sequence_number"]),
        Index(value = ["status", "sequence_number"]),
        Index(value = ["next_retry_at"]),
        Index(value = ["received_at"])
    ]
)
data class SmsEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "event_id")
    val eventId: String,
    @ColumnInfo(name = "sequence_number")
    val sequenceNumber: Long,
    @ColumnInfo(name = "dedup_hash")
    val dedupHash: String,
    val sender: String,
    val message: String,
    @ColumnInfo(name = "received_at")
    val receivedAt: Long,
    @ColumnInfo(name = "sim_slot")
    val simSlot: Int? = null,
    val status: String,
    @ColumnInfo(name = "attempt_count")
    val attemptCount: Int = 0,
    @ColumnInfo(name = "next_retry_at")
    val nextRetryAt: Long? = null,
    @ColumnInfo(name = "last_http_code")
    val lastHttpCode: Int? = null,
    @ColumnInfo(name = "last_error")
    val lastError: String? = null,
    @ColumnInfo(name = "delivered_at")
    val deliveredAt: Long? = null
)
