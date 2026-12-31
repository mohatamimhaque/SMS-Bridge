package com.mohatamim.smsbridge.filtering

import com.mohatamim.smsbridge.data.model.FilterCondition
import com.mohatamim.smsbridge.data.model.FilterRuleType

object FilterEvaluator {

    fun evaluateCondition(
        condition: FilterCondition,
        sender: String,
        message: String
    ): Boolean {
        val pattern = condition.pattern.trim()
        if (pattern.isEmpty()) return false
        val ignoreCase = !condition.caseSensitive

        return when (condition.type) {
            FilterRuleType.SENDER_EQUALS -> sender.trim().equals(pattern, ignoreCase = ignoreCase)
            FilterRuleType.SENDER_CONTAINS -> sender.contains(pattern, ignoreCase = ignoreCase)
            FilterRuleType.SENDER_STARTS_WITH -> sender.trim().startsWith(pattern, ignoreCase = ignoreCase)
            FilterRuleType.SENDER_ENDS_WITH -> sender.trim().endsWith(pattern, ignoreCase = ignoreCase)
            FilterRuleType.MESSAGE_CONTAINS -> message.contains(pattern, ignoreCase = ignoreCase)
            FilterRuleType.MESSAGE_EXCLUDES -> !message.contains(pattern, ignoreCase = ignoreCase)
            FilterRuleType.REGEX -> RegexValidator.safeMatches(pattern, message, condition.caseSensitive)
            FilterRuleType.ALLOWLIST -> matchesSenderList(pattern, sender, ignoreCase)
            FilterRuleType.BLOCKLIST -> matchesSenderList(pattern, sender, ignoreCase)
        }
    }

    private fun matchesSenderList(rawList: String, sender: String, ignoreCase: Boolean): Boolean {
        val normalizedSender = sender.trim()
        val entries = rawList.split(',', ';', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return entries.any { entry ->
            normalizedSender.equals(entry, ignoreCase = ignoreCase) ||
                normalizedSender.contains(entry, ignoreCase = ignoreCase)
        }
    }
}
