package com.mohatamim.smsbridge.filtering

import com.mohatamim.smsbridge.data.database.FilterRuleEntity
import com.mohatamim.smsbridge.data.model.FilterAction
import com.mohatamim.smsbridge.data.model.FilterCombinator
import com.mohatamim.smsbridge.data.model.FilterCondition
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

data class FilterDecision(
    val allowed: Boolean,
    val matchedRuleId: Long? = null,
    val matchedRuleName: String? = null,
    val reason: String
)

object FilterRuleCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encodeConditions(conditions: List<FilterCondition>): String =
        json.encodeToString(conditions)

    fun decodeConditions(rawJson: String): List<FilterCondition> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<FilterCondition>>(rawJson)
        }.getOrDefault(emptyList())
    }
}

@Singleton
class FilterEngine @Inject constructor() {

    /**
     * Evaluates enabled rules ordered by priority (lowest number = highest priority).
     *
     * Semantics:
     * - If no enabled rules exist, all eligible incoming SMS messages are allowed.
     * - Rules are evaluated in ascending priority order; the first matching rule decides.
     * - If enabled rules include ALLOW rules but none match, default to BLOCK (allowlist mode).
     * - If only BLOCK rules are enabled and none match, default to ALLOW (blocklist mode).
     */
    fun evaluate(
        rules: List<FilterRuleEntity>,
        sender: String,
        message: String
    ): FilterDecision {
        val enabled = rules.filter { it.enabled }.sortedWith(compareBy({ it.priority }, { it.id }))
        if (enabled.isEmpty()) {
            return FilterDecision(
                allowed = true,
                reason = "No active filtering rules. Message allowed."
            )
        }

        var hasEnabledAllowRule = false

        for (rule in enabled) {
            val action = FilterAction.fromString(rule.action)
            if (action == FilterAction.ALLOW) hasEnabledAllowRule = true

            val conditions = FilterRuleCodec.decodeConditions(rule.conditionsJson)
            if (conditions.isEmpty()) continue

            val combinator = FilterCombinator.fromString(rule.combinator)
            val matched = when (combinator) {
                FilterCombinator.AND -> conditions.all { FilterEvaluator.evaluateCondition(it, sender, message) }
                FilterCombinator.OR -> conditions.any { FilterEvaluator.evaluateCondition(it, sender, message) }
            }

            if (matched) {
                val allowed = action == FilterAction.ALLOW
                return FilterDecision(
                    allowed = allowed,
                    matchedRuleId = rule.id,
                    matchedRuleName = rule.name,
                    reason = "Matched ${action.label.lowercase()} rule '${rule.name}' (${combinator.label})."
                )
            }
        }

        return if (hasEnabledAllowRule) {
            FilterDecision(
                allowed = false,
                reason = "Did not match any active allow rule."
            )
        } else {
            FilterDecision(
                allowed = true,
                reason = "Did not match any active block rule. Message allowed."
            )
        }
    }
}
