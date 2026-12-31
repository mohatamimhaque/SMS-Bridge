package com.mohatamim.smsbridge

import com.mohatamim.smsbridge.data.database.WebhookConfigEntity
import com.mohatamim.smsbridge.webhook.SmsWebhookPayload
import com.mohatamim.smsbridge.webhook.TestWebhookPayload
import com.mohatamim.smsbridge.webhook.WebhookClient
import com.mohatamim.smsbridge.webhook.WebhookDeliveryResult
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

class WebhookClientHttpTest {

    private lateinit var server: MockWebServer
    private lateinit var client: WebhookClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = WebhookClient(OkHttpClient())
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun testConfig(url: String = server.url("/webhook").toString(), timeout: Int = 5) =
        WebhookConfigEntity(
            url = url,
            timeoutSeconds = timeout,
            headersJson = """{"X-Custom":"sms-bridge"}""",
            allowPrivateLan = true
        )

    private fun samplePayload() = SmsWebhookPayload(
        eventId = "evt-12345",
        sender = "+8801712345678",
        message = "Test OTP 654321",
        receivedAt = "2026-12-27T05:40:00Z",
        simSlot = 1
    )

    @Test
    fun `http 200 returns success and sends exact json payload and custom headers`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":true}"""))

        val result = client.sendSmsPayload(testConfig(), samplePayload())
        assertTrue(result is WebhookDeliveryResult.Success)
        assertEquals(200, (result as WebhookDeliveryResult.Success).httpCode)

        val recorded = server.takeRequest(2, TimeUnit.SECONDS)!!
        assertEquals("POST", recorded.method)
        assertEquals("sms-bridge", recorded.getHeader("X-Custom"))
        assertEquals("evt-12345", recorded.getHeader("X-SMS-Bridge-Event-ID"))
        val body = recorded.body.readUtf8()
        assertTrue(body.contains(""""event":"sms.received""""))
        assertTrue(body.contains(""""event_id":"evt-12345""""))
        assertTrue(body.contains(""""sim_slot":1"""))
        assertTrue(body.contains(""""app":"SMS Bridge""""))
    }

    @Test
    fun `http 404 returns permanent failure`() = runTest {
        server.enqueue(MockResponse().setResponseCode(404))
        val result = client.sendSmsPayload(testConfig(), samplePayload())
        assertTrue(result is WebhookDeliveryResult.PermanentFailure)
        assertEquals(404, (result as WebhookDeliveryResult.PermanentFailure).httpCode)
    }

    @Test
    fun `http 429 returns retryable failure honoring Retry-After`() = runTest {
        server.enqueue(MockResponse().setResponseCode(429).addHeader("Retry-After", "30"))
        val result = client.sendSmsPayload(testConfig(), samplePayload())
        assertTrue(result is WebhookDeliveryResult.RetryableFailure)
        val retry = result as WebhookDeliveryResult.RetryableFailure
        assertEquals(429, retry.httpCode)
        assertEquals(30_000L, retry.retryAfterMs)
    }

    @Test
    fun `http 503 returns retryable failure`() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        val result = client.sendSmsPayload(testConfig(), samplePayload())
        assertTrue(result is WebhookDeliveryResult.RetryableFailure)
        assertEquals(503, (result as WebhookDeliveryResult.RetryableFailure).httpCode)
    }

    @Test
    fun `http 302 redirect is blocked as permanent failure`() = runTest {
        server.enqueue(MockResponse().setResponseCode(302).addHeader("Location", "https://evil.example.com"))
        val result = client.sendSmsPayload(testConfig(), samplePayload())
        assertTrue(result is WebhookDeliveryResult.PermanentFailure)
        assertEquals(302, (result as WebhookDeliveryResult.PermanentFailure).httpCode)
    }

    @Test
    fun `test webhook sends synthetic event clearly marked as test`() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))
        val result = client.sendTestPayload(testConfig())
        assertTrue(result is WebhookDeliveryResult.Success)
        val recorded = server.takeRequest(2, TimeUnit.SECONDS)!!
        val body = recorded.body.readUtf8()
        assertTrue(body.contains(""""event":"webhook.test""""))
        assertTrue(body.contains(""""test":true"""))
        assertTrue(body.contains(""""sender":"${TestWebhookPayload.DEFAULT_DEMO_SENDER}""""))
        assertTrue(body.contains(""""message":"${TestWebhookPayload.DEFAULT_DEMO_MESSAGE}""""))
    }

    @Test
    fun `test webhook sends custom sender and message`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200))
        val result = client.sendTestPayload(
            config = testConfig(),
            sender = " +8801712345678 ",
            message = " Custom OTP 4321 "
        )
        assertTrue(result is WebhookDeliveryResult.Success)
        val recorded = server.takeRequest(2, TimeUnit.SECONDS)!!
        val body = recorded.body.readUtf8()
        assertTrue(body.contains(""""event":"webhook.test""""))
        assertTrue(body.contains(""""test":true"""))
        assertTrue(body.contains(""""sender":"+8801712345678""""))
        assertTrue(body.contains(""""message":"Custom OTP 4321""""))
    }
}
