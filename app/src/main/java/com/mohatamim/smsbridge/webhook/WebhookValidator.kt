package com.mohatamim.smsbridge.webhook

import com.mohatamim.smsbridge.core.constants.AppConstants
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URI

sealed class ValidationResult {
    data object Valid : ValidationResult()
    data class Invalid(val reason: String) : ValidationResult()

    val isValid: Boolean get() = this is Valid
}

object WebhookValidator {

    private val reservedHeaders = setOf("content-length", "host", "transfer-encoding", "connection")

    fun validateUrl(
        rawUrl: String,
        allowPrivateLan: Boolean = false
    ): ValidationResult {
        val url = rawUrl.trim()
        if (url.isEmpty()) {
            return ValidationResult.Invalid("Webhook URL is required.")
        }
        if (url.length > AppConstants.MAX_WEBHOOK_URL_LENGTH) {
            return ValidationResult.Invalid("Webhook URL exceeds maximum length.")
        }
        if (url.any { it.isWhitespace() || it.code < 0x20 }) {
            return ValidationResult.Invalid("Webhook URL cannot contain spaces or control characters.")
        }

        val uri = try {
            URI(url)
        } catch (e: Exception) {
            return ValidationResult.Invalid("Invalid URL syntax.")
        }

        if (!uri.rawUserInfo.isNullOrEmpty() || url.substringAfter("://").substringBefore("/").contains("@")) {
            return ValidationResult.Invalid("Embedded credentials in webhook URL are not allowed.")
        }

        val parsed = url.toHttpUrlOrNull()
            ?: return ValidationResult.Invalid("Webhook URL must be a valid HTTP/HTTPS address.")

        if (parsed.username.isNotEmpty() || parsed.password.isNotEmpty()) {
            return ValidationResult.Invalid("Embedded credentials in webhook URL are not allowed.")
        }

        val scheme = parsed.scheme.lowercase()
        val host = parsed.host.lowercase()
        if (host.isEmpty()) {
            return ValidationResult.Invalid("Webhook host is missing.")
        }

        val isLocalOrPrivate = isLocalHostname(host) || isPrivateOrSpecialIpLiteral(host)

        if (scheme == "http") {
            if (!allowPrivateLan) {
                return ValidationResult.Invalid(
                    "HTTPS is required for webhook endpoints. Enable the opt-in LAN toggle for local HTTP testing."
                )
            }
            if (!isLocalOrPrivate) {
                return ValidationResult.Invalid(
                    "HTTP is only permitted for local or private LAN addresses. Use HTTPS for remote endpoints."
                )
            }
        } else if (scheme != "https") {
            return ValidationResult.Invalid("Only HTTPS endpoints (or opt-in local HTTP) are supported.")
        }

        if (isLocalOrPrivate && !allowPrivateLan) {
            return ValidationResult.Invalid(
                "Private, loopback, or local network endpoints are blocked by default. Enable the opt-in LAN toggle to allow them."
            )
        }

        return ValidationResult.Valid
    }

    /**
     * Checks resolved DNS addresses prior to connecting when private/LAN endpoints are blocked.
     */
    fun validateResolvedAddresses(
        host: String,
        addresses: List<InetAddress>,
        allowPrivateLan: Boolean
    ): ValidationResult {
        if (allowPrivateLan) return ValidationResult.Valid
        if (isLocalHostname(host.lowercase())) {
            return ValidationResult.Invalid("Localhost endpoints are blocked by default.")
        }
        val unsafe = addresses.firstOrNull { isPrivateOrSpecialAddress(it) }
        if (unsafe != null) {
            return ValidationResult.Invalid(
                "Endpoint resolves to a private or reserved network address (${unsafe.hostAddress})."
            )
        }
        return ValidationResult.Valid
    }

    fun validateHeaders(headers: Map<String, String>): ValidationResult {
        if (headers.size > AppConstants.MAX_HEADERS_COUNT) {
            return ValidationResult.Invalid("Maximum of ${AppConstants.MAX_HEADERS_COUNT} custom headers allowed.")
        }
        for ((rawName, rawValue) in headers) {
            val name = rawName.trim()
            if (name.isEmpty()) {
                return ValidationResult.Invalid("Header name cannot be empty.")
            }
            if (name.length > AppConstants.MAX_HEADER_NAME_LENGTH) {
                return ValidationResult.Invalid("Header name '$name' is too long.")
            }
            if (name.lowercase() in reservedHeaders) {
                return ValidationResult.Invalid("Header '$name' is managed automatically and cannot be overridden.")
            }
            if (!name.matches(Regex("^[!#$%&'*+\\-.^_`|~0-9A-Za-z]+$"))) {
                return ValidationResult.Invalid("Header name '$name' contains invalid characters.")
            }
            if (rawValue.length > AppConstants.MAX_HEADER_VALUE_LENGTH) {
                return ValidationResult.Invalid("Value for header '$name' is too long.")
            }
            if (rawValue.any { it == '\r' || it == '\n' || it == '\u0000' }) {
                return ValidationResult.Invalid("Header '$name' contains illegal newline characters.")
            }
        }
        return ValidationResult.Valid
    }

    fun validateTimeoutSeconds(seconds: Int): ValidationResult {
        return if (seconds in AppConstants.MIN_TIMEOUT_SECONDS..AppConstants.MAX_TIMEOUT_SECONDS) {
            ValidationResult.Valid
        } else {
            ValidationResult.Invalid(
                "Timeout must be between ${AppConstants.MIN_TIMEOUT_SECONDS} and ${AppConstants.MAX_TIMEOUT_SECONDS} seconds."
            )
        }
    }

    fun isLocalHostname(host: String): Boolean {
        val h = host.trim().lowercase().trimEnd('.')
        return h == "localhost" ||
            h.endsWith(".localhost") ||
            h.endsWith(".local") ||
            h.endsWith(".internal") ||
            h == "ip6-localhost" ||
            h == "ip6-loopback"
    }

    fun isPrivateOrSpecialIpLiteral(host: String): Boolean {
        val cleaned = host.trim().removePrefix("[").removeSuffix("]")
        val looksLikeIpv4 = cleaned.matches(Regex("^\\d{1,3}(\\.\\d{1,3}){3}$"))
        val looksLikeIpv6 = cleaned.contains(":")
        if (!looksLikeIpv4 && !looksLikeIpv6) return false
        return runCatching {
            val address = InetAddress.getByName(cleaned)
            isPrivateOrSpecialAddress(address)
        }.getOrDefault(false)
    }

    fun isPrivateOrSpecialAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) {
            return true
        }
        val bytes = address.address
        return when (address) {
            is Inet4Address -> {
                val b0 = bytes[0].toInt() and 0xFF
                val b1 = bytes[1].toInt() and 0xFF
                // 0.0.0.0/8, 10.0.0.0/8, 100.64.0.0/10 (CGNAT), 127.0.0.0/8,
                // 169.254.0.0/16 (link-local), 172.16.0.0/12, 192.168.0.0/16
                b0 == 0 ||
                    b0 == 10 ||
                    (b0 == 100 && b1 in 64..127) ||
                    b0 == 127 ||
                    (b0 == 169 && b1 == 254) ||
                    (b0 == 172 && b1 in 16..31) ||
                    (b0 == 192 && b1 == 168) ||
                    (b0 == 198 && b1 in 18..19)
            }
            is Inet6Address -> {
                val b0 = bytes[0].toInt() and 0xFF
                // Unique Local Addresses fc00::/7
                (b0 and 0xFE) == 0xFC
            }
            else -> false
        }
    }
}
