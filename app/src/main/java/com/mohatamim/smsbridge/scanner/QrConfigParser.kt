package com.mohatamim.smsbridge.scanner

import com.mohatamim.smsbridge.webhook.ValidationResult
import com.mohatamim.smsbridge.webhook.WebhookValidator
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class QrWebhookConfigPayload(
    val version: Int? = null,
    val url: String? = null,
    val method: String? = null
)

data class ParsedQrWebhook(
    val url: String,
    val method: String = "POST",
    val version: Int = 1,
    val fromStructuredJson: Boolean = false
)

sealed class QrParseResult {
    data class Success(val config: ParsedQrWebhook) : QrParseResult()
    data class Error(val reason: String) : QrParseResult()
}

object QrConfigParser {
    private val json = Json {
        ignoreUnknownKeys = false
        isLenient = false
    }

    fun parse(rawContent: String, allowPrivateLan: Boolean = false): QrParseResult {
        val trimmed = rawContent.trim()
        if (trimmed.isEmpty()) {
            return QrParseResult.Error("QR code content is empty.")
        }

        val parsed = if (trimmed.startsWith("{")) {
            val payload = try {
                json.decodeFromString<QrWebhookConfigPayload>(trimmed)
            } catch (e: Exception) {
                return QrParseResult.Error("Malformed or unsupported QR JSON configuration.")
            }

            if (payload.version != 1) {
                return QrParseResult.Error("Unsupported QR configuration version. Expected version 1.")
            }
            val method = (payload.method ?: "POST").trim().uppercase()
            if (method != "POST") {
                return QrParseResult.Error("Only HTTP POST webhooks are supported (found '$method').")
            }
            val url = payload.url?.trim().orEmpty()
            if (url.isEmpty()) {
                return QrParseResult.Error("QR configuration is missing a webhook URL.")
            }
            ParsedQrWebhook(url = url, method = method, version = 1, fromStructuredJson = true)
        } else if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            ParsedQrWebhook(url = trimmed, method = "POST", version = 1, fromStructuredJson = false)
        } else {
            return QrParseResult.Error("QR code must contain a webhook URL or version 1 JSON config.")
        }

        return when (val validation = WebhookValidator.validateUrl(parsed.url, allowPrivateLan)) {
            is ValidationResult.Valid -> QrParseResult.Success(parsed)
            is ValidationResult.Invalid -> QrParseResult.Error(validation.reason)
        }
    }
}
