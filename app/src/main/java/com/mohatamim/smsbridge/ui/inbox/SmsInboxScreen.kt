package com.mohatamim.smsbridge.ui.inbox

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohatamim.smsbridge.core.util.TimeFormatter
import com.mohatamim.smsbridge.data.inbox.DeviceSmsMessage
import com.mohatamim.smsbridge.ui.components.BridgeCard
import com.mohatamim.smsbridge.ui.components.BridgeSearchField
import com.mohatamim.smsbridge.ui.components.EmptyStatePanel
import com.mohatamim.smsbridge.ui.components.GlassTopBar
import com.mohatamim.smsbridge.ui.components.StatusBadge
import com.mohatamim.smsbridge.ui.theme.LocalGlassTokens
import com.mohatamim.smsbridge.ui.theme.LocalSemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsInboxScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SmsInboxViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val semantic = LocalSemanticColors.current
    val glass = LocalGlassTokens.current
    val activeSenderGroup = state.selectedSenderGroup

    BackHandler(enabled = activeSenderGroup != null || state.isSelectionMode) {
        if (activeSenderGroup != null) {
            viewModel.closeSender()
        } else {
            viewModel.exitSelectionMode()
        }
    }

    val readSmsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissionAndLoad()
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (state.isSelectionMode) {
            GlassTopBar(
                title = "${state.selectedCount} selected",
                subtitle = activeSenderGroup?.sender,
                navigationIcon = {
                    IconButton(
                        onClick = viewModel::exitSelectionMode,
                        modifier = Modifier.testTag("inbox_cancel_selection_button")
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Cancel selection")
                    }
                },
                actions = {
                    TextButton(
                        onClick = viewModel::toggleSelectAllVisible,
                        enabled = state.visibleSelectableMessageIds.isNotEmpty(),
                        modifier = Modifier.testTag("inbox_select_all_button")
                    ) {
                        Text(
                            text = if (state.allVisibleSelected) "None" else "All",
                            color = semantic.primaryAccentText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            )
        } else {
            GlassTopBar(
                title = activeSenderGroup?.sender ?: "Previous SMS",
                subtitle = activeSenderGroup?.let {
                    "${it.count} ${if (it.count == 1) "message" else "messages"}"
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (activeSenderGroup != null) viewModel.closeSender() else onBack()
                        },
                        modifier = Modifier.testTag("inbox_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (state.hasReadSmsPermission && state.hasTelephonyFeature) {
                        if (state.allMessages.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.enterSelectionMode() },
                                modifier = Modifier.testTag("inbox_select_mode_button")
                            ) {
                                Icon(
                                    Icons.Outlined.Checklist,
                                    contentDescription = "Select multiple"
                                )
                            }
                        }
                        IconButton(
                            onClick = viewModel::loadMessages,
                            modifier = Modifier.testTag("inbox_refresh_button")
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
                        }
                    }
                }
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            when {
                !state.hasTelephonyFeature -> {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Sms,
                        title = "No SIM hardware",
                        description = "SMS inbox is unavailable on this device."
                    )
                }
                !state.hasReadSmsPermission -> {
                    EmptyStatePanel(
                        icon = Icons.Outlined.Sms,
                        title = "Access Previous SMS",
                        description = "Allow Read SMS to browse past messages grouped by sender.",
                        action = {
                            Button(
                                onClick = { readSmsLauncher.launch(Manifest.permission.READ_SMS) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("inbox_allow_permission_button")
                            ) {
                                Text("Allow Access")
                            }
                        }
                    )
                }
                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                            .let { base ->
                                if (state.isSelectionMode) base.imePadding()
                                else base.navigationBarsPadding().imePadding()
                            }
                            .padding(horizontal = 16.dp)
                    ) {
                        Spacer(Modifier.height(12.dp))
                        BridgeSearchField(
                            value = state.searchQuery,
                            onValueChange = viewModel::updateSearchQuery,
                            placeholder = if (activeSenderGroup != null) "Search messages" else "Search sender or message",
                            modifier = Modifier.testTag("inbox_search_input")
                        )

                        AnimatedVisibility(visible = state.feedbackMessage != null) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (state.feedbackIsError) {
                                    MaterialTheme.colorScheme.errorContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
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
                                        color = if (state.feedbackIsError) {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = viewModel::clearFeedback) {
                                        Text(
                                            text = "OK",
                                            color = if (state.feedbackIsError) {
                                                MaterialTheme.colorScheme.onErrorContainer
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        if (state.isLoading) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = semantic.primaryAccentText)
                            }
                        } else if (activeSenderGroup != null) {
                            val messages = state.visibleSenderMessages
                            if (messages.isEmpty()) {
                                EmptyStatePanel(
                                    icon = Icons.Outlined.Sms,
                                    title = "No messages",
                                    description = "Try another search."
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(messages, key = { it.id }) { msg ->
                                        val isSelected = msg.id in state.selectedMessageIds
                                        SenderMessageCard(
                                            message = msg,
                                            sendState = state.sendStates[msg.id],
                                            selectionMode = state.isSelectionMode,
                                            isSelected = isSelected,
                                            onClick = {
                                                if (state.isSelectionMode) {
                                                    viewModel.toggleMessageSelection(msg.id)
                                                } else {
                                                    viewModel.openMessage(msg)
                                                }
                                            },
                                            onLongClick = {
                                                viewModel.enterSelectionMode(msg.id)
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            val groups = state.senderGroups
                            if (groups.isEmpty()) {
                                EmptyStatePanel(
                                    icon = Icons.Outlined.Sms,
                                    title = "No messages",
                                    description = if (state.searchQuery.isNotBlank()) "Try another search." else "Your SMS inbox is empty."
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(groups, key = { it.key }) { group ->
                                        val selectedInGroup = group.messages.count { it.id in state.selectedMessageIds }
                                        SenderGroupCard(
                                            group = group,
                                            selectionMode = state.isSelectionMode,
                                            selectedInGroup = selectedInGroup,
                                            onClick = {
                                                if (state.isSelectionMode) {
                                                    viewModel.toggleSenderGroupSelection(group)
                                                } else {
                                                    viewModel.openSender(group.key)
                                                }
                                            },
                                            onLongClick = {
                                                viewModel.toggleSenderGroupSelection(group)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = state.isSelectionMode,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            Surface(
                color = glass.navSurface,
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 1.dp, color = glass.borderSubtle)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${state.selectedCount} ${if (state.selectedCount == 1) "message" else "messages"}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Added to queue · sent one by one",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Button(
                            onClick = viewModel::enqueueSelected,
                            enabled = state.selectedCount > 0 && !state.isBatchQueueing,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("inbox_send_selected_button")
                        ) {
                            if (state.isBatchQueueing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(
                                    Icons.AutoMirrored.Outlined.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (state.selectedCount > 0) "Send (${state.selectedCount})" else "Send",
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    val selected = state.selectedMessage
    if (selected != null) {
        ModalBottomSheet(
            onDismissRequest = viewModel::closeMessage,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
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
                    Text(
                        text = selected.sender,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = TimeFormatter.formatDisplay(selected.receivedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = selected.body.ifBlank { "(Empty message)" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.addToQueue(selected) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("inbox_detail_queue_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ListAlt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Queue")
                    }
                    Button(
                        onClick = { viewModel.sendNow(selected) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("inbox_detail_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Send, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Send Now")
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionIndicator(
    isSelected: Boolean,
    isPartial: Boolean = false
) {
    val accent = MaterialTheme.colorScheme.primary
    val borderColor = MaterialTheme.colorScheme.outline

    Box(
        modifier = Modifier.size(24.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            isSelected -> Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Selected",
                tint = accent,
                modifier = Modifier.size(24.dp)
            )
            isPartial -> Icon(
                imageVector = Icons.Outlined.RemoveCircleOutline,
                contentDescription = "Partially selected",
                tint = accent,
                modifier = Modifier.size(24.dp)
            )
            else -> Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .border(width = 2.dp, color = borderColor, shape = CircleShape)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SenderGroupCard(
    group: SenderGroup,
    selectionMode: Boolean,
    selectedInGroup: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val glass = LocalGlassTokens.current
    val allSelected = group.count > 0 && selectedInGroup == group.count
    val partialSelected = selectedInGroup in 1 until group.count
    val isHighlighted = selectedInGroup > 0
    val avatarLabel = group.sender.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "#"
    val highlightColor = if (isHighlighted) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (glass.isDark) 0.14f else 0.08f)
    } else {
        Color.Transparent
    }
    val highlightBorder = if (isHighlighted) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    } else {
        Color.Transparent
    }

    BridgeCard(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .border(
                width = if (isHighlighted) 1.5.dp else 0.dp,
                color = highlightBorder,
                shape = MaterialTheme.shapes.medium
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("inbox_sender_group_${group.key}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(highlightColor)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectionMode) {
                SelectionIndicator(isSelected = allSelected, isPartial = partialSelected)
            } else {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = avatarLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = group.sender,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = TimeFormatter.formatCompactTime(group.latestMessage.receivedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = group.latestMessage.body.ifBlank { "(Empty message)" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    StatusBadge(
                        label = if (selectedInGroup > 0) "$selectedInGroup/${group.count}" else group.count.toString(),
                        color = semantic.primaryAccentText,
                        showDot = false
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SenderMessageCard(
    message: DeviceSmsMessage,
    sendState: InboxSendState?,
    selectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val glass = LocalGlassTokens.current
    val highlightColor = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (glass.isDark) 0.14f else 0.08f)
    } else {
        Color.Transparent
    }
    val highlightBorder = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    } else {
        Color.Transparent
    }

    BridgeCard(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .border(
                width = if (isSelected) 1.5.dp else 0.dp,
                color = highlightBorder,
                shape = MaterialTheme.shapes.medium
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("inbox_message_${message.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(highlightColor)
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectionMode) {
                Box(modifier = Modifier.padding(top = 2.dp)) {
                    SelectionIndicator(isSelected = isSelected)
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = TimeFormatter.formatDisplay(message.receivedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    when (sendState) {
                        InboxSendState.SENDING -> StatusBadge("Sending", semantic.sending)
                        InboxSendState.SENT -> StatusBadge("Sent", semantic.delivered)
                        InboxSendState.QUEUED -> StatusBadge("Queued", semantic.pending)
                        InboxSendState.FAILED -> StatusBadge("Failed", semantic.failed)
                        null -> Unit
                    }
                }
                Text(
                    text = message.body.ifBlank { "(Empty message)" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
