package com.mohatamim.smsbridge.core.util

import com.mohatamim.smsbridge.data.database.DeliveryLogEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class ExportedDeliveryLog(
    val id: Long,
    val eventId: String,
    val sender: String,
    val requestAtIso: String,
    val responseAtIso: String,
    val httpCode: Int?,
    val durationMs: Long,
    val retryCount: Int,
    val status: String,
    val errorDescription: String?,
    val endpointSanitized: String?
)

object ExportHelper {
    private val json = Json { prettyPrint = true; encodeDefaults = true }

    fun toCsv(logs: List<DeliveryLogEntity>): String {
        val header = listOf(
            "event_id",
            "sender",
            "request_at",
            "response_at",
            "http_code",
            "duration_ms",
            "retry_count",
            "status",
            "error_description",
            "endpoint"
        ).joinToString(",")

        val rows = logs.map { log ->
            listOf(
                log.eventId,
                log.sender,
                TimeFormatter.toIsoUtc(log.requestAt),
                TimeFormatter.toIsoUtc(log.responseAt),
                log.httpCode?.toString() ?: "",
                log.durationMs.toString(),
                log.retryCount.toString(),
                log.status,
                log.errorDescription ?: "",
                log.endpointSanitized ?: ""
            ).joinToString(",") { PrivacySanitizer.csvEscape(it) }
        }
        return (listOf(header) + rows).joinToString("\n")
    }

    fun toJson(logs: List<DeliveryLogEntity>): String {
        val mapped = logs.map { log ->
            ExportedDeliveryLog(
                id = log.id,
                eventId = log.eventId,
                sender = log.sender,
                requestAtIso = TimeFormatter.toIsoUtc(log.requestAt),
                responseAtIso = TimeFormatter.toIsoUtc(log.responseAt),
                httpCode = log.httpCode,
                durationMs = log.durationMs,
                retryCount = log.retryCount,
                status = log.status,
                errorDescription = log.errorDescription,
                endpointSanitized = log.endpointSanitized
            )
        }
        return json.encodeToString(mapped)
    }
}
