package com.mohatamim.smsbridge.ui.logs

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohatamim.smsbridge.core.util.TimeFormatter
import com.mohatamim.smsbridge.data.database.DeliveryLogEntity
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

@Composable
fun LogsScreen(
    modifier: Modifier = Modifier,
    viewModel: LogsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showExportMenu by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportLogs(context, uri, asCsv = true)
    }

    val jsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportLogs(context, uri, asCsv = false)
    }

    Column(modifier = modifier.fillMaxSize()) {
        GlassTopBar(
            title = "Logs",
            actions = {
                Box {
                    IconButton(
                        onClick = { showExportMenu = true },
                        modifier = Modifier.testTag("logs_export_button")
                    ) {
                        Icon(
                            Icons.Outlined.Download,
                            contentDescription = "Export",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    DropdownMenu(
                        expanded = showExportMenu,
                        onDismissRequest = { showExportMenu = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        DropdownMenuItem(
                            text = { Text("Export CSV") },
                            onClick = {
                                showExportMenu = false
                                csvLauncher.launch("sms_bridge_logs.csv")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Export JSON") },
                            onClick = {
                                showExportMenu = false
                                jsonLauncher.launch("sms_bridge_logs.json")
                            }
                        )
                    }
                }
                IconButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier.testTag("logs_clear_all_button")
                ) {
                    Icon(
                        Icons.Outlined.DeleteSweep,
                        contentDescription = "Clear logs",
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
                    placeholder = "Search logs",
                    modifier = Modifier.testTag("logs_search_input")
                )

                Spacer(Modifier.height(10.dp))

                val chipColors = bridgeChipColors()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allSelected = state.selectedStatus == null
                    FilterChip(
                        selected = allSelected,
                        onClick = { viewModel.selectStatus(null) },
                        label = { Text("All") },
                        colors = chipColors,
                        border = bridgeChipBorder(allSelected)
                    )
                    listOf(SmsStatus.DELIVERED, SmsStatus.RETRY_WAIT, SmsStatus.FAILED).forEach { st ->
                        val selected = state.selectedStatus == st
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectStatus(st) },
                            label = { Text(st.displayName) },
                            colors = chipColors,
                            border = bridgeChipBorder(selected)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LogDateFilter.entries.forEach { df ->
                        val selected = state.selectedDateFilter == df
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.selectDateFilter(df) },
                            label = { Text(df.label) },
                            colors = chipColors,
                            border = bridgeChipBorder(selected)
                        )
                    }
                }

            AnimatedVisibility(visible = state.feedbackMessage != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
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

            Spacer(Modifier.height(6.dp))

            if (state.logs.isEmpty()) {
                EmptyStatePanel(
                    icon = Icons.Outlined.History,
                    title = "No logs yet",
                    description = "Bodies and secrets are never stored."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.logs, key = { it.id }) { log ->
                        DeliveryLogCard(
                            log = log,
                            onClick = { viewModel.openLogDetail(log) }
                        )
                    }
                }
            }
        }
    }
    }

    val selected = state.selectedLog
    if (selected != null) {
        AlertDialog(
            onDismissRequest = viewModel::closeLogDetail,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Attempt Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    KeyValueRow("ID", selected.eventId.take(18) + "…", monospaceValue = true)
                    KeyValueRow("Sender", selected.sender, monospaceValue = true)
                    KeyValueRow("Status", selected.status)
                    KeyValueRow("HTTP", selected.httpCode?.toString() ?: "—", monospaceValue = true)
                    KeyValueRow("Time", "${selected.durationMs} ms", monospaceValue = true)
                    KeyValueRow("Retry", selected.retryCount.toString(), monospaceValue = true)
                    KeyValueRow("Sent", TimeFormatter.formatDisplay(selected.requestAt))
                    if (!selected.endpointSanitized.isNullOrBlank()) {
                        KeyValueRow("Endpoint", selected.endpointSanitized, monospaceValue = true)
                    }
                    if (!selected.errorDescription.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = selected.errorDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::closeLogDetail) {
                    Text("Close", color = LocalSemanticColors.current.primaryAccentText)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.deleteLog(selected.id) }) {
                    Icon(Icons.Outlined.DeleteOutline, null, tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }
        )
    }

    if (showClearDialog) {
        ConfirmActionDialog(
            title = "Clear All Logs?",
            message = "Queued events stay intact.",
            confirmLabel = "Clear",
            destructive = true,
            onConfirm = {
                showClearDialog = false
                viewModel.clearAllLogs()
            },
            onDismiss = { showClearDialog = false }
        )
    }
}

@Composable
private fun DeliveryLogCard(
    log: DeliveryLogEntity,
    onClick: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val status = SmsStatus.fromString(log.status)

    BridgeCard(modifier = Modifier.clickable(onClick = onClick)) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = log.sender,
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
                    text = TimeFormatter.formatDisplay(log.requestAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${log.httpCode ?: "—"} · ${log.durationMs}ms",
                    style = MaterialTheme.typography.labelSmall,
                    color = when (log.httpCode) {
                        in 200..299 -> semantic.delivered
                        in 400..599 -> semantic.failed
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            if (!log.errorDescription.isNullOrBlank()) {
                Text(
                    text = log.errorDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.failed,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
