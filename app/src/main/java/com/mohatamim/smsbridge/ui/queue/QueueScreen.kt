package com.mohatamim.smsbridge.ui.queue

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohatamim.smsbridge.core.util.TimeFormatter
import com.mohatamim.smsbridge.data.database.DeliveryLogEntity
import com.mohatamim.smsbridge.data.database.SmsEventEntity
import com.mohatamim.smsbridge.data.model.SmsStatus
import com.mohatamim.smsbridge.ui.components.BridgeCard
import com.mohatamim.smsbridge.ui.components.BridgeSearchField
import com.mohatamim.smsbridge.ui.components.ConfirmActionDialog
import com.mohatamim.smsbridge.ui.components.EmptyStatePanel
import com.mohatamim.smsbridge.ui.components.GlassTopBar
import com.mohatamim.smsbridge.ui.components.KeyValueRow
import com.mohatamim.smsbridge.ui.components.SmsStatusBadge
import com.mohatamim.smsbridge.ui.components.bridgeChipBorder
import com.mohatamim.smsbridge.ui.components.bridgeChipColors
import com.mohatamim.smsbridge.ui.theme.LocalSemanticColors
import com.mohatamim.smsbridge.ui.theme.MonoTextStyle
import com.mohatamim.smsbridge.webhook.SmsWebhookPayload
import com.mohatamim.smsbridge.webhook.WebhookJson

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueScreen(
    modifier: Modifier = Modifier,
    viewModel: QueueViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var eventToDelete by remember { mutableStateOf<SmsEventEntity?>(null) }
    var showClearDeliveredDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        GlassTopBar(
            title = if (state.queuePaused) "Queue · Paused" else "Queue",
            actions = {
                IconButton(
                    onClick = viewModel::togglePause,
                    modifier = Modifier.testTag("queue_pause_resume_button")
                ) {
                    Icon(
                        imageVector = if (state.queuePaused) Icons.Outlined.PlayCircle else Icons.Outlined.PauseCircle,
                        contentDescription = if (state.queuePaused) "Resume" else "Pause",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = viewModel::retryAllFailed,
                    modifier = Modifier.testTag("queue_retry_all_button")
                ) {
                    Icon(
                        Icons.Outlined.Refresh,
                        contentDescription = "Retry failed",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = { showClearDeliveredDialog = true },
                    modifier = Modifier.testTag("queue_clear_delivered_button")
                ) {
                    Icon(
                        Icons.Outlined.DeleteSweep,
                        contentDescription = "Clear delivered",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(12.dp))

                BridgeSearchField(
                    value = state.searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    placeholder = "Search ID or sender",
                    modifier = Modifier.testTag("queue_search_input")
                )

                Spacer(Modifier.height(10.dp))

                val chipColors = bridgeChipColors()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QueueFilterTab.entries.forEach { tab ->
                        val selected = state.selectedTab == tab
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            label = { Text(tab.label) },
                            colors = chipColors,
                            border = bridgeChipBorder(selected),
                            modifier = Modifier.testTag("queue_tab_${tab.name.lowercase()}")
                        )
                    }
                }

            AnimatedVisibility(visible = state.feedbackMessage != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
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

            Spacer(Modifier.height(8.dp))

            if (state.events.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.AutoMirrored.Outlined.ListAlt,
                    title = "Queue is empty",
                    description = if (state.searchQuery.isNotBlank() || state.selectedTab != QueueFilterTab.ALL) {
                        "Try another filter."
                    } else {
                        "New matching SMS appear here."
                    }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.events, key = { it.id }) { event ->
                        QueueEventCard(
                            event = event,
                            onClick = { viewModel.openEventDetail(event.eventId) }
                        )
                    }
                }
            }
        }
    }
    }

    val selected = state.selectedEvent
    if (selected != null) {
        ModalBottomSheet(
            onDismissRequest = viewModel::closeEventDetail,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            QueueEventDetailSheet(
                event = selected,
                logs = state.selectedEventLogs,
                onSendNow = { viewModel.sendNow(selected) },
                onRetry = { viewModel.retryEvent(selected) },
                onDelete = { eventToDelete = selected }
            )
        }
    }

    val deleting = eventToDelete
    if (deleting != null) {
        ConfirmActionDialog(
            title = "Delete #${deleting.sequenceNumber}?",
            message = "Remove this event from the queue?",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                eventToDelete = null
                viewModel.deleteEvent(deleting)
            },
            onDismiss = { eventToDelete = null }
        )
    }

    if (showClearDeliveredDialog) {
        ConfirmActionDialog(
            title = "Clear Delivered?",
            message = "Removes delivered items only.",
            confirmLabel = "Clear",
            destructive = true,
            onConfirm = {
                showClearDeliveredDialog = false
                viewModel.clearDelivered()
            },
            onDismiss = { showClearDeliveredDialog = false }
        )
    }
}

@Composable
private fun QueueEventCard(
    event: SmsEventEntity,
    onClick: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val status = SmsStatus.fromString(event.status)

    BridgeCard(
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("queue_event_card_${event.sequenceNumber}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${event.sequenceNumber} · ${event.sender}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                SmsStatusBadge(status = status)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${TimeFormatter.formatCompactTime(event.receivedAt)} · ${event.attemptCount}x",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = event.lastHttpCode?.let { "HTTP $it" } ?: "—",
                    style = MaterialTheme.typography.labelSmall,
                    color = when (event.lastHttpCode) {
                        in 200..299 -> semantic.delivered
                        in 400..599 -> semantic.failed
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            if (status == SmsStatus.RETRY_WAIT && event.nextRetryAt != null) {
                Text(
                    text = "Retry ${TimeFormatter.formatRelativeCountdown(event.nextRetryAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.pending
                )
            }
            if (!event.lastError.isNullOrBlank()) {
                Text(
                    text = event.lastError,
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.failed,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QueueEventDetailSheet(
    event: SmsEventEntity,
    logs: List<DeliveryLogEntity>,
    onSendNow: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit
) {
    val status = SmsStatus.fromString(event.status)
    val payloadPreview = remember(event) {
        WebhookJson.encodePrettyPayload(
            SmsWebhookPayload(
                eventId = event.eventId,
                sender = event.sender,
                message = event.message,
                receivedAt = TimeFormatter.toIsoUtc(event.receivedAt),
                simSlot = event.simSlot
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Event #${event.sequenceNumber}", style = MaterialTheme.typography.headlineMedium)
            SmsStatusBadge(status = status)
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                KeyValueRow("ID", event.eventId.take(18) + "…", monospaceValue = true)
                KeyValueRow("Sender", event.sender, monospaceValue = true)
                KeyValueRow("SIM", event.simSlot?.let { "SIM $it" } ?: "—")
                KeyValueRow("Received", TimeFormatter.formatDisplay(event.receivedAt))
                KeyValueRow("Attempts", event.attemptCount.toString(), monospaceValue = true)
                KeyValueRow("HTTP", event.lastHttpCode?.toString() ?: "—", monospaceValue = true)
                if (event.deliveredAt != null) {
                    KeyValueRow("Delivered", TimeFormatter.formatDisplay(event.deliveredAt))
                }
                if (event.nextRetryAt != null) {
                    KeyValueRow("Next retry", TimeFormatter.formatDisplay(event.nextRetryAt))
                }
            }
        }

        if (!event.lastError.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = event.lastError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Text("Payload", style = MaterialTheme.typography.titleSmall)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = payloadPreview,
                style = MonoTextStyle,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            )
        }

        if (logs.isNotEmpty()) {
            Text("Attempts (${logs.size})", style = MaterialTheme.typography.titleSmall)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    logs.forEachIndexed { idx, log ->
                        if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                        KeyValueRow(
                            label = "#${log.retryCount} · ${TimeFormatter.formatCompactTime(log.requestAt)}",
                            value = "${log.httpCode ?: "—"} · ${log.durationMs}ms",
                            monospaceValue = true
                        )
                        if (!log.errorDescription.isNullOrBlank()) {
                            Text(
                                text = log.errorDescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (status != SmsStatus.DELIVERED) {
                Button(
                    onClick = onSendNow,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("queue_detail_send_now_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Send")
                }
                OutlinedButton(
                    onClick = onRetry,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("queue_detail_retry_button")
                ) {
                    Icon(Icons.Outlined.Refresh, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Retry")
                }
            }
            OutlinedButton(
                onClick = onDelete,
                modifier = Modifier.height(48.dp).testTag("queue_detail_delete_button")
            ) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
