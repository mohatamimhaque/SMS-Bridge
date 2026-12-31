package com.mohatamim.smsbridge.core.util

/**
 * Prevents leaking SMS contents, authorization tokens, webhook secrets, or raw header values
 * into ordinary diagnostic logs or exported summaries.
 */
object PrivacySanitizer {
    private val secretHeaderNames = setOf(
        "authorization",
        "proxy-authorization",
        "x-api-key",
        "api-key",
        "x-auth-token",
        "x-webhook-secret",
        "x-signature",
        "cookie",
        "set-cookie"
    )

    fun isSensitiveHeader(name: String): Boolean {
        val lower = name.trim().lowercase()
        return lower in secretHeaderNames ||
            lower.contains("secret") ||
            lower.contains("token") ||
            lower.contains("key") ||
            lower.contains("auth") ||
            lower.contains("password")
    }

    fun maskSender(sender: String, maskEnabled: Boolean): String {
        if (!maskEnabled) return sender
        if (sender.length <= 4) return "****"
        val prefix = sender.take(3)
        val suffix = sender.takeLast(2)
        return "$prefix***$suffix"
    }

    fun sanitizeError(rawError: String?): String? {
        if (rawError.isNullOrBlank()) return null
        return rawError
            .replace(Regex("(?i)(bearer\\s+)[A-Za-z0-9._~+/=-]+"), "$1[REDACTED]")
            .replace(Regex("(?i)(token|secret|key|password)=([^&\\s]+)"), "$1=[REDACTED]")
            .replace(Regex("://[^:/@\\s]+:[^@/\\s]+@"), "://[REDACTED]@")
            .take(300)
    }

    fun sanitizeUrlForLog(url: String): String {
        return url
            .replace(Regex("://[^:/@\\s]+:[^@/\\s]+@"), "://[REDACTED]@")
            .substringBefore("?")
            .take(200)
    }

    fun csvEscape(value: String): String {
        val sanitized = if (value.isNotEmpty() && value[0] in listOf('=', '+', '-', '@', '\t', '\r')) {
            "'$value"
        } else {
            value
        }
        val escaped = sanitized.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
