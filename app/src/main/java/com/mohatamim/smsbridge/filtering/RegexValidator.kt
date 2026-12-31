package com.mohatamim.smsbridge.filtering

import com.mohatamim.smsbridge.core.constants.AppConstants
import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException

sealed class RegexValidationResult {
    data object Valid : RegexValidationResult()
    data class Invalid(val reason: String) : RegexValidationResult()
    val isValid: Boolean get() = this is Valid
}

object RegexValidator {
    // Reject obvious nested-quantifier ReDoS patterns such as (a+)+, (.*)*, ([a-z]+)+
    private val nestedQuantifierPattern = Regex("\\([^)]*[+*][^)]*\\)[+*{]")

    fun validate(pattern: String): RegexValidationResult {
        if (pattern.isBlank()) {
            return RegexValidationResult.Invalid("Regex pattern cannot be empty.")
        }
        if (pattern.length > AppConstants.MAX_REGEX_LENGTH) {
            return RegexValidationResult.Invalid(
                "Regex pattern exceeds maximum length of ${AppConstants.MAX_REGEX_LENGTH} characters."
            )
        }
        if (nestedQuantifierPattern.containsMatchIn(pattern)) {
            return RegexValidationResult.Invalid(
                "Regex contains nested quantifiers that may cause excessive backtracking."
            )
        }
        return try {
            Pattern.compile(pattern)
            RegexValidationResult.Valid
        } catch (e: PatternSyntaxException) {
            RegexValidationResult.Invalid("Invalid regex syntax: ${e.description}")
        }
    }

    fun safeMatches(pattern: String, input: String, caseSensitive: Boolean): Boolean {
        val validation = validate(pattern)
        if (!validation.isValid) return false
        val boundedInput = input.take(AppConstants.MAX_TEST_INPUT_LENGTH)
        val flags = if (caseSensitive) 0 else Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE
        return runCatching {
            Pattern.compile(pattern, flags).matcher(boundedInput).find()
        }.getOrDefault(false)
    }
}
