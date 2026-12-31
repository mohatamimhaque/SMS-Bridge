package com.mohatamim.smsbridge

import com.mohatamim.smsbridge.core.util.PrivacySanitizer
import com.mohatamim.smsbridge.queue.RetryPolicy
import com.mohatamim.smsbridge.scanner.QrConfigParser
import com.mohatamim.smsbridge.scanner.QrParseResult
import com.mohatamim.smsbridge.webhook.WebhookClient
import com.mohatamim.smsbridge.webhook.WebhookValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebhookAndQrTest {

    @Test
    fun `webhook validator enforces https and blocks private endpoints by default`() {
        assertTrue(WebhookValidator.validateUrl("https://hooks.example.com/sms", allowPrivateLan = false).isValid)
        assertFalse(WebhookValidator.validateUrl("http://hooks.example.com/sms", allowPrivateLan = false).isValid)
        assertFalse(WebhookValidator.validateUrl("https://localhost:8443/hook", allowPrivateLan = false).isValid)
        assertFalse(WebhookValidator.validateUrl("https://192.168.1.10/hook", allowPrivateLan = false).isValid)
        assertFalse(WebhookValidator.validateUrl("http://192.168.1.10:8080/hook", allowPrivateLan = false).isValid)
        assertFalse(WebhookValidator.validateUrl("https://10.0.0.5/hook", allowPrivateLan = false).isValid)
        assertFalse(WebhookValidator.validateUrl("https://127.0.0.1/hook", allowPrivateLan = false).isValid)
        assertFalse(WebhookValidator.validateUrl("https://169.254.169.254/latest", allowPrivateLan = false).isValid)
    }

    @Test
    fun `webhook validator permits private lan when opt-in toggle enabled`() {
        assertTrue(WebhookValidator.validateUrl("http://192.168.1.10:8080/hook", allowPrivateLan = true).isValid)
        assertTrue(WebhookValidator.validateUrl("http://localhost:3000/sms", allowPrivateLan = true).isValid)
        // Remote HTTP must stay blocked even with LAN toggle on
        assertFalse(WebhookValidator.validateUrl("http://hooks.example.com/sms", allowPrivateLan = true).isValid)
    }

    @Test
    fun `webhook validator rejects embedded credentials`() {
        assertFalse(WebhookValidator.validateUrl("https://user:pass@hooks.example.com/sms").isValid)
        assertFalse(WebhookValidator.validateUrl("https://token@hooks.example.com/sms").isValid)
    }

    @Test
    fun `qr parser supports plain url and v1 json config`() {
        val plain = QrConfigParser.parse("https://example.com/webhook")
        assertTrue(plain is QrParseResult.Success)
        assertEquals("https://example.com/webhook", (plain as QrParseResult.Success).config.url)
        assertFalse(plain.config.fromStructuredJson)

        val structured = QrConfigParser.parse(
            """{"version":1,"url":"https://example.com/hook","method":"POST"}"""
        )
        assertTrue(structured is QrParseResult.Success)
        assertEquals("https://example.com/hook", (structured as QrParseResult.Success).config.url)
        assertTrue(structured.config.fromStructuredJson)
    }

    @Test
    fun `qr parser rejects malformed json, non-POST, wrong version, and credentials`() {
        assertTrue(QrConfigParser.parse("""{"version":2,"url":"https://example.com/h","method":"POST"}""") is QrParseResult.Error)
        assertTrue(QrConfigParser.parse("""{"version":1,"url":"https://example.com/h","method":"GET"}""") is QrParseResult.Error)
        assertTrue(QrConfigParser.parse("""{"version":1,"url":"https://user:pw@example.com/h","method":"POST"}""") is QrParseResult.Error)
        assertTrue(QrConfigParser.parse("""{"version":1,"url":"https://example.com/h","extra":true}""") is QrParseResult.Error)
        assertTrue(QrConfigParser.parse("not a url") is QrParseResult.Error)
    }

    @Test
    fun `retry policy follows exponential schedule and caps at 15 minutes`() {
        assertEquals(5_000L, RetryPolicy.computeDelayMs(1))
        assertEquals(15_000L, RetryPolicy.computeDelayMs(2))
        assertEquals(30_000L, RetryPolicy.computeDelayMs(3))
        assertEquals(60_000L, RetryPolicy.computeDelayMs(4))
        assertEquals(120_000L, RetryPolicy.computeDelayMs(5))
        assertEquals(900_000L, RetryPolicy.computeDelayMs(20))
        // Retry-After overrides exponential delay (still capped at 15m)
        assertEquals(42_000L, RetryPolicy.computeDelayMs(1, retryAfterMs = 42_000L))
        assertEquals(900_000L, RetryPolicy.computeDelayMs(1, retryAfterMs = 3_600_000L))
    }

    @Test
    fun `retry after header parser supports seconds`() {
        assertEquals(12_000L, WebhookClient.parseRetryAfterMillis("12"))
        assertEquals(null, WebhookClient.parseRetryAfterMillis("invalid"))
    }

    @Test
    fun `privacy sanitizer redacts secrets and protects csv export`() {
        assertTrue(PrivacySanitizer.isSensitiveHeader("Authorization"))
        assertTrue(PrivacySanitizer.isSensitiveHeader("X-Webhook-Secret"))
        assertFalse(PrivacySanitizer.isSensitiveHeader("X-Tenant-Id"))
        assertEquals("+88***78", PrivacySanitizer.maskSender("+8801712345678", true))
        assertEquals("'=SUM(A1:A2)", PrivacySanitizer.csvEscape("=SUM(A1:A2)").trim('"'))
        assertTrue(PrivacySanitizer.sanitizeError("Bearer superSecretToken123")!!.contains("[REDACTED]"))
    }
}
