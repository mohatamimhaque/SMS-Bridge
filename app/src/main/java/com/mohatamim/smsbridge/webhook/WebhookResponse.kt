package com.mohatamim.smsbridge.webhook

sealed class WebhookDeliveryResult {
    abstract val requestAt: Long
    abstract val responseAt: Long
    abstract val durationMs: Long

    data class Success(
        val httpCode: Int,
        override val requestAt: Long,
        override val responseAt: Long,
        override val durationMs: Long
    ) : WebhookDeliveryResult()

    data class RetryableFailure(
        val httpCode: Int?,
        val errorMessage: String,
        val retryAfterMs: Long? = null,
        override val requestAt: Long,
        override val responseAt: Long,
        override val durationMs: Long
    ) : WebhookDeliveryResult()

    data class PermanentFailure(
        val httpCode: Int?,
        val errorMessage: String,
        override val requestAt: Long,
        override val responseAt: Long,
        override val durationMs: Long
    ) : WebhookDeliveryResult()
}
