package com.mohatamim.smsbridge.queue

import com.mohatamim.smsbridge.core.constants.AppConstants
import kotlin.math.min

/**
 * Exponential backoff policy for retryable webhook failures:
 * - Attempt 1: 5s
 * - Attempt 2: 15s
 * - Attempt 3: 30s
 * - Attempt 4: 1m (60s)
 * - Attempt 5: 2m (120s)
 * - Attempt 6+: doubles up to 15m cap (900s)
 *
 * When a server supplies a valid Retry-After header, that value takes precedence (capped at 15m).
 * When the user configures a different base retry interval, steps scale proportionally.
 */
object RetryPolicy {
    private val defaultScheduleSeconds = listOf(5L, 15L, 30L, 60L, 120L, 240L, 480L, 900L)

    fun computeDelayMs(
        attemptCount: Int,
        baseRetrySeconds: Int = AppConstants.DEFAULT_BASE_RETRY_SECONDS,
        retryAfterMs: Long? = null
    ): Long {
        if (retryAfterMs != null && retryAfterMs >= 0L) {
            return min(retryAfterMs, AppConstants.MAX_RETRY_DELAY_MS)
        }

        val safeAttempt = attemptCount.coerceAtLeast(1)
        val scale = (baseRetrySeconds.coerceIn(5, 300)).toDouble() /
            AppConstants.DEFAULT_BASE_RETRY_SECONDS.toDouble()

        val baseDelaySeconds = if (safeAttempt <= defaultScheduleSeconds.size) {
            defaultScheduleSeconds[safeAttempt - 1]
        } else {
            AppConstants.MAX_RETRY_DELAY_MS / 1000L
        }

        val scaledMs = (baseDelaySeconds * 1000.0 * scale).toLong()
        return min(scaledMs, AppConstants.MAX_RETRY_DELAY_MS).coerceAtLeast(1_000L)
    }

    fun nextRetryTimestamp(
        attemptCount: Int,
        baseRetrySeconds: Int = AppConstants.DEFAULT_BASE_RETRY_SECONDS,
        retryAfterMs: Long? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        return nowMillis + computeDelayMs(attemptCount, baseRetrySeconds, retryAfterMs)
    }
}
