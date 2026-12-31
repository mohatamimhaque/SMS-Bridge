package com.mohatamim.smsbridge.ui.webhook

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import com.mohatamim.smsbridge.core.constants.AppConstants
import com.mohatamim.smsbridge.scanner.QrScannerView
import com.mohatamim.smsbridge.ui.components.BridgeCard
import com.mohatamim.smsbridge.ui.components.ConfirmActionDialog
import com.mohatamim.smsbridge.ui.components.GlassTopBar
import com.mohatamim.smsbridge.ui.components.KeyValueRow
import com.mohatamim.smsbridge.ui.components.TestWebhookDialog
import com.mohatamim.smsbridge.ui.components.bridgeChipBorder
import com.mohatamim.smsbridge.ui.components.bridgeChipColors
import com.mohatamim.smsbridge.ui.theme.LocalGlassTokens
import com.mohatamim.smsbridge.ui.theme.LocalSemanticColors
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebhookConfigScreen(
    onBack: () -> Unit,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WebhookViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val semantic = LocalSemanticColors.current
    val glass = LocalGlassTokens.current

    var showQrScanner by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showAuthSecret by remember { mutableStateOf(false) }
    var showTestDialog by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) showQrScanner = true
    }

    if (showQrScanner) {
        QrScannerView(
            onQrDetected = { raw ->
                showQrScanner = false
                viewModel.onQrScanned(raw)
            },
            onClose = { showQrScanner = false }
        )
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        GlassTopBar(
            title = "Webhook",
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("webhook_back_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = onOpenGuide,
                    modifier = Modifier.testTag("webhook_guide_button")
                ) {
                    Icon(
                        Icons.Outlined.Code,
                        contentDescription = "Webhook guide",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (state.hasSavedConfig) {
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("webhook_delete_button")
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete webhook",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    BridgeCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = state.url,
                                onValueChange = viewModel::updateUrl,
                                label = { Text("POST URL") },
                                placeholder = { Text("https://example.com/webhook") },
                                singleLine = true,
                                isError = state.validationError != null,
                                supportingText = {
                                    Text(
                                        text = state.validationError ?: "HTTPS required",
                                        color = if (state.validationError != null) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("webhook_url_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val pasted = clipboard.getText()?.text.orEmpty().trim()
                                        if (pasted.isNotEmpty()) viewModel.updateUrl(pasted)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("webhook_paste_button")
                                ) {
                                    Icon(Icons.Outlined.ContentPaste, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Paste")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.CAMERA
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (granted) showQrScanner = true
                                        else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("webhook_scan_qr_button")
                                ) {
                                    Icon(Icons.Outlined.QrCodeScanner, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Scan QR")
                                }
                            }
                        }
                    }
                }

                item {
                    BridgeCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text("Allow LAN URLs", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        text = "Private IPs & localhost",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = state.allowPrivateLan,
                                    onCheckedChange = viewModel::updateAllowPrivateLan,
                                    modifier = Modifier.testTag("webhook_allow_lan_switch")
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            HorizontalDivider(color = glass.borderSubtle)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Timeout", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = "${state.timeoutSeconds}s",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = semantic.primaryAccentText
                                )
                            }
                            Slider(
                                value = state.timeoutSeconds.toFloat(),
                                onValueChange = { viewModel.updateTimeout(it.roundToInt()) },
                                valueRange = AppConstants.MIN_TIMEOUT_SECONDS.toFloat()..AppConstants.MAX_TIMEOUT_SECONDS.toFloat(),
                                steps = 10,
                                modifier = Modifier.testTag("webhook_timeout_slider")
                            )
                        }
                    }
                }

                item {
                    BridgeCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Headers", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                TextButton(
                                    onClick = viewModel::addHeader,
                                    modifier = Modifier.testTag("webhook_add_header_button")
                                ) {
                                    Icon(Icons.Outlined.Add, null, Modifier.size(18.dp), tint = semantic.primaryAccentText)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add", color = semantic.primaryAccentText)
                                }
                            }

                            state.headers.forEach { entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = entry.key,
                                        onValueChange = { viewModel.updateHeader(entry.id, it, entry.value) },
                                        label = { Text("Name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = entry.value,
                                        onValueChange = { viewModel.updateHeader(entry.id, entry.key, it) },
                                        label = { Text("Value") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { viewModel.removeHeader(entry.id) }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remove",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = glass.borderSubtle)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Auth Header", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        text = "Hidden from logs",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = state.authEnabled,
                                    onCheckedChange = viewModel::updateAuthEnabled,
                                    modifier = Modifier.testTag("webhook_auth_switch")
                                )
                            }

                            AnimatedVisibility(visible = state.authEnabled) {
                                val selectedPreset = when {
                                    state.authHeaderName.equals("X-API-Key", ignoreCase = true) -> AuthPreset.API_KEY
                                    state.authHeaderName.equals("Authorization", ignoreCase = true) -> AuthPreset.BEARER
                                    else -> AuthPreset.CUSTOM
                                }
                                val chipColors = bridgeChipColors()

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        AuthPreset.entries.forEach { preset ->
                                            val selected = selectedPreset == preset
                                            FilterChip(
                                                selected = selected,
                                                onClick = { viewModel.applyAuthPreset(preset) },
                                                label = { Text(preset.label) },
                                                colors = chipColors,
                                                border = bridgeChipBorder(selected),
                                                modifier = Modifier.testTag("webhook_auth_preset_${preset.name.lowercase()}")
                                            )
                                        }
                                    }
                                    OutlinedTextField(
                                        value = state.authHeaderName,
                                        onValueChange = viewModel::updateAuthHeaderName,
                                        label = { Text("Header Name") },
                                        placeholder = { Text("X-API-Key") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("webhook_auth_name_input")
                                    )
                                    OutlinedTextField(
                                        value = state.authHeaderValue,
                                        onValueChange = viewModel::updateAuthHeaderValue,
                                        label = { Text("Secret Key") },
                                        placeholder = {
                                            Text(
                                                if (selectedPreset == AuthPreset.BEARER) "Bearer <secret>"
                                                else "Paste or generate key"
                                            )
                                        },
                                        singleLine = true,
                                        visualTransformation = if (showAuthSecret) {
                                            VisualTransformation.None
                                        } else {
                                            PasswordVisualTransformation()
                                        },
                                        trailingIcon = {
                                            TextButton(onClick = { showAuthSecret = !showAuthSecret }) {
                                                Text(
                                                    if (showAuthSecret) "Hide" else "Show",
                                                    color = semantic.primaryAccentText
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("webhook_auth_value_input")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = viewModel::generateAuthKey,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("webhook_generate_key_button")
                                        ) {
                                            Icon(Icons.Outlined.Key, null, Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Generate", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                clipboard.setText(
                                                    androidx.compose.ui.text.AnnotatedString(
                                                        state.authHeaderValue.removePrefix("Bearer ").trim()
                                                    )
                                                )
                                                viewModel.notifyKeyCopied()
                                            },
                                            enabled = state.authHeaderValue.isNotBlank(),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("webhook_copy_key_button")
                                        ) {
                                            Icon(Icons.Outlined.ContentCopy, null, Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Copy Key", maxLines = 1)
                                        }
                                    }
                                    Text(
                                        text = "Add this key to your server env as WEBHOOK_SECRET.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    androidx.compose.animation.AnimatedVisibility(visible = state.feedbackMessage != null) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.feedbackMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                item {
                    androidx.compose.animation.AnimatedVisibility(visible = state.qrError != null) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.ErrorOutline, null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                                Text(
                                    text = state.qrError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = viewModel::clearQrError) {
                                    Text("OK", color = MaterialTheme.colorScheme.onErrorContainer)
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (viewModel.canTestCurrentConfig()) showTestDialog = true
                            },
                            enabled = !state.isTesting,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("webhook_test_button")
                        ) {
                            if (state.isTesting) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.AutoMirrored.Outlined.Send, null, Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("Test")
                        }
                        Button(
                            onClick = viewModel::saveConfig,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("webhook_save_button")
                        ) {
                            Icon(Icons.Outlined.Save, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save")
                        }
                    }
                }

                if (state.testOutcome != null) {
                    item {
                        val outcome = state.testOutcome!!
                        val accent = if (outcome.success) semantic.delivered else semantic.failed
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = accent.copy(alpha = if (glass.isDark) 0.16f else 0.10f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (outcome.success) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = accent
                                    )
                                    Text(
                                        text = if (outcome.success) "Success" else "Failed",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = accent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                KeyValueRow("HTTP", outcome.httpCode?.toString() ?: "—", monospaceValue = true)
                                KeyValueRow("Time", "${outcome.durationMs} ms", monospaceValue = true)
                                Text(
                                    text = outcome.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }

    val pendingQr = state.pendingQrConfirmation
    if (pendingQr != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissQrConfirmation,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Use Scanned URL?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = pendingQr.url,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    KeyValueRow("Method", pendingQr.method, monospaceValue = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmQrConfig,
                    modifier = Modifier.testTag("qr_confirm_button")
                ) {
                    Text("Use URL")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissQrConfirmation,
                    modifier = Modifier.testTag("qr_cancel_button")
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteConfirm) {
        ConfirmActionDialog(
            title = "Remove Webhook?",
            message = "Queued events stay stored locally.",
            confirmLabel = "Remove",
            destructive = true,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteConfig()
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    if (showTestDialog) {
        TestWebhookDialog(
            onSendCustom = { sender, message ->
                showTestDialog = false
                viewModel.testWebhook(sender = sender, message = message)
            },
            onSendDemo = {
                showTestDialog = false
                viewModel.testWebhook()
            },
            onDismiss = { showTestDialog = false }
        )
    }
}
