package com.mohatamim.smsbridge.ui.webhook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohatamim.smsbridge.core.constants.AppConstants
import com.mohatamim.smsbridge.data.database.WebhookConfigEntity
import com.mohatamim.smsbridge.data.repository.SmsBridgeRepository
import com.mohatamim.smsbridge.scanner.ParsedQrWebhook
import com.mohatamim.smsbridge.scanner.QrConfigParser
import com.mohatamim.smsbridge.scanner.QrParseResult
import com.mohatamim.smsbridge.webhook.ValidationResult
import com.mohatamim.smsbridge.webhook.WebhookDeliveryResult
import com.mohatamim.smsbridge.webhook.WebhookJson
import com.mohatamim.smsbridge.webhook.WebhookSender
import com.mohatamim.smsbridge.webhook.WebhookValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.security.SecureRandom
import java.util.Base64
import javax.inject.Inject

enum class AuthPreset(val label: String, val headerName: String) {
    API_KEY("API Key", "X-API-Key"),
    BEARER("Bearer", "Authorization"),
    CUSTOM("Custom", "")
}

data class HeaderEntry(
    val id: Long,
    val key: String = "",
    val value: String = ""
)

data class WebhookTestOutcome(
    val success: Boolean,
    val httpCode: Int?,
    val durationMs: Long,
    val message: String
)

data class WebhookUiState(
    val url: String = "",
    val timeoutSeconds: Int = AppConstants.DEFAULT_TIMEOUT_SECONDS,
    val allowPrivateLan: Boolean = false,
    val headers: List<HeaderEntry> = emptyList(),
    val authEnabled: Boolean = false,
    val authHeaderName: String = "Authorization",
    val authHeaderValue: String = "",
    val hasSavedConfig: Boolean = false,
    val validationError: String? = null,
    val feedbackMessage: String? = null,
    val isTesting: Boolean = false,
    val testOutcome: WebhookTestOutcome? = null,
    val pendingQrConfirmation: ParsedQrWebhook? = null,
    val qrError: String? = null
)

@HiltViewModel
class WebhookViewModel @Inject constructor(
    private val repository: SmsBridgeRepository,
    private val webhookSender: WebhookSender
) : ViewModel() {

    private var nextHeaderId = 1L
    private val _uiState = MutableStateFlow(WebhookUiState())
    val uiState: StateFlow<WebhookUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = repository.webhookConfig.first()
            if (saved != null) {
                val decodedHeaders = WebhookJson.decodeHeaders(saved.headersJson)
                    .entries
                    .map { HeaderEntry(id = nextHeaderId++, key = it.key, value = it.value) }
                _uiState.update {
                    it.copy(
                        url = saved.url,
                        timeoutSeconds = saved.timeoutSeconds,
                        allowPrivateLan = saved.allowPrivateLan,
                        headers = decodedHeaders,
                        authEnabled = saved.authEnabled,
                        authHeaderName = saved.authHeaderName.ifBlank { "Authorization" },
                        authHeaderValue = saved.authHeaderValue,
                        hasSavedConfig = true
                    )
                }
            }
        }
    }

    fun updateUrl(value: String) {
        _uiState.update { it.copy(url = value, validationError = null, feedbackMessage = null) }
    }

    fun updateTimeout(seconds: Int) {
        _uiState.update {
            it.copy(
                timeoutSeconds = seconds.coerceIn(AppConstants.MIN_TIMEOUT_SECONDS, AppConstants.MAX_TIMEOUT_SECONDS),
                validationError = null
            )
        }
    }

    fun updateAllowPrivateLan(enabled: Boolean) {
        _uiState.update { it.copy(allowPrivateLan = enabled, validationError = null) }
    }

    fun updateAuthEnabled(enabled: Boolean) {
        _uiState.update { it.copy(authEnabled = enabled) }
    }

    fun updateAuthHeaderName(name: String) {
        _uiState.update { it.copy(authHeaderName = name, validationError = null) }
    }

    fun updateAuthHeaderValue(value: String) {
        _uiState.update { it.copy(authHeaderValue = value, validationError = null) }
    }

    fun applyAuthPreset(preset: AuthPreset) {
        _uiState.update { state ->
            when (preset) {
                AuthPreset.API_KEY -> state.copy(
                    authHeaderName = "X-API-Key",
                    authHeaderValue = state.authHeaderValue.removePrefix("Bearer ").trim(),
                    validationError = null
                )
                AuthPreset.BEARER -> {
                    val raw = state.authHeaderValue.removePrefix("Bearer ").trim()
                    state.copy(
                        authHeaderName = "Authorization",
                        authHeaderValue = if (raw.isEmpty()) "" else "Bearer $raw",
                        validationError = null
                    )
                }
                AuthPreset.CUSTOM -> state.copy(validationError = null)
            }
        }
    }

    fun generateAuthKey() {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        val token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
        _uiState.update { state ->
            val isBearer = state.authHeaderName.equals("Authorization", ignoreCase = true)
            state.copy(
                authEnabled = true,
                authHeaderName = state.authHeaderName.ifBlank { "X-API-Key" },
                authHeaderValue = if (isBearer) "Bearer $token" else token,
                validationError = null,
                feedbackMessage = "New secure key generated. Tap Save to apply."
            )
        }
    }

    fun notifyKeyCopied() {
        _uiState.update { it.copy(feedbackMessage = "Auth key copied to clipboard.") }
    }

    fun addHeader() {
        _uiState.update { state ->
            if (state.headers.size >= AppConstants.MAX_HEADERS_COUNT) {
                state.copy(validationError = "Maximum of ${AppConstants.MAX_HEADERS_COUNT} custom headers allowed.")
            } else {
                state.copy(headers = state.headers + HeaderEntry(id = nextHeaderId++))
            }
        }
    }

    fun updateHeader(id: Long, key: String, value: String) {
        _uiState.update { state ->
            state.copy(
                headers = state.headers.map { if (it.id == id) it.copy(key = key, value = value) else it },
                validationError = null
            )
        }
    }

    fun removeHeader(id: Long) {
        _uiState.update { state ->
            state.copy(headers = state.headers.filterNot { it.id == id })
        }
    }

    fun onQrScanned(rawContent: String) {
        val state = _uiState.value
        when (val result = QrConfigParser.parse(rawContent, allowPrivateLan = state.allowPrivateLan)) {
            is QrParseResult.Success -> {
                _uiState.update { it.copy(pendingQrConfirmation = result.config, qrError = null) }
            }
            is QrParseResult.Error -> {
                _uiState.update { it.copy(qrError = result.reason, pendingQrConfirmation = null) }
            }
        }
    }

    fun confirmQrConfig() {
        val pending = _uiState.value.pendingQrConfirmation ?: return
        _uiState.update {
            it.copy(
                url = pending.url,
                pendingQrConfirmation = null,
                qrError = null,
                validationError = null,
                feedbackMessage = "QR URL loaded into form. Tap Save to apply."
            )
        }
    }

    fun dismissQrConfirmation() {
        _uiState.update { it.copy(pendingQrConfirmation = null) }
    }

    fun clearQrError() {
        _uiState.update { it.copy(qrError = null) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    private fun buildValidatedConfig(): WebhookConfigEntity? {
        val state = _uiState.value
        val urlResult = WebhookValidator.validateUrl(state.url, state.allowPrivateLan)
        if (urlResult is ValidationResult.Invalid) {
            _uiState.update { it.copy(validationError = urlResult.reason) }
            return null
        }

        val timeoutResult = WebhookValidator.validateTimeoutSeconds(state.timeoutSeconds)
        if (timeoutResult is ValidationResult.Invalid) {
            _uiState.update { it.copy(validationError = timeoutResult.reason) }
            return null
        }

        val headerMap = state.headers
            .filter { it.key.isNotBlank() || it.value.isNotBlank() }
            .associate { it.key.trim() to it.value.trim() }
        val headersResult = WebhookValidator.validateHeaders(headerMap)
        if (headersResult is ValidationResult.Invalid) {
            _uiState.update { it.copy(validationError = headersResult.reason) }
            return null
        }

        if (state.authEnabled) {
            val authMap = mapOf(state.authHeaderName.trim() to state.authHeaderValue.trim())
            val authCheck = WebhookValidator.validateHeaders(authMap)
            if (authCheck is ValidationResult.Invalid || state.authHeaderValue.isBlank()) {
                _uiState.update {
                    it.copy(
                        validationError = if (state.authHeaderValue.isBlank()) {
                            "Provide an authentication header value or disable optional authentication."
                        } else {
                            (authCheck as ValidationResult.Invalid).reason
                        }
                    )
                }
                return null
            }
        }

        return WebhookConfigEntity(
            id = WebhookConfigEntity.SINGLETON_ID,
            url = state.url.trim(),
            method = "POST",
            timeoutSeconds = state.timeoutSeconds,
            headersJson = WebhookJson.encodeHeaders(headerMap),
            authEnabled = state.authEnabled,
            authHeaderName = state.authHeaderName.trim().ifBlank { "Authorization" },
            authHeaderValue = state.authHeaderValue.trim(),
            allowPrivateLan = state.allowPrivateLan,
            updatedAt = System.currentTimeMillis()
        )
    }

    fun saveConfig() {
        val config = buildValidatedConfig() ?: return
        viewModelScope.launch {
            repository.saveWebhookConfig(config)
            _uiState.update {
                it.copy(
                    hasSavedConfig = true,
                    validationError = null,
                    feedbackMessage = "Webhook configuration saved."
                )
            }
        }
    }

    fun deleteConfig() {
        viewModelScope.launch {
            repository.deleteWebhookConfig()
            _uiState.update {
                WebhookUiState(feedbackMessage = "Webhook configuration removed.")
            }
        }
    }

    fun canTestCurrentConfig(): Boolean = buildValidatedConfig() != null

    fun testWebhook(sender: String? = null, message: String? = null) {
        val config = buildValidatedConfig() ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isTesting = true, testOutcome = null, validationError = null) }
            val isCustom = !sender.isNullOrBlank() || !message.isNullOrBlank()
            val outcome = when (val result = webhookSender.sendTestPayload(config, sender, message)) {
                is WebhookDeliveryResult.Success -> WebhookTestOutcome(
                    success = true,
                    httpCode = result.httpCode,
                    durationMs = result.durationMs,
                    message = if (isCustom) "Custom test event accepted." else "Demo test event accepted."
                )
                is WebhookDeliveryResult.RetryableFailure -> WebhookTestOutcome(
                    success = false,
                    httpCode = result.httpCode,
                    durationMs = result.durationMs,
                    message = result.errorMessage
                )
                is WebhookDeliveryResult.PermanentFailure -> WebhookTestOutcome(
                    success = false,
                    httpCode = result.httpCode,
                    durationMs = result.durationMs,
                    message = result.errorMessage
                )
            }
            _uiState.update { it.copy(isTesting = false, testOutcome = outcome) }
        }
    }
}
