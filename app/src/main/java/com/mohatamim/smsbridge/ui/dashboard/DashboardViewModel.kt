package com.mohatamim.smsbridge.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohatamim.smsbridge.core.network.ConnectivityProvider
import com.mohatamim.smsbridge.core.network.NetworkStatus
import com.mohatamim.smsbridge.data.database.SmsEventEntity
import com.mohatamim.smsbridge.data.database.WebhookConfigEntity
import com.mohatamim.smsbridge.data.model.DashboardStats
import com.mohatamim.smsbridge.data.preferences.AppSettings
import com.mohatamim.smsbridge.data.preferences.PreferencesRepository
import com.mohatamim.smsbridge.data.repository.SmsBridgeRepository
import com.mohatamim.smsbridge.queue.QueueCoordinator
import com.mohatamim.smsbridge.queue.QueueRuntimeState
import com.mohatamim.smsbridge.queue.QueueWorkScheduler
import com.mohatamim.smsbridge.service.ServiceController
import com.mohatamim.smsbridge.webhook.WebhookDeliveryResult
import com.mohatamim.smsbridge.webhook.WebhookSender
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val settings: AppSettings = AppSettings(),
    val stats: DashboardStats = DashboardStats(),
    val webhookConfig: WebhookConfigEntity? = null,
    val networkStatus: NetworkStatus = NetworkStatus(false, "Checking…"),
    val queueRuntime: QueueRuntimeState = QueueRuntimeState(),
    val activeEvent: SmsEventEntity? = null,
    val hasSmsPermission: Boolean = false,
    val hasTelephonyFeature: Boolean = true,
    val isForegroundServiceActive: Boolean = false,
    val isTestingWebhook: Boolean = false,
    val bannerMessage: String? = null,
    val bannerIsError: Boolean = false
)

private data class TestBannerState(
    val isTesting: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: SmsBridgeRepository,
    private val preferences: PreferencesRepository,
    private val connectivityProvider: ConnectivityProvider,
    private val queueCoordinator: QueueCoordinator,
    private val queueScheduler: QueueWorkScheduler,
    private val webhookSender: WebhookSender,
    private val serviceController: ServiceController
) : ViewModel() {

    private val permissionTick = MutableStateFlow(0)
    private val testBanner = MutableStateFlow(TestBannerState())

    val uiState: StateFlow<DashboardUiState> = combine(
        combine(
            preferences.settings,
            repository.dashboardStats,
            repository.webhookConfig,
            connectivityProvider.networkStatus
        ) { settings, stats, webhook, network ->
            Quadruple(settings, stats, webhook, network)
        },
        combine(
            queueCoordinator.runtimeState,
            repository.allEvents,
            serviceController.isForegroundActive,
            permissionTick,
            testBanner
        ) { runtime, events, fgsActive, _, banner ->
            val current = runtime.currentEventId?.let { id ->
                events.firstOrNull { it.eventId == id }
            }
            Quintuple(runtime, current, fgsActive, banner, Unit)
        }
    ) { first, second ->
        DashboardUiState(
            settings = first.first,
            stats = first.second,
            webhookConfig = first.third,
            networkStatus = first.fourth,
            queueRuntime = second.first,
            activeEvent = second.second,
            hasSmsPermission = serviceController.hasReceiveSmsPermission(),
            hasTelephonyFeature = serviceController.hasTelephonyFeature(),
            isForegroundServiceActive = second.third,
            isTestingWebhook = second.fourth.isTesting,
            bannerMessage = second.fourth.message,
            bannerIsError = second.fourth.isError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DashboardUiState(
            hasSmsPermission = serviceController.hasReceiveSmsPermission(),
            hasTelephonyFeature = serviceController.hasTelephonyFeature()
        )
    )

    fun refreshPermissions() {
        permissionTick.value += 1
    }

    fun toggleForwardingPause() {
        viewModelScope.launch {
            val current = preferences.getSettings()
            if (current.queuePaused) {
                preferences.setQueuePaused(false)
                queueScheduler.scheduleImmediate(replace = true)
                testBanner.value = TestBannerState(message = "Forwarding queue resumed.")
            } else {
                preferences.setQueuePaused(true)
                queueScheduler.cancelAll()
                testBanner.value = TestBannerState(message = "Forwarding paused. Incoming SMS will still queue locally.")
            }
        }
    }

    fun testWebhook(sender: String? = null, message: String? = null) {
        viewModelScope.launch {
            val config = repository.getWebhookConfig()
            if (config == null || config.url.isBlank()) {
                testBanner.value = TestBannerState(
                    message = "Set up a webhook URL first.",
                    isError = true
                )
                return@launch
            }
            testBanner.value = TestBannerState(isTesting = true, message = "Sending test…")
            when (val result = webhookSender.sendTestPayload(config, sender, message)) {
                is WebhookDeliveryResult.Success -> {
                    testBanner.value = TestBannerState(
                        message = "Test sent · HTTP ${result.httpCode} · ${result.durationMs}ms"
                    )
                }
                is WebhookDeliveryResult.RetryableFailure -> {
                    testBanner.value = TestBannerState(
                        message = "Failed (${result.httpCode?.let { "HTTP $it" } ?: "network"}): ${result.errorMessage}",
                        isError = true
                    )
                }
                is WebhookDeliveryResult.PermanentFailure -> {
                    testBanner.value = TestBannerState(
                        message = "Failed (${result.httpCode?.let { "HTTP $it" } ?: "blocked"}): ${result.errorMessage}",
                        isError = true
                    )
                }
            }
        }
    }

    fun clearBanner() {
        testBanner.value = TestBannerState()
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
private data class Quintuple<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)
