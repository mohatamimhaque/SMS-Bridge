package com.mohatamim.smsbridge.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class SmsStatus {
    PENDING,
    SENDING,
    RETRY_WAIT,
    DELIVERED,
    FAILED,
    CANCELLED;

    val displayName: String
        get() = when (this) {
            PENDING -> "Pending"
            SENDING -> "Sending"
            RETRY_WAIT -> "Retrying"
            DELIVERED -> "Delivered"
            FAILED -> "Failed"
            CANCELLED -> "Cancelled"
        }

    companion object {
        fun fromString(raw: String): SmsStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromString(raw: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}
