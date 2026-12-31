package com.mohatamim.smsbridge.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mohatamim.smsbridge.core.constants.AppConstants
import com.mohatamim.smsbridge.data.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = AppConstants.DATASTORE_NAME
)

data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val smsConsentGranted: Boolean = false,
    val smsConsentTimestamp: Long = 0L,
    val forwardingEnabled: Boolean = false,
    val queuePaused: Boolean = false,
    val foregroundServiceEnabled: Boolean = false,
    val autoRetryEnabled: Boolean = true,
    val baseRetrySeconds: Int = AppConstants.DEFAULT_BASE_RETRY_SECONDS,
    val dynamicColorEnabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val maskSendersInLogs: Boolean = false
)

interface PreferencesRepository {
    val settings: Flow<AppSettings>
    suspend fun getSettings(): AppSettings
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setSmsConsent(granted: Boolean, timestamp: Long = System.currentTimeMillis())
    suspend fun setForwardingEnabled(enabled: Boolean)
    suspend fun setQueuePaused(paused: Boolean)
    suspend fun setForegroundServiceEnabled(enabled: Boolean)
    suspend fun setAutoRetryEnabled(enabled: Boolean)
    suspend fun setBaseRetrySeconds(seconds: Int)
    suspend fun setDynamicColorEnabled(enabled: Boolean)
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setMaskSendersInLogs(mask: Boolean)
    suspend fun resetAll()
}

@Singleton
class AppPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) : PreferencesRepository {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SMS_CONSENT_GRANTED = booleanPreferencesKey("sms_consent_granted")
        val SMS_CONSENT_TIMESTAMP = longPreferencesKey("sms_consent_timestamp")
        val FORWARDING_ENABLED = booleanPreferencesKey("forwarding_enabled")
        val QUEUE_PAUSED = booleanPreferencesKey("queue_paused")
        val FOREGROUND_SERVICE_ENABLED = booleanPreferencesKey("foreground_service_enabled")
        val AUTO_RETRY_ENABLED = booleanPreferencesKey("auto_retry_enabled")
        val BASE_RETRY_SECONDS = intPreferencesKey("base_retry_seconds")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val MASK_SENDERS_IN_LOGS = booleanPreferencesKey("mask_senders_in_logs")
    }

    override val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            smsConsentGranted = prefs[Keys.SMS_CONSENT_GRANTED] ?: false,
            smsConsentTimestamp = prefs[Keys.SMS_CONSENT_TIMESTAMP] ?: 0L,
            forwardingEnabled = prefs[Keys.FORWARDING_ENABLED] ?: false,
            queuePaused = prefs[Keys.QUEUE_PAUSED] ?: false,
            foregroundServiceEnabled = prefs[Keys.FOREGROUND_SERVICE_ENABLED] ?: false,
            autoRetryEnabled = prefs[Keys.AUTO_RETRY_ENABLED] ?: true,
            baseRetrySeconds = prefs[Keys.BASE_RETRY_SECONDS] ?: AppConstants.DEFAULT_BASE_RETRY_SECONDS,
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: false,
            themeMode = ThemeMode.fromString(prefs[Keys.THEME_MODE]),
            maskSendersInLogs = prefs[Keys.MASK_SENDERS_IN_LOGS] ?: false
        )
    }

    override suspend fun getSettings(): AppSettings = settings.first()

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    override suspend fun setSmsConsent(granted: Boolean, timestamp: Long) {
        context.dataStore.edit {
            it[Keys.SMS_CONSENT_GRANTED] = granted
            it[Keys.SMS_CONSENT_TIMESTAMP] = if (granted) timestamp else 0L
            if (!granted) {
                it[Keys.FORWARDING_ENABLED] = false
                it[Keys.FOREGROUND_SERVICE_ENABLED] = false
            }
        }
    }

    override suspend fun setForwardingEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FORWARDING_ENABLED] = enabled }
    }

    override suspend fun setQueuePaused(paused: Boolean) {
        context.dataStore.edit { it[Keys.QUEUE_PAUSED] = paused }
    }

    override suspend fun setForegroundServiceEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FOREGROUND_SERVICE_ENABLED] = enabled }
    }

    override suspend fun setAutoRetryEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_RETRY_ENABLED] = enabled }
    }

    override suspend fun setBaseRetrySeconds(seconds: Int) {
        context.dataStore.edit { it[Keys.BASE_RETRY_SECONDS] = seconds.coerceIn(5, 300) }
    }

    override suspend fun setDynamicColorEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR_ENABLED] = enabled }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setMaskSendersInLogs(mask: Boolean) {
        context.dataStore.edit { it[Keys.MASK_SENDERS_IN_LOGS] = mask }
    }

    override suspend fun resetAll() {
        context.dataStore.edit { it.clear() }
    }
}
