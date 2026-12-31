package com.mohatamim.smsbridge.core.security

import java.security.MessageDigest

object HashUtil {
    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        return buildString(bytes.size * 2) {
            bytes.forEach { b ->
                val hex = (b.toInt() and 0xFF).toString(16).padStart(2, '0')
                append(hex)
            }
        }
    }

    /**
     * Generates a deterministic deduplication key for incoming SMS events using sender,
     * message body, and a 5-second timestamp bucket so duplicate broadcasts do not enqueue twice.
     */
    fun smsDedupHash(sender: String, message: String, receivedAtMillis: Long, simSlot: Int?): String {
        val bucket = receivedAtMillis / 5_000L
        val normalizedSender = sender.trim()
        val normalizedMessage = message.trim()
        return sha256Hex("$normalizedSender|$normalizedMessage|$bucket|${simSlot ?: -1}")
    }
}
