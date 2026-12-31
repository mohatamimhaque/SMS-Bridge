package com.mohatamim.smsbridge.data.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "delivery_logs",
    indices = [
        Index(value = ["event_id"]),
        Index(value = ["request_at"]),
        Index(value = ["status"])
    ]
)
data class DeliveryLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "event_id")
    val eventId: String,
    val sender: String,
    @ColumnInfo(name = "request_at")
    val requestAt: Long,
    @ColumnInfo(name = "response_at")
    val responseAt: Long,
    @ColumnInfo(name = "http_code")
    val httpCode: Int? = null,
    @ColumnInfo(name = "duration_ms")
    val durationMs: Long,
    @ColumnInfo(name = "retry_count")
    val retryCount: Int,
    val status: String,
    @ColumnInfo(name = "error_description")
    val errorDescription: String? = null,
    @ColumnInfo(name = "endpoint_sanitized")
    val endpointSanitized: String? = null
)
