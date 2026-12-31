package com.mohatamim.smsbridge.core.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeFormatter {
    private val isoUtcFormatter: DateTimeFormatter = DateTimeFormatter.ISO_INSTANT
    private val displayDateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm:ss", Locale.getDefault())
    private val compactTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm:ss", Locale.getDefault())
    private val exportDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.getDefault())

    fun toIsoUtc(epochMillis: Long): String {
        return isoUtcFormatter.format(Instant.ofEpochMilli(epochMillis))
    }

    fun formatDisplay(epochMillis: Long?): String {
        if (epochMillis == null || epochMillis <= 0L) return "Never"
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(displayDateTimeFormatter)
    }

    fun formatCompactTime(epochMillis: Long?): String {
        if (epochMillis == null || epochMillis <= 0L) return "—"
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(compactTimeFormatter)
    }

    fun formatDateKey(epochMillis: Long): String {
        return Instant.ofEpochMilli(epochMillis)
            .atZone(ZoneId.systemDefault())
            .format(exportDateFormatter)
    }

    fun formatRelativeCountdown(targetEpochMillis: Long?, nowMillis: Long = System.currentTimeMillis()): String {
        if (targetEpochMillis == null || targetEpochMillis <= 0L) return "—"
        val diffMs = targetEpochMillis - nowMillis
        if (diffMs <= 0L) return "Due now"
        val totalSeconds = (diffMs + 999) / 1000
        return when {
            totalSeconds < 60 -> "in ${totalSeconds}s"
            totalSeconds < 3600 -> "in ${totalSeconds / 60}m ${totalSeconds % 60}s"
            else -> "in ${totalSeconds / 3600}h ${(totalSeconds % 3600) / 60}m"
        }
    }
}
