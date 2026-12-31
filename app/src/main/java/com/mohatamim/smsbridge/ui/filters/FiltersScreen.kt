package com.mohatamim.smsbridge.ui.filters

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import com.mohatamim.smsbridge.data.database.FilterRuleEntity
import com.mohatamim.smsbridge.data.model.FilterAction
import com.mohatamim.smsbridge.data.model.FilterCombinator
import com.mohatamim.smsbridge.data.model.FilterRuleType
import com.mohatamim.smsbridge.filtering.FilterRuleCodec
import com.mohatamim.smsbridge.ui.components.BridgeCard
import com.mohatamim.smsbridge.ui.components.ConfirmActionDialog
import com.mohatamim.smsbridge.ui.components.EmptyStatePanel
import com.mohatamim.smsbridge.ui.components.GlassTopBar
import com.mohatamim.smsbridge.ui.components.SectionHeader
import com.mohatamim.smsbridge.ui.components.StatusBadge
import com.mohatamim.smsbridge.ui.components.bridgeChipBorder
import com.mohatamim.smsbridge.ui.components.bridgeChipColors
import com.mohatamim.smsbridge.ui.theme.LocalGlassTokens
import com.mohatamim.smsbridge.ui.theme.LocalSemanticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FiltersScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FiltersViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val semantic = LocalSemanticColors.current
    val glass = LocalGlassTokens.current
    var pendingDeleteId by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            GlassTopBar(
                title = "Filters",
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("filters_back_button")) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = viewModel::openNewRule,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("filters_add_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add rule")
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    BridgeCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Test Rules", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            OutlinedTextField(
                                value = state.testSender,
                                onValueChange = viewModel::updateTestSender,
                                label = { Text("Sender") },
                                placeholder = { Text("+15551234567") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("filter_test_sender_input")
                            )
                            OutlinedTextField(
                                value = state.testMessage,
                                onValueChange = viewModel::updateTestMessage,
                                label = { Text("Message") },
                                placeholder = { Text("OTP 123456") },
                                minLines = 2,
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth().testTag("filter_test_message_input")
                            )
                            Button(
                                onClick = viewModel::runRuleTest,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("filter_run_test_button")
                            ) {
                                Icon(Icons.Outlined.PlayArrow, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Test")
                            }

                            AnimatedVisibility(visible = state.testResult != null) {
                                val res = state.testResult
                                if (res != null) {
                                    val accent = if (res.allowed) semantic.delivered else semantic.failed
                                    Surface(
                                        color = accent.copy(alpha = if (glass.isDark) 0.16f else 0.10f),
                                        shape = MaterialTheme.shapes.small,
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (res.allowed) Icons.Outlined.CheckCircle else Icons.Outlined.RemoveCircleOutline,
                                                contentDescription = null,
                                                tint = accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = if (res.allowed) "Allowed" else "Blocked",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = accent
                                                )
                                                Text(
                                                    text = res.reason,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeader(
                        title = "Rules (${state.rules.size})",
                        subtitle = "Empty = allow all"
                    )
                }

                if (state.rules.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Outlined.FilterAlt,
                            title = "No rules",
                            description = "Tap + to add an allow or block rule."
                        )
                    }
                } else {
                    items(state.rules, key = { it.id }) { rule ->
                        FilterRuleCard(
                            rule = rule,
                            onToggle = { enabled -> viewModel.toggleRuleEnabled(rule, enabled) },
                            onEdit = { viewModel.openEditRule(rule) },
                            onDelete = { pendingDeleteId = rule.id }
                        )
                    }
                }
            }
        }
    }

    val editor = state.editor
    if (editor != null) {
        RuleEditorDialog(
            state = editor,
            onNameChange = viewModel::updateEditorName,
            onPriorityChange = viewModel::updateEditorPriority,
            onCombinatorChange = viewModel::updateEditorCombinator,
            onActionChange = viewModel::updateEditorAction,
            onAddCondition = viewModel::addCondition,
            onUpdateCondition = viewModel::updateCondition,
            onRemoveCondition = viewModel::removeCondition,
            onSave = viewModel::saveEditorRule,
            onDismiss = viewModel::closeEditor
        )
    }

    val deleteId = pendingDeleteId
    if (deleteId != null) {
        ConfirmActionDialog(
            title = "Delete Rule?",
            message = "This rule will be removed immediately.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                pendingDeleteId = null
                viewModel.deleteRule(deleteId)
            },
            onDismiss = { pendingDeleteId = null }
        )
    }
}

@Composable
private fun FilterRuleCard(
    rule: FilterRuleEntity,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val action = FilterAction.fromString(rule.action)
    val conditions = remember(rule.conditionsJson) { FilterRuleCodec.decodeConditions(rule.conditionsJson) }

    BridgeCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = rule.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusBadge(
                            label = action.label,
                            color = if (action == FilterAction.ALLOW) semantic.delivered else semantic.failed
                        )
                        StatusBadge(
                            label = "P${rule.priority} · ${rule.combinator}",
                            color = semantic.primaryAccentText,
                            showDot = false
                        )
                    }
                }
                Switch(
                    checked = rule.enabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("filter_rule_switch_${rule.id}")
                )
            }

            conditions.forEach { cond ->
                Text(
                    text = "${cond.type.label}: \"${cond.pattern}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onEdit, modifier = Modifier.testTag("filter_rule_edit_${rule.id}")) {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = "Edit",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("filter_rule_delete_${rule.id}")) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RuleEditorDialog(
    state: RuleEditorState,
    onNameChange: (String) -> Unit,
    onPriorityChange: (Int) -> Unit,
    onCombinatorChange: (FilterCombinator) -> Unit,
    onActionChange: (FilterAction) -> Unit,
    onAddCondition: () -> Unit,
    onUpdateCondition: (Long, FilterRuleType, String, Boolean) -> Unit,
    onRemoveCondition: (Long) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val chipColors = bridgeChipColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text(if (state.editingRuleId == null) "New Rule" else "Edit Rule") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("rule_editor_name_input")
                )

                OutlinedTextField(
                    value = state.priority.toString(),
                    onValueChange = { raw -> raw.toIntOrNull()?.let(onPriorityChange) },
                    label = { Text("Priority") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Action", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterAction.entries.forEach { act ->
                        FilterChip(
                            selected = state.action == act,
                            onClick = { onActionChange(act) },
                            label = { Text(act.label) },
                            colors = chipColors
                        )
                    }
                }

                Text("Logic", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterCombinator.entries.forEach { comb ->
                        FilterChip(
                            selected = state.combinator == comb,
                            onClick = { onCombinatorChange(comb) },
                            label = { Text(comb.label) },
                            colors = chipColors
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Conditions", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    TextButton(onClick = onAddCondition) {
                        Icon(Icons.Outlined.Add, null, Modifier.size(16.dp), tint = semantic.primaryAccentText)
                        Text("Add", color = semantic.primaryAccentText)
                    }
                }

                state.conditions.forEach { cond ->
                    var menuExpanded by remember(cond.id) { mutableStateOf(false) }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box {
                                    OutlinedButton(onClick = { menuExpanded = true }) {
                                        Text(cond.type.label, maxLines = 1)
                                    }
                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false },
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        FilterRuleType.entries.forEach { type ->
                                            DropdownMenuItem(
                                                text = { Text(type.label) },
                                                onClick = {
                                                    menuExpanded = false
                                                    onUpdateCondition(cond.id, type, cond.pattern, cond.caseSensitive)
                                                }
                                            )
                                        }
                                    }
                                }
                                if (state.conditions.size > 1) {
                                    IconButton(onClick = { onRemoveCondition(cond.id) }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remove",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = cond.pattern,
                                onValueChange = { onUpdateCondition(cond.id, cond.type, it, cond.caseSensitive) },
                                label = {
                                    Text(
                                        if (cond.type == FilterRuleType.ALLOWLIST || cond.type == FilterRuleType.BLOCKLIST) {
                                            "Senders (comma-separated)"
                                        } else {
                                            "Pattern"
                                        }
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("rule_condition_pattern_input")
                            )
                            FilterChip(
                                selected = cond.caseSensitive,
                                onClick = {
                                    onUpdateCondition(cond.id, cond.type, cond.pattern, !cond.caseSensitive)
                                },
                                label = { Text("Case sensitive") },
                                colors = chipColors
                            )
                        }
                    }
                }

                if (state.error != null) {
                    Text(
                        text = state.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onSave, modifier = Modifier.testTag("rule_editor_save_button")) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
