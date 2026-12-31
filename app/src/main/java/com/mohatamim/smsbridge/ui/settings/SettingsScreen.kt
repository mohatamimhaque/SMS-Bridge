package com.mohatamim.smsbridge.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Webhook
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.mohatamim.smsbridge.core.constants.AppConstants
import com.mohatamim.smsbridge.data.model.ThemeMode
import com.mohatamim.smsbridge.ui.components.BridgeCard
import com.mohatamim.smsbridge.ui.components.ConfirmActionDialog
import com.mohatamim.smsbridge.ui.components.GlassTopBar
import com.mohatamim.smsbridge.ui.components.StatusBadge
import com.mohatamim.smsbridge.ui.components.bridgeChipBorder
import com.mohatamim.smsbridge.ui.components.bridgeChipColors
import com.mohatamim.smsbridge.ui.theme.LocalGlassTokens
import com.mohatamim.smsbridge.ui.theme.LocalSemanticColors
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    onOpenWebhookConfig: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenFilters: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val semantic = LocalSemanticColors.current
    val glass = LocalGlassTokens.current
    var showClearAllDialog by remember { mutableStateOf(false) }
    var showRevokeConsentDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { viewModel.refreshPermissions() }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { viewModel.refreshPermissions() }

    LaunchedEffect(Unit) { viewModel.refreshPermissions() }

    Column(modifier = modifier.fillMaxSize()) {
        GlassTopBar(title = "Settings")

        Box(
            modifier = Modifier.fillMaxSize(),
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
                androidx.compose.animation.AnimatedVisibility(visible = state.feedbackMessage != null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.feedbackMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = viewModel::clearFeedback) {
                                Text("OK", color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }
            }

            item { SettingsGroupLabel("Webhook & Filters") }
            item {
                BridgeCard {
                    Column {
                        SettingsNavRow(
                            icon = Icons.Outlined.Webhook,
                            title = "Webhook",
                            subtitle = state.webhookConfig?.url ?: "Not configured",
                            onClick = onOpenWebhookConfig,
                            testTag = "settings_webhook_row"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = glass.borderSubtle)
                        SettingsNavRow(
                            icon = Icons.Outlined.Code,
                            title = "Webhook Guide",
                            subtitle = "Payload & receiver code",
                            onClick = onOpenGuide,
                            testTag = "settings_guide_row"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = glass.borderSubtle)
                        SettingsNavRow(
                            icon = Icons.Outlined.Sms,
                            title = "Previous SMS",
                            subtitle = "Pick past messages & send",
                            onClick = onOpenInbox,
                            testTag = "settings_inbox_row"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = glass.borderSubtle)
                        SettingsNavRow(
                            icon = Icons.Outlined.FilterAlt,
                            title = "Filters",
                            subtitle = "${state.ruleCount} rules",
                            onClick = onOpenFilters,
                            testTag = "settings_filters_row"
                        )
                    }
                }
            }

            item { SettingsGroupLabel("Monitoring") }
            item {
                BridgeCard {
                    Column {
                        SettingsSwitchRow(
                            title = "SMS Forwarding",
                            subtitle = if (state.settings.forwardingEnabled) "On" else "Off",
                            checked = state.settings.forwardingEnabled,
                            onCheckedChange = viewModel::setForwardingEnabled,
                            testTag = "settings_forwarding_switch"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = glass.borderSubtle)
                        SettingsSwitchRow(
                            title = "Forwarding Consent",
                            subtitle = if (state.settings.smsConsentGranted) "Granted" else "Required",
                            checked = state.settings.smsConsentGranted,
                            onCheckedChange = { checked ->
                                if (!checked) showRevokeConsentDialog = true
                                else viewModel.setSmsConsent(true)
                            },
                            testTag = "settings_consent_switch"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = glass.borderSubtle)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!state.hasSmsPermission && state.hasTelephonyFeature) {
                                        smsPermissionLauncher.launch(Manifest.permission.RECEIVE_SMS)
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("SMS Permission", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = when {
                                        !state.hasTelephonyFeature -> "No SIM hardware"
                                        state.hasSmsPermission -> "Incoming SMS only"
                                        else -> "Tap to allow"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(
                                label = when {
                                    !state.hasTelephonyFeature -> "N/A"
                                    state.hasSmsPermission -> "Granted"
                                    else -> "Missing"
                                },
                                color = when {
                                    !state.hasTelephonyFeature -> semantic.muted
                                    state.hasSmsPermission -> semantic.delivered
                                    else -> semantic.failed
                                }
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = glass.borderSubtle)
                        SettingsSwitchRow(
                            title = "Foreground Service",
                            subtitle = "Persistent status notification",
                            checked = state.settings.foregroundServiceEnabled,
                            onCheckedChange = { checked ->
                                if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !state.hasNotificationPermission) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                viewModel.setForegroundServiceEnabled(checked)
                            },
                            testTag = "settings_fgs_switch"
                        )
                    }
                }
            }

            item { SettingsGroupLabel("Queue & Retry") }
            item {
                BridgeCard {
                    Column {
                        SettingsSwitchRow(
                            title = "Pause Queue",
                            subtitle = "Store locally without sending",
                            checked = state.settings.queuePaused,
                            onCheckedChange = viewModel::setQueuePaused,
                            testTag = "settings_pause_queue_switch"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = glass.borderSubtle)
                        SettingsSwitchRow(
                            title = "Auto Retry",
                            subtitle = "Exponential backoff up to 15 min",
                            checked = state.settings.autoRetryEnabled,
                            onCheckedChange = viewModel::setAutoRetryEnabled,
                            testTag = "settings_auto_retry_switch"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = glass.borderSubtle)
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Retry interval", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = "${state.settings.baseRetrySeconds}s",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = semantic.primaryAccentText
                                )
                            }
                            Slider(
                                value = state.settings.baseRetrySeconds.toFloat(),
                                onValueChange = { viewModel.setBaseRetrySeconds(it.roundToInt()) },
                                valueRange = 5f..60f,
                                steps = 10
                            )
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = glass.borderSubtle)
                        SettingsNavRow(
                            icon = Icons.Outlined.History,
                            title = "Clear Delivered",
                            subtitle = "Remove completed queue items",
                            onClick = viewModel::clearDeliveredQueue,
                            testTag = "settings_clear_delivered_row"
                        )
                    }
                }
            }

            item { SettingsGroupLabel("Appearance") }
            item {
                BridgeCard {
                    Column {
                        SettingsSwitchRow(
                            title = "Material You",
                            subtitle = "Use wallpaper colors (Android 12+)",
                            checked = state.settings.dynamicColorEnabled,
                            onCheckedChange = viewModel::setDynamicColorEnabled,
                            testTag = "settings_dynamic_color_switch"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = glass.borderSubtle)
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Palette, null, tint = semantic.primaryAccentText, modifier = Modifier.size(18.dp))
                                Text("Theme", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                            val chipColors = bridgeChipColors()
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ThemeMode.entries.forEach { mode ->
                                    val selected = state.settings.themeMode == mode
                                    FilterChip(
                                        selected = selected,
                                        onClick = { viewModel.setThemeMode(mode) },
                                        label = { Text(mode.label) },
                                        colors = chipColors,
                                        border = bridgeChipBorder(selected),
                                        modifier = Modifier.testTag("settings_theme_${mode.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { SettingsGroupLabel("Privacy & Data") }
            item {
                BridgeCard {
                    Column {
                        SettingsSwitchRow(
                            title = "Mask Senders",
                            subtitle = "Hide digits in logs",
                            checked = state.settings.maskSendersInLogs,
                            onCheckedChange = viewModel::setMaskSendersInLogs,
                            testTag = "settings_mask_senders_switch"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = glass.borderSubtle)
                        SettingsNavRow(
                            icon = Icons.Outlined.History,
                            title = "Export Logs",
                            subtitle = "CSV or JSON",
                            onClick = onOpenLogs,
                            testTag = "settings_logs_row"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = glass.borderSubtle)
                        SettingsNavRow(
                            icon = Icons.Outlined.PrivacyTip,
                            title = "Privacy Info",
                            subtitle = "Limits & handling",
                            onClick = { showPrivacyDialog = true },
                            testTag = "settings_privacy_row"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = glass.borderSubtle)
                        SettingsNavRow(
                            icon = Icons.Outlined.DeleteForever,
                            title = "Clear All Data",
                            subtitle = "Reset queue, logs, rules & URL",
                            onClick = { showClearAllDialog = true },
                            testTag = "settings_clear_all_row"
                        )
                    }
                }
            }

            item { SettingsGroupLabel("App") }
            item {
                BridgeCard {
                    Column {
                        SettingsNavRow(
                            icon = Icons.Outlined.Info,
                            title = "About",
                            subtitle = "v${BuildConfig.VERSION_NAME} · ${AppConstants.DEVELOPER_NAME}",
                            onClick = onOpenAbout,
                            testTag = "settings_about_row"
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = glass.borderSubtle)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Security, null, tint = semantic.primaryAccentText, modifier = Modifier.size(20.dp))
                            Text(
                                text = AppConstants.COPYRIGHT,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
    }

    if (showRevokeConsentDialog) {
        ConfirmActionDialog(
            title = "Revoke Consent?",
            message = "Stops forwarding immediately. Queued items stay local.",
            confirmLabel = "Revoke",
            destructive = true,
            onConfirm = {
                showRevokeConsentDialog = false
                viewModel.setSmsConsent(false)
            },
            onDismiss = { showRevokeConsentDialog = false }
        )
    }

    if (showClearAllDialog) {
        ConfirmActionDialog(
            title = "Clear All Data?",
            message = "Deletes queue, logs, rules, and webhook settings.",
            confirmLabel = "Clear",
            destructive = true,
            onConfirm = {
                showClearAllDialog = false
                viewModel.clearAllData()
            },
            onDismiss = { showClearAllDialog = false }
        )
    }

    if (showPrivacyDialog) {
        ConfirmActionDialog(
            title = "Privacy & Limits",
            message = "• Incoming SIM SMS only\n" +
                "• Logs omit bodies & auth headers\n" +
                "• Deduplicate using event_id\n" +
                "• Battery rules may delay background work",
            confirmLabel = "OK",
            onConfirm = { showPrivacyDialog = false },
            onDismiss = { showPrivacyDialog = false }
        )
    }
}

@Composable
private fun SettingsGroupLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        ),
        color = LocalSemanticColors.current.primaryAccentText,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val accent = LocalSemanticColors.current.primaryAccentText
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
