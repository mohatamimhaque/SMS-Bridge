package com.mohatamim.smsbridge.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class FilterRuleType(val label: String, val targetsSender: Boolean) {
    SENDER_EQUALS("Sender equals", true),
    SENDER_CONTAINS("Sender contains", true),
    SENDER_STARTS_WITH("Sender starts with", true),
    SENDER_ENDS_WITH("Sender ends with", true),
    MESSAGE_CONTAINS("Message contains", false),
    MESSAGE_EXCLUDES("Message excludes", false),
    REGEX("Regex match (message)", false),
    ALLOWLIST("Allowlist (sender)", true),
    BLOCKLIST("Blocklist (sender)", true);

    companion object {
        fun fromString(raw: String): FilterRuleType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MESSAGE_CONTAINS
    }
}

@Serializable
enum class FilterAction(val label: String) {
    ALLOW("Allow"),
    BLOCK("Block");

    companion object {
        fun fromString(raw: String): FilterAction =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ALLOW
    }
}

@Serializable
enum class FilterCombinator(val label: String) {
    AND("AND"),
    OR("OR");

    companion object {
        fun fromString(raw: String): FilterCombinator =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OR
    }
}

@Serializable
data class FilterCondition(
    val type: FilterRuleType,
    val pattern: String,
    val caseSensitive: Boolean = false
)
