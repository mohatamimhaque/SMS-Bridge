package com.mohatamim.smsbridge

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.mohatamim.smsbridge.data.database.SmsBridgeDatabase
import com.mohatamim.smsbridge.data.database.WebhookConfigEntity
import com.mohatamim.smsbridge.data.model.SmsStatus
import com.mohatamim.smsbridge.data.model.ThemeMode
import com.mohatamim.smsbridge.data.preferences.AppSettings
import com.mohatamim.smsbridge.data.preferences.PreferencesRepository
import com.mohatamim.smsbridge.data.repository.SmsBridgeRepository
import com.mohatamim.smsbridge.queue.QueueCoordinator
import com.mohatamim.smsbridge.queue.QueueRunResult
import com.mohatamim.smsbridge.queue.QueueWorkScheduler
import com.mohatamim.smsbridge.webhook.SmsWebhookPayload
import com.mohatamim.smsbridge.webhook.WebhookDeliveryResult
import com.mohatamim.smsbridge.webhook.WebhookSender
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QueueAndDatabaseRobolectricTest {

    private lateinit var database: SmsBridgeDatabase
    private lateinit var repository: SmsBridgeRepository
    private lateinit var fakePrefs: FakePreferencesRepository
    private lateinit var fakeScheduler: FakeQueueScheduler

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, SmsBridgeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = SmsBridgeRepository(database)
        fakePrefs = FakePreferencesRepository(
            AppSettings(
                onboardingCompleted = true,
                smsConsentGranted = true,
                forwardingEnabled = true,
                queuePaused = false,
                autoRetryEnabled = true
            )
        )
        fakeScheduler = FakeQueueScheduler()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `duplicate sms inside 5s bucket is prevented`() = runTest {
        val ts = 1_700_000_000_000L
        val first = repository.enqueueSmsEvent("+88017", "Hello", ts, 1)
        val duplicate = repository.enqueueSmsEvent("+88017", "Hello", ts + 1_000L, 1)
        assertNotNull(first)
        assertNull(duplicate)
        assertEquals(1, repository.allEvents.first().size)
    }

    @Test
    fun `sequential queue delivers strictly oldest first`() = runTest {
        repository.saveWebhookConfig(WebhookConfigEntity(url = "https://example.com/hook"))
        val e1 = repository.enqueueSmsEvent("+100", "First", 10_000L, 1)!!
        val e2 = repository.enqueueSmsEvent("+200", "Second", 20_000L, 1)!!
        val deliveredOrder = mutableListOf<String>()

        val sender = object : WebhookSender {
            override suspend fun sendSmsPayload(config: WebhookConfigEntity, payload: SmsWebhookPayload): WebhookDeliveryResult {
                deliveredOrder.add(payload.eventId)
                return WebhookDeliveryResult.Success(200, 1L, 2L, 1L)
            }
            override suspend fun sendTestPayload(config: WebhookConfigEntity): WebhookDeliveryResult =
                WebhookDeliveryResult.Success(200, 1L, 2L, 1L)
        }

        val coordinator = QueueCoordinator(repository, fakePrefs, sender, fakeScheduler)
        val result = coordinator.processQueue()

        assertEquals(QueueRunResult.DrainedAll, result)
        assertEquals(listOf(e1.eventId, e2.eventId), deliveredOrder)
        assertEquals(SmsStatus.DELIVERED.name, repository.observeEvent(e1.eventId).first()?.status)
        assertEquals(SmsStatus.DELIVERED.name, repository.observeEvent(e2.eventId).first()?.status)
    }

    @Test
    fun `http 400 marks event failed and continues to next event`() = runTest {
        repository.saveWebhookConfig(WebhookConfigEntity(url = "https://example.com/hook"))
        val e1 = repository.enqueueSmsEvent("+100", "Bad", 10_000L, 1)!!
        val e2 = repository.enqueueSmsEvent("+200", "Good", 20_000L, 1)!!

        val sender = object : WebhookSender {
            override suspend fun sendSmsPayload(config: WebhookConfigEntity, payload: SmsWebhookPayload): WebhookDeliveryResult {
                return if (payload.eventId == e1.eventId) {
                    WebhookDeliveryResult.PermanentFailure(400, "Bad request", 1L, 2L, 1L)
                } else {
                    WebhookDeliveryResult.Success(201, 1L, 2L, 1L)
                }
            }
            override suspend fun sendTestPayload(config: WebhookConfigEntity): WebhookDeliveryResult =
                WebhookDeliveryResult.Success(200, 1L, 2L, 1L)
        }

        val coordinator = QueueCoordinator(repository, fakePrefs, sender, fakeScheduler)
        val result = coordinator.processQueue()

        assertEquals(QueueRunResult.DrainedAll, result)
        assertEquals(SmsStatus.FAILED.name, repository.observeEvent(e1.eventId).first()?.status)
        assertEquals(SmsStatus.DELIVERED.name, repository.observeEvent(e2.eventId).first()?.status)
    }

    @Test
    fun `http 503 halts queue in RETRY_WAIT preserving event_id and order`() = runTest {
        repository.saveWebhookConfig(WebhookConfigEntity(url = "https://example.com/hook"))
        val e1 = repository.enqueueSmsEvent("+100", "RetryMe", 10_000L, 1)!!
        val e2 = repository.enqueueSmsEvent("+200", "Later", 20_000L, 1)!!
        val seenIds = mutableListOf<String>()

        val sender = object : WebhookSender {
            override suspend fun sendSmsPayload(config: WebhookConfigEntity, payload: SmsWebhookPayload): WebhookDeliveryResult {
                seenIds.add(payload.eventId)
                return WebhookDeliveryResult.RetryableFailure(503, "Service Unavailable", null, 1_000L, 2_000L, 1_000L)
            }
            override suspend fun sendTestPayload(config: WebhookConfigEntity): WebhookDeliveryResult =
                WebhookDeliveryResult.Success(200, 1L, 2L, 1L)
        }

        val coordinator = QueueCoordinator(repository, fakePrefs, sender, fakeScheduler)
        val result = coordinator.processQueue()

        assertTrue(result is QueueRunResult.WaitingRetry)
        assertEquals(listOf(e1.eventId), seenIds)
        assertEquals(SmsStatus.RETRY_WAIT.name, repository.observeEvent(e1.eventId).first()?.status)
        assertEquals(SmsStatus.PENDING.name, repository.observeEvent(e2.eventId).first()?.status)
        assertEquals(1, fakeScheduler.delayedCalls.size)
    }

    @Test
    fun `consent revocation stops processing immediately`() = runTest {
        repository.saveWebhookConfig(WebhookConfigEntity(url = "https://example.com/hook"))
        val e1 = repository.enqueueSmsEvent("+100", "Hold", 10_000L, 1)!!
        fakePrefs.setSmsConsent(false)

        val sender = object : WebhookSender {
            override suspend fun sendSmsPayload(config: WebhookConfigEntity, payload: SmsWebhookPayload): WebhookDeliveryResult =
                throw AssertionError("Network must not be called when consent is revoked")
            override suspend fun sendTestPayload(config: WebhookConfigEntity): WebhookDeliveryResult =
                WebhookDeliveryResult.Success(200, 1L, 2L, 1L)
        }

        val coordinator = QueueCoordinator(repository, fakePrefs, sender, fakeScheduler)
        val result = coordinator.processQueue()

        assertEquals(QueueRunResult.ConsentMissing, result)
        assertEquals(SmsStatus.PENDING.name, repository.observeEvent(e1.eventId).first()?.status)
    }

    @Test
    fun `interrupted SENDING row is recovered and delivered`() = runTest {
        repository.saveWebhookConfig(WebhookConfigEntity(url = "https://example.com/hook"))
        val e1 = repository.enqueueSmsEvent("+100", "Recovered", 10_000L, 1)!!
        database.smsEventDao().claimForSending(e1.id)
        assertEquals(SmsStatus.SENDING.name, repository.observeEvent(e1.eventId).first()?.status)

        val sender = object : WebhookSender {
            override suspend fun sendSmsPayload(config: WebhookConfigEntity, payload: SmsWebhookPayload): WebhookDeliveryResult =
                WebhookDeliveryResult.Success(200, 1L, 2L, 1L)
            override suspend fun sendTestPayload(config: WebhookConfigEntity): WebhookDeliveryResult =
                WebhookDeliveryResult.Success(200, 1L, 2L, 1L)
        }

        val coordinator = QueueCoordinator(repository, fakePrefs, sender, fakeScheduler)
        val result = coordinator.processQueue()

        assertEquals(QueueRunResult.DrainedAll, result)
        assertEquals(SmsStatus.DELIVERED.name, repository.observeEvent(e1.eventId).first()?.status)
    }

    @Test
    fun `webhook url replacement delivers next event to updated endpoint`() = runTest {
        repository.saveWebhookConfig(WebhookConfigEntity(url = "https://old.example.com/hook"))
        repository.enqueueSmsEvent("+100", "Msg", 10_000L, 1)!!
        repository.saveWebhookConfig(WebhookConfigEntity(url = "https://new.example.com/hook"))

        var usedUrl = ""
        val sender = object : WebhookSender {
            override suspend fun sendSmsPayload(config: WebhookConfigEntity, payload: SmsWebhookPayload): WebhookDeliveryResult {
                usedUrl = config.url
                return WebhookDeliveryResult.Success(200, 1L, 2L, 1L)
            }
            override suspend fun sendTestPayload(config: WebhookConfigEntity): WebhookDeliveryResult =
                WebhookDeliveryResult.Success(200, 1L, 2L, 1L)
        }

        val coordinator = QueueCoordinator(repository, fakePrefs, sender, fakeScheduler)
        coordinator.processQueue()

        assertEquals("https://new.example.com/hook", usedUrl)
    }

    @Test
    fun `manual retry all failed re-queues events`() = runTest {
        repository.saveWebhookConfig(WebhookConfigEntity(url = "https://example.com/hook"))
        val e1 = repository.enqueueSmsEvent("+100", "FailThenOk", 10_000L, 1)!!
        database.smsEventDao().markFailed(e1.id, 400, "Bad request")

        val sender = object : WebhookSender {
            override suspend fun sendSmsPayload(config: WebhookConfigEntity, payload: SmsWebhookPayload): WebhookDeliveryResult =
                WebhookDeliveryResult.Success(200, 1L, 2L, 1L)
            override suspend fun sendTestPayload(config: WebhookConfigEntity): WebhookDeliveryResult =
                WebhookDeliveryResult.Success(200, 1L, 2L, 1L)
        }

        val coordinator = QueueCoordinator(repository, fakePrefs, sender, fakeScheduler)
        assertEquals(1, coordinator.retryAllFailed())
        assertEquals(SmsStatus.PENDING.name, repository.observeEvent(e1.eventId).first()?.status)
        assertEquals(1, fakeScheduler.immediateCalls)
    }

    @Test
    fun `room migration 1 to 2 adds endpoint_sanitized column preserving rows`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_db"
        context.deleteDatabase(dbName)

        val callback = object : SupportSQLiteOpenHelper.Callback(1) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS delivery_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        event_id TEXT NOT NULL,
                        sender TEXT NOT NULL,
                        request_at INTEGER NOT NULL,
                        response_at INTEGER NOT NULL,
                        http_code INTEGER,
                        duration_ms INTEGER NOT NULL,
                        retry_count INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        error_description TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "INSERT INTO delivery_logs (event_id, sender, request_at, response_at, http_code, duration_ms, retry_count, status, error_description) " +
                        "VALUES ('evt-1', '+8801', 1000, 1050, 200, 50, 1, 'DELIVERED', NULL)"
                )
            }
            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(callback)
                .build()
        )
        val db = helper.writableDatabase
        SmsBridgeDatabase.MIGRATION_1_2.migrate(db)
        db.query("SELECT event_id, endpoint_sanitized FROM delivery_logs").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("evt-1", cursor.getString(0))
            assertTrue(cursor.isNull(1))
        }
        db.close()
        context.deleteDatabase(dbName)
    }
}

private class FakePreferencesRepository(initial: AppSettings) : PreferencesRepository {
    private val state = MutableStateFlow(initial)
    override val settings: Flow<AppSettings> = state
    override suspend fun getSettings(): AppSettings = state.value
    override suspend fun setOnboardingCompleted(completed: Boolean) { state.value = state.value.copy(onboardingCompleted = completed) }
    override suspend fun setSmsConsent(granted: Boolean, timestamp: Long) {
        state.value = state.value.copy(
            smsConsentGranted = granted,
            smsConsentTimestamp = if (granted) timestamp else 0L,
            forwardingEnabled = if (!granted) false else state.value.forwardingEnabled
        )
    }
    override suspend fun setForwardingEnabled(enabled: Boolean) { state.value = state.value.copy(forwardingEnabled = enabled) }
    override suspend fun setQueuePaused(paused: Boolean) { state.value = state.value.copy(queuePaused = paused) }
    override suspend fun setForegroundServiceEnabled(enabled: Boolean) { state.value = state.value.copy(foregroundServiceEnabled = enabled) }
    override suspend fun setAutoRetryEnabled(enabled: Boolean) { state.value = state.value.copy(autoRetryEnabled = enabled) }
    override suspend fun setBaseRetrySeconds(seconds: Int) { state.value = state.value.copy(baseRetrySeconds = seconds) }
    override suspend fun setDynamicColorEnabled(enabled: Boolean) { state.value = state.value.copy(dynamicColorEnabled = enabled) }
    override suspend fun setThemeMode(mode: ThemeMode) { state.value = state.value.copy(themeMode = mode) }
    override suspend fun setMaskSendersInLogs(mask: Boolean) { state.value = state.value.copy(maskSendersInLogs = mask) }
    override suspend fun resetAll() { state.value = AppSettings() }
}

private class FakeQueueScheduler : QueueWorkScheduler {
    var immediateCalls = 0
    val delayedCalls = mutableListOf<Long>()
    override fun scheduleImmediate(replace: Boolean) { immediateCalls += 1 }
    override fun scheduleDelayed(delayMs: Long) { delayedCalls.add(delayMs) }
    override fun cancelAll() = Unit
}
