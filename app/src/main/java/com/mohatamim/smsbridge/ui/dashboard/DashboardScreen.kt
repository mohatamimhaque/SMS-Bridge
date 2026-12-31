package com.mohatamim.smsbridge.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Webhook
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.example.R
import com.mohatamim.smsbridge.core.util.TimeFormatter
import com.mohatamim.smsbridge.ui.components.BridgeCard
import com.mohatamim.smsbridge.ui.components.GlassTopBar
import com.mohatamim.smsbridge.ui.components.KeyValueRow
import com.mohatamim.smsbridge.ui.components.StatusBadge
import com.mohatamim.smsbridge.ui.components.TestWebhookDialog
import com.mohatamim.smsbridge.ui.theme.LocalGlassTokens
import com.mohatamim.smsbridge.ui.theme.LocalSemanticColors

@Composable
fun DashboardScreen(
    onOpenQueue: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenWebhookConfig: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val semantic = LocalSemanticColors.current
    val glass = LocalGlassTokens.current
    var showTestDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshPermissions()
    }

    val monitoringLabel: String
    val monitoringColor: Color
    when {
        !state.hasTelephonyFeature -> {
            monitoringLabel = "No SIM"
            monitoringColor = semantic.muted
        }
        !state.hasSmsPermission -> {
            monitoringLabel = "No permission"
            monitoringColor = semantic.failed
        }
        !state.settings.smsConsentGranted -> {
            monitoringLabel = "No consent"
            monitoringColor = semantic.pending
        }
        !state.settings.forwardingEnabled -> {
            monitoringLabel = "Off"
            monitoringColor = semantic.muted
        }
        state.settings.queuePaused -> {
            monitoringLabel = "Paused"
            monitoringColor = semantic.pending
        }
        state.isForegroundServiceActive -> {
            monitoringLabel = "Live · FGS"
            monitoringColor = semantic.delivered
        }
        else -> {
            monitoringLabel = "Live"
            monitoringColor = semantic.delivered
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        GlassTopBar(
            title = "SMS Bridge",
            leading = {
                Image(
                    painter = painterResource(id = R.drawable.sms_bridge_icon_fg_1798353121983),
                    contentDescription = null,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            },
            actions = {
                Box(modifier = Modifier.padding(end = 12.dp)) {
                    StatusBadge(label = monitoringLabel, color = monitoringColor)
                }
            }
        )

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
                androidx.compose.animation.AnimatedVisibility(visible = state.bannerMessage != null) {
                    val isError = state.bannerIsError
                    val accent = if (isError) semantic.failed else semantic.delivered
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = accent.copy(alpha = if (glass.isDark) 0.16f else 0.10f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (state.isTestingWebhook) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = semantic.primaryAccentText
                                )
                            } else {
                                Icon(
                                    imageVector = if (isError) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = state.bannerMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = viewModel::clearBanner) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Dismiss",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (!state.hasSmsPermission || !state.settings.smsConsentGranted || state.webhookConfig == null) {
                item {
                    val accent = if (state.webhookConfig == null) semantic.primaryAccentText else semantic.pending
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = accent.copy(alpha = if (glass.isDark) 0.16f else 0.10f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.34f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (state.webhookConfig == null) onOpenWebhookConfig() else onOpenSettings()
                            }
                            .testTag("dashboard_setup_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = accent
                            )
                            Text(
                                text = when {
                                    !state.hasTelephonyFeature -> "No SIM hardware detected"
                                    !state.hasSmsPermission -> "Grant SMS permission in Settings"
                                    !state.settings.smsConsentGranted -> "Enable forwarding consent in Settings"
                                    else -> "Set up webhook URL to start"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Compact 2x2 Metrics Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            label = "Received",
                            value = state.stats.totalReceived.toString(),
                            icon = Icons.Outlined.Sms,
                            accent = semantic.primaryAccentText,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            label = "Delivered",
                            value = state.stats.deliveredCount.toString(),
                            icon = Icons.Outlined.CheckCircle,
                            accent = semantic.delivered,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            label = "Pending",
                            value = state.stats.activeQueueCount.toString(),
                            icon = Icons.Outlined.Schedule,
                            accent = semantic.pending,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            label = "Failed",
                            value = state.stats.failedCount.toString(),
                            icon = Icons.Outlined.ErrorOutline,
                            accent = semantic.failed,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Status & Last Delivery combined into one clean card
            item {
                BridgeCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (state.networkStatus.isConnected) Icons.Outlined.Wifi else Icons.Outlined.CloudOff,
                                    contentDescription = null,
                                    tint = if (state.networkStatus.isConnected) semantic.delivered else semantic.failed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = state.networkStatus.transportLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = state.stats.lastHttpCode?.let { "HTTP $it" } ?: "—",
                                style = MaterialTheme.typography.labelSmall,
                                color = when (state.stats.lastHttpCode) {
                                    in 200..299 -> semantic.delivered
                                    in 400..599 -> semantic.failed
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        HorizontalDivider(color = glass.borderSubtle)
                        Spacer(Modifier.height(4.dp))
                        KeyValueRow(
                            label = "Endpoint",
                            value = state.webhookConfig?.url?.takeIf { it.isNotBlank() } ?: "Not set",
                            monospaceValue = state.webhookConfig != null
                        )
                        KeyValueRow(
                            label = "Last sent",
                            value = TimeFormatter.formatDisplay(state.stats.lastDeliveredAt),
                            monospaceValue = state.stats.lastDeliveredAt != null
                        )
                    }
                }
            }

            if (state.activeEvent != null) {
                item {
                    val active = state.activeEvent!!
                    BridgeCard {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(semantic.sending.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (state.queueRuntime.isProcessing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = semantic.sending
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = semantic.pending,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (state.queueRuntime.isProcessing) "Sending #${active.sequenceNumber}" else "Queued #${active.sequenceNumber}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = active.sender,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Primary Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            if (state.webhookConfig?.url.isNullOrBlank()) {
                                viewModel.testWebhook()
                            } else {
                                showTestDialog = true
                            }
                        },
                        enabled = !state.isTestingWebhook,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dashboard_test_webhook_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = viewModel::toggleForwardingPause,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dashboard_pause_resume_button")
                    ) {
                        Icon(
                            imageVector = if (state.settings.queuePaused) Icons.Outlined.PlayCircle else Icons.Outlined.PauseCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (state.settings.queuePaused) "Resume" else "Pause", maxLines = 1)
                    }
                }
            }

            // Quick Links
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickNavTile(
                        label = "Queue",
                        icon = Icons.AutoMirrored.Outlined.ListAlt,
                        onClick = onOpenQueue,
                        testTag = "dashboard_open_queue_button",
                        modifier = Modifier.weight(1f)
                    )
                    QuickNavTile(
                        label = "Inbox",
                        icon = Icons.Outlined.Sms,
                        onClick = onOpenInbox,
                        testTag = "dashboard_open_inbox_button",
                        modifier = Modifier.weight(1f)
                    )
                    QuickNavTile(
                        label = "Webhook",
                        icon = Icons.Outlined.Webhook,
                        onClick = onOpenWebhookConfig,
                        testTag = "dashboard_open_webhook_button",
                        modifier = Modifier.weight(1f)
                    )
                    QuickNavTile(
                        label = "Logs",
                        icon = Icons.Outlined.History,
                        onClick = onOpenLogs,
                        testTag = "dashboard_open_logs_button",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(6.dp)) }
        }
    }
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

@Composable
private fun StatCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    BridgeCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun QuickNavTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    BridgeCard(
        modifier = modifier
            .height(74.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(semantic.primaryAccentText.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = semantic.primaryAccentText,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}
