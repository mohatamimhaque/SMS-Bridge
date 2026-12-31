package com.mohatamim.smsbridge.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohatamim.smsbridge.data.database.WebhookConfigEntity
import com.mohatamim.smsbridge.data.model.SmsStatus
import com.mohatamim.smsbridge.data.model.ThemeMode
import com.mohatamim.smsbridge.data.preferences.AppSettings
import com.mohatamim.smsbridge.data.preferences.PreferencesRepository
import com.mohatamim.smsbridge.data.repository.SmsBridgeRepository
import com.mohatamim.smsbridge.queue.QueueWorkScheduler
import com.mohatamim.smsbridge.service.ServiceController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val webhookConfig: WebhookConfigEntity? = null,
    val ruleCount: Int = 0,
    val hasSmsPermission: Boolean = false,
    val hasNotificationPermission: Boolean = false,
    val hasTelephonyFeature: Boolean = true,
    val isForegroundActive: Boolean = false,
    val feedbackMessage: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SmsBridgeRepository,
    private val preferences: PreferencesRepository,
    private val queueScheduler: QueueWorkScheduler,
    private val serviceController: ServiceController
) : ViewModel() {

    private val permTick = MutableStateFlow(0)
    private val feedback = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferences.settings,
        repository.webhookConfig,
        repository.allFilterRules,
        serviceController.isForegroundActive,
        combine(permTick, feedback) { t, f -> t to f }
    ) { settings, webhook, rules, fgsActive, tail ->
        SettingsUiState(
            settings = settings,
            webhookConfig = webhook,
            ruleCount = rules.size,
            hasSmsPermission = serviceController.hasReceiveSmsPermission(),
            hasNotificationPermission = serviceController.hasNotificationPermission(),
            hasTelephonyFeature = serviceController.hasTelephonyFeature(),
            isForegroundActive = fgsActive,
            feedbackMessage = tail.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(
            hasSmsPermission = serviceController.hasReceiveSmsPermission(),
            hasNotificationPermission = serviceController.hasNotificationPermission(),
            hasTelephonyFeature = serviceController.hasTelephonyFeature()
        )
    )

    fun refreshPermissions() {
        permTick.value += 1
    }

    fun setForwardingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val current = preferences.getSettings()
            if (enabled && !current.smsConsentGranted) {
                feedback.value = "Grant explicit SMS forwarding consent first."
                return@launch
            }
            if (enabled && !serviceController.hasReceiveSmsPermission()) {
                feedback.value = "Grant RECEIVE_SMS permission before enabling forwarding."
                return@launch
            }
            preferences.setForwardingEnabled(enabled)
            if (enabled) {
                if (!current.queuePaused) {
                    queueScheduler.scheduleImmediate(replace = false)
                }
                if (current.foregroundServiceEnabled) {
                    serviceController.startMonitoringIfPermitted()
                }
                feedback.value = "Forwarding enabled."
            } else {
                queueScheduler.cancelAll()
                serviceController.stopMonitoring()
                feedback.value = "Forwarding disabled."
            }
        }
    }

    fun setSmsConsent(granted: Boolean) {
        viewModelScope.launch {
            preferences.setSmsConsent(granted)
            if (!granted) {
                queueScheduler.cancelAll()
                serviceController.stopMonitoring()
                feedback.value = "Consent revoked. Forwarding and monitoring stopped."
            } else {
                feedback.value = "Explicit SMS forwarding consent recorded."
            }
        }
    }

    fun setForegroundServiceEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val current = preferences.getSettings()
            if (enabled && (!current.smsConsentGranted || !current.forwardingEnabled)) {
                feedback.value = "Enable consent and forwarding before starting the foreground service."
                return@launch
            }
            preferences.setForegroundServiceEnabled(enabled)
            if (enabled) {
                val started = serviceController.startMonitoringIfPermitted()
                feedback.value = if (started) {
                    "Optional foreground monitoring started."
                } else {
                    "Unable to start foreground service without SMS permission."
                }
            } else {
                serviceController.stopMonitoring()
                feedback.value = "Foreground monitoring stopped. WorkManager remains active."
            }
        }
    }

    fun setQueuePaused(paused: Boolean) {
        viewModelScope.launch {
            preferences.setQueuePaused(paused)
            if (paused) queueScheduler.cancelAll() else queueScheduler.scheduleImmediate(replace = true)
            feedback.value = if (paused) "Queue paused." else "Queue resumed."
        }
    }

    fun setAutoRetryEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setAutoRetryEnabled(enabled)
        }
    }

    fun setBaseRetrySeconds(seconds: Int) {
        viewModelScope.launch {
            preferences.setBaseRetrySeconds(seconds)
        }
    }

    fun setMaskSendersInLogs(mask: Boolean) {
        viewModelScope.launch {
            preferences.setMaskSendersInLogs(mask)
        }
    }

    fun setDynamicColorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setDynamicColorEnabled(enabled)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferences.setThemeMode(mode)
        }
    }

    fun clearDeliveredQueue() {
        viewModelScope.launch {
            val count = repository.deleteEventsByStatus(SmsStatus.DELIVERED)
            feedback.value = "Removed $count delivered queue event(s)."
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            queueScheduler.cancelAll()
            serviceController.stopMonitoring()
            repository.clearAllAppData()
            preferences.setForwardingEnabled(false)
            preferences.setQueuePaused(false)
            preferences.setForegroundServiceEnabled(false)
            feedback.value = "All events, logs, rules, and webhook settings cleared."
        }
    }

    fun clearFeedback() {
        feedback.value = null
    }
}
