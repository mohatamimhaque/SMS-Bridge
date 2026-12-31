package com.mohatamim.smsbridge.webhook

import com.mohatamim.smsbridge.core.util.PrivacySanitizer
import com.mohatamim.smsbridge.core.util.TimeFormatter
import com.mohatamim.smsbridge.data.database.WebhookConfigEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.InetAddress
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.SSLException

interface WebhookSender {
    suspend fun sendSmsPayload(
        config: WebhookConfigEntity,
        payload: SmsWebhookPayload
    ): WebhookDeliveryResult

    suspend fun sendTestPayload(config: WebhookConfigEntity): WebhookDeliveryResult

    suspend fun sendTestPayload(
        config: WebhookConfigEntity,
        sender: String?,
        message: String?
    ): WebhookDeliveryResult = sendTestPayload(config)
}

@Singleton
class WebhookClient @Inject constructor(
    private val baseOkHttpClient: OkHttpClient
) : WebhookSender {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun sendSmsPayload(
        config: WebhookConfigEntity,
        payload: SmsWebhookPayload
    ): WebhookDeliveryResult {
        val bodyJson = WebhookJson.encodePayload(payload)
        return executePost(config, bodyJson, eventIdHeader = payload.eventId)
    }

    override suspend fun sendTestPayload(config: WebhookConfigEntity): WebhookDeliveryResult =
        sendTestPayload(config, sender = null, message = null)

    override suspend fun sendTestPayload(
        config: WebhookConfigEntity,
        sender: String?,
        message: String?
    ): WebhookDeliveryResult {
        val eventId = "test-${UUID.randomUUID()}"
        val payload = TestWebhookPayload(
            eventId = eventId,
            sender = sender?.trim()?.takeIf { it.isNotEmpty() } ?: TestWebhookPayload.DEFAULT_DEMO_SENDER,
            message = message?.trim()?.takeIf { it.isNotEmpty() } ?: TestWebhookPayload.DEFAULT_DEMO_MESSAGE,
            sentAt = TimeFormatter.toIsoUtc(System.currentTimeMillis())
        )
        val bodyJson = WebhookJson.encodeTestPayload(payload)
        return executePost(config, bodyJson, eventIdHeader = eventId)
    }

    internal suspend fun executePost(
        config: WebhookConfigEntity,
        bodyJson: String,
        eventIdHeader: String? = null
    ): WebhookDeliveryResult = withContext(Dispatchers.IO) {
        val requestAt = System.currentTimeMillis()
        val urlValidation = WebhookValidator.validateUrl(config.url, config.allowPrivateLan)
        if (urlValidation is ValidationResult.Invalid) {
            val now = System.currentTimeMillis()
            return@withContext WebhookDeliveryResult.PermanentFailure(
                httpCode = null,
                errorMessage = urlValidation.reason,
                requestAt = requestAt,
                responseAt = now,
                durationMs = (now - requestAt).coerceAtLeast(0L)
            )
        }

        val customHeaders = WebhookJson.decodeHeaders(config.headersJson)
        val headerValidation = WebhookValidator.validateHeaders(customHeaders)
        if (headerValidation is ValidationResult.Invalid) {
            val now = System.currentTimeMillis()
            return@withContext WebhookDeliveryResult.PermanentFailure(
                httpCode = null,
                errorMessage = headerValidation.reason,
                requestAt = requestAt,
                responseAt = now,
                durationMs = (now - requestAt).coerceAtLeast(0L)
            )
        }

        val timeoutSec = config.timeoutSeconds.coerceIn(5, 60).toLong()
        val client = baseOkHttpClient.newBuilder()
            .connectTimeout(timeoutSec, TimeUnit.SECONDS)
            .readTimeout(timeoutSec, TimeUnit.SECONDS)
            .writeTimeout(timeoutSec, TimeUnit.SECONDS)
            .callTimeout(timeoutSec + 5, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .dns(object : okhttp3.Dns {
                override fun lookup(hostname: String): List<InetAddress> {
                    val addresses = InetAddress.getAllByName(hostname).toList()
                    val check = WebhookValidator.validateResolvedAddresses(
                        host = hostname,
                        addresses = addresses,
                        allowPrivateLan = config.allowPrivateLan
                    )
                    if (check is ValidationResult.Invalid) {
                        throw BlockedDestinationException(check.reason)
                    }
                    return addresses
                }
            })
            .build()

        val requestBuilder = Request.Builder()
            .url(config.url.trim())
            .post(bodyJson.toRequestBody(jsonMediaType))
            .header("Content-Type", "application/json; charset=utf-8")
            .header("Accept", "application/json")
            .header("User-Agent", "SMS-Bridge-Android/1.0")

        if (!eventIdHeader.isNullOrBlank()) {
            requestBuilder.header("X-SMS-Bridge-Event-ID", eventIdHeader)
        }

        customHeaders.forEach { (name, value) ->
            if (!name.equals("Content-Type", ignoreCase = true) &&
                !name.equals("Accept", ignoreCase = true)
            ) {
                requestBuilder.header(name.trim(), value.trim())
            }
        }

        if (config.authEnabled &&
            config.authHeaderName.isNotBlank() &&
            config.authHeaderValue.isNotBlank()
        ) {
            requestBuilder.header(config.authHeaderName.trim(), config.authHeaderValue.trim())
        }

        val startNanos = System.nanoTime()
        try {
            client.newCall(requestBuilder.build()).execute().use { response ->
                val responseAt = System.currentTimeMillis()
                val durationMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(0L)
                val code = response.code

                when {
                    code in 200..299 -> {
                        WebhookDeliveryResult.Success(
                            httpCode = code,
                            requestAt = requestAt,
                            responseAt = responseAt,
                            durationMs = durationMs
                        )
                    }
                    code in 300..399 -> {
                        WebhookDeliveryResult.PermanentFailure(
                            httpCode = code,
                            errorMessage = "Redirect ($code) blocked for webhook security. Configure the final destination URL directly.",
                            requestAt = requestAt,
                            responseAt = responseAt,
                            durationMs = durationMs
                        )
                    }
                    code == 429 -> {
                        val retryAfterMs = parseRetryAfterMillis(response.header("Retry-After"))
                        WebhookDeliveryResult.RetryableFailure(
                            httpCode = code,
                            errorMessage = "Rate limited by webhook endpoint (HTTP 429).",
                            retryAfterMs = retryAfterMs,
                            requestAt = requestAt,
                            responseAt = responseAt,
                            durationMs = durationMs
                        )
                    }
                    code in 400..499 -> {
                        WebhookDeliveryResult.PermanentFailure(
                            httpCode = code,
                            errorMessage = "Client error HTTP $code (${response.message.ifBlank { "Rejected by endpoint" }}).",
                            requestAt = requestAt,
                            responseAt = responseAt,
                            durationMs = durationMs
                        )
                    }
                    code in 500..599 -> {
                        val retryAfterMs = parseRetryAfterMillis(response.header("Retry-After"))
                        WebhookDeliveryResult.RetryableFailure(
                            httpCode = code,
                            errorMessage = "Server error HTTP $code (${response.message.ifBlank { "Endpoint unavailable" }}).",
                            retryAfterMs = retryAfterMs,
                            requestAt = requestAt,
                            responseAt = responseAt,
                            durationMs = durationMs
                        )
                    }
                    else -> {
                        WebhookDeliveryResult.RetryableFailure(
                            httpCode = code,
                            errorMessage = "Unexpected HTTP status $code.",
                            requestAt = requestAt,
                            responseAt = responseAt,
                            durationMs = durationMs
                        )
                    }
                }
            }
        } catch (e: BlockedDestinationException) {
            val responseAt = System.currentTimeMillis()
            val durationMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(0L)
            WebhookDeliveryResult.PermanentFailure(
                httpCode = null,
                errorMessage = e.message ?: "Blocked unsafe network destination.",
                requestAt = requestAt,
                responseAt = responseAt,
                durationMs = durationMs
            )
        } catch (e: UnknownHostException) {
            retryableFromException("DNS lookup failed for webhook host.", requestAt, startNanos)
        } catch (e: SocketTimeoutException) {
            retryableFromException("Connection timed out after ${timeoutSec}s.", requestAt, startNanos)
        } catch (e: SSLException) {
            retryableFromException(
                PrivacySanitizer.sanitizeError("TLS/SSL handshake failed: ${e.message}") ?: "TLS/SSL error.",
                requestAt,
                startNanos
            )
        } catch (e: IOException) {
            val msg = if (e.message?.contains("Canceled", ignoreCase = true) == true) {
                "Request cancelled."
            } else {
                PrivacySanitizer.sanitizeError("Network error: ${e.message ?: "Connection failed"}") ?: "Network error."
            }
            retryableFromException(msg, requestAt, startNanos)
        } catch (e: Exception) {
            val responseAt = System.currentTimeMillis()
            val durationMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(0L)
            WebhookDeliveryResult.PermanentFailure(
                httpCode = null,
                errorMessage = PrivacySanitizer.sanitizeError(e.message) ?: "Unexpected request error.",
                requestAt = requestAt,
                responseAt = responseAt,
                durationMs = durationMs
            )
        }
    }

    private fun retryableFromException(
        message: String,
        requestAt: Long,
        startNanos: Long
    ): WebhookDeliveryResult.RetryableFailure {
        val responseAt = System.currentTimeMillis()
        val durationMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(0L)
        return WebhookDeliveryResult.RetryableFailure(
            httpCode = null,
            errorMessage = message,
            retryAfterMs = null,
            requestAt = requestAt,
            responseAt = responseAt,
            durationMs = durationMs
        )
    }

    companion object {
        fun parseRetryAfterMillis(headerValue: String?, nowMillis: Long = System.currentTimeMillis()): Long? {
            if (headerValue.isNullOrBlank()) return null
            val trimmed = headerValue.trim()
            trimmed.toLongOrNull()?.let { seconds ->
                if (seconds >= 0L) return (seconds * 1000L).coerceAtMost(15L * 60L * 1000L)
            }
            return runCatching {
                val parsed = ZonedDateTime.parse(trimmed, DateTimeFormatter.RFC_1123_DATE_TIME)
                val diff = parsed.toInstant().toEpochMilli() - nowMillis
                diff.coerceIn(0L, 15L * 60L * 1000L)
            }.getOrNull()
        }
    }
}

private class BlockedDestinationException(message: String) : IOException(message)
