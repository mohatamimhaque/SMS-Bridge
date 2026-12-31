package com.mohatamim.smsbridge.webhook

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SmsDevicePayload(
    val platform: String = "android",
    val app: String = "SMS Bridge"
)

@Serializable
data class SmsWebhookPayload(
    val event: String = "sms.received",
    @SerialName("event_id")
    val eventId: String,
    val sender: String,
    val message: String,
    @SerialName("received_at")
    val receivedAt: String,
    @SerialName("sim_slot")
    val simSlot: Int? = null,
    val device: SmsDevicePayload = SmsDevicePayload()
)

@Serializable
data class TestWebhookPayload(
    val event: String = "webhook.test",
    @SerialName("event_id")
    val eventId: String,
    val test: Boolean = true,
    val sender: String = DEFAULT_DEMO_SENDER,
    val message: String = DEFAULT_DEMO_MESSAGE,
    @SerialName("sent_at")
    val sentAt: String,
    val device: SmsDevicePayload = SmsDevicePayload()
) {
    companion object {
        const val DEFAULT_DEMO_SENDER = "+15550199"
        const val DEFAULT_DEMO_MESSAGE = "SMS Bridge demo test event."
    }
}

object WebhookJson {
    val codec: Json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        prettyPrint = false
        explicitNulls = true
    }

    val prettyCodec: Json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
        prettyPrint = true
        explicitNulls = true
    }

    fun encodePayload(payload: SmsWebhookPayload): String = codec.encodeToString(payload)
    fun encodePrettyPayload(payload: SmsWebhookPayload): String = prettyCodec.encodeToString(payload)
    fun encodeTestPayload(payload: TestWebhookPayload): String = codec.encodeToString(payload)
    fun encodePrettyTestPayload(payload: TestWebhookPayload): String = prettyCodec.encodeToString(payload)

    fun decodeHeaders(headersJson: String): Map<String, String> {
        if (headersJson.isBlank()) return emptyMap()
        return runCatching {
            codec.decodeFromString<Map<String, String>>(headersJson)
        }.getOrDefault(emptyMap())
    }

    fun encodeHeaders(headers: Map<String, String>): String {
        val cleaned = headers.entries
            .filter { it.key.isNotBlank() }
            .associate { it.key.trim() to it.value.trim() }
        return codec.encodeToString(cleaned)
    }
}
