package com.mohatamim.smsbridge.ui.filters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohatamim.smsbridge.data.database.FilterRuleEntity
import com.mohatamim.smsbridge.data.model.FilterAction
import com.mohatamim.smsbridge.data.model.FilterCombinator
import com.mohatamim.smsbridge.data.model.FilterCondition
import com.mohatamim.smsbridge.data.model.FilterRuleType
import com.mohatamim.smsbridge.data.repository.SmsBridgeRepository
import com.mohatamim.smsbridge.filtering.FilterDecision
import com.mohatamim.smsbridge.filtering.FilterEngine
import com.mohatamim.smsbridge.filtering.FilterRuleCodec
import com.mohatamim.smsbridge.filtering.RegexValidationResult
import com.mohatamim.smsbridge.filtering.RegexValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EditableCondition(
    val id: Long,
    val type: FilterRuleType = FilterRuleType.MESSAGE_CONTAINS,
    val pattern: String = "",
    val caseSensitive: Boolean = false
)

data class RuleEditorState(
    val editingRuleId: Long? = null,
    val name: String = "",
    val priority: Int = 100,
    val combinator: FilterCombinator = FilterCombinator.AND,
    val action: FilterAction = FilterAction.ALLOW,
    val conditions: List<EditableCondition> = listOf(EditableCondition(id = 1L)),
    val error: String? = null
)

data class FiltersUiState(
    val rules: List<FilterRuleEntity> = emptyList(),
    val editor: RuleEditorState? = null,
    val testSender: String = "",
    val testMessage: String = "",
    val testResult: FilterDecision? = null,
    val feedbackMessage: String? = null
)

@HiltViewModel
class FiltersViewModel @Inject constructor(
    private val repository: SmsBridgeRepository,
    private val filterEngine: FilterEngine
) : ViewModel() {

    private var nextCondId = 2L
    private val editorState = MutableStateFlow<RuleEditorState?>(null)
    private val testSender = MutableStateFlow("")
    private val testMessage = MutableStateFlow("")
    private val testResult = MutableStateFlow<FilterDecision?>(null)
    private val feedback = MutableStateFlow<String?>(null)

    val uiState: StateFlow<FiltersUiState> = combine(
        repository.allFilterRules,
        editorState,
        testSender,
        testMessage,
        combine(testResult, feedback) { r, f -> r to f }
    ) { rules, editor, sender, message, tail ->
        FiltersUiState(
            rules = rules,
            editor = editor,
            testSender = sender,
            testMessage = message,
            testResult = tail.first,
            feedbackMessage = tail.second
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FiltersUiState()
    )

    fun openNewRule() {
        editorState.value = RuleEditorState(
            conditions = listOf(EditableCondition(id = nextCondId++))
        )
    }

    fun openEditRule(rule: FilterRuleEntity) {
        val decoded = FilterRuleCodec.decodeConditions(rule.conditionsJson)
        val editable = if (decoded.isEmpty()) {
            listOf(EditableCondition(id = nextCondId++))
        } else {
            decoded.map {
                EditableCondition(
                    id = nextCondId++,
                    type = it.type,
                    pattern = it.pattern,
                    caseSensitive = it.caseSensitive
                )
            }
        }
        editorState.value = RuleEditorState(
            editingRuleId = rule.id,
            name = rule.name,
            priority = rule.priority,
            combinator = FilterCombinator.fromString(rule.combinator),
            action = FilterAction.fromString(rule.action),
            conditions = editable
        )
    }

    fun closeEditor() {
        editorState.value = null
    }

    fun updateEditorName(name: String) {
        editorState.update { it?.copy(name = name, error = null) }
    }

    fun updateEditorPriority(priority: Int) {
        editorState.update { it?.copy(priority = priority.coerceIn(1, 999), error = null) }
    }

    fun updateEditorCombinator(combinator: FilterCombinator) {
        editorState.update { it?.copy(combinator = combinator) }
    }

    fun updateEditorAction(action: FilterAction) {
        editorState.update { it?.copy(action = action) }
    }

    fun addCondition() {
        editorState.update { state ->
            state?.copy(conditions = state.conditions + EditableCondition(id = nextCondId++))
        }
    }

    fun updateCondition(id: Long, type: FilterRuleType, pattern: String, caseSensitive: Boolean) {
        editorState.update { state ->
            state?.copy(
                conditions = state.conditions.map {
                    if (it.id == id) it.copy(type = type, pattern = pattern, caseSensitive = caseSensitive) else it
                },
                error = null
            )
        }
    }

    fun removeCondition(id: Long) {
        editorState.update { state ->
            if (state == null || state.conditions.size <= 1) state
            else state.copy(conditions = state.conditions.filterNot { it.id == id })
        }
    }

    fun saveEditorRule() {
        val current = editorState.value ?: return
        if (current.name.isBlank()) {
            editorState.value = current.copy(error = "Rule name is required.")
            return
        }
        if (current.conditions.isEmpty()) {
            editorState.value = current.copy(error = "Add at least one condition.")
            return
        }
        for (cond in current.conditions) {
            if (cond.pattern.isBlank()) {
                editorState.value = current.copy(error = "Every condition must have a pattern.")
                return
            }
            if (cond.type == FilterRuleType.REGEX) {
                val regexCheck = RegexValidator.validate(cond.pattern)
                if (regexCheck is RegexValidationResult.Invalid) {
                    editorState.value = current.copy(error = regexCheck.reason)
                    return
                }
            }
        }

        val entity = FilterRuleEntity(
            id = current.editingRuleId ?: 0L,
            name = current.name.trim(),
            enabled = true,
            priority = current.priority,
            combinator = current.combinator.name,
            action = current.action.name,
            conditionsJson = FilterRuleCodec.encodeConditions(
                current.conditions.map {
                    FilterCondition(type = it.type, pattern = it.pattern.trim(), caseSensitive = it.caseSensitive)
                }
            ),
            updatedAt = System.currentTimeMillis()
        )

        viewModelScope.launch {
            repository.saveFilterRule(entity)
            editorState.value = null
            feedback.value = "Filter rule '${entity.name}' saved."
        }
    }

    fun toggleRuleEnabled(rule: FilterRuleEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.setFilterRuleEnabled(rule.id, enabled)
        }
    }

    fun deleteRule(id: Long) {
        viewModelScope.launch {
            repository.deleteFilterRule(id)
            feedback.value = "Filter rule deleted."
        }
    }

    fun updateTestSender(sender: String) {
        testSender.value = sender
    }

    fun updateTestMessage(message: String) {
        testMessage.value = message
    }

    fun runRuleTest() {
        val currentRules = uiState.value.rules
        testResult.value = filterEngine.evaluate(
            rules = currentRules,
            sender = testSender.value,
            message = testMessage.value
        )
    }

    fun clearFeedback() {
        feedback.value = null
    }
}
