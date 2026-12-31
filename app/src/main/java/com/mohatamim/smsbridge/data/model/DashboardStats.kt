package com.mohatamim.smsbridge.data.model

data class DashboardStats(
    val totalReceived: Int = 0,
    val deliveredCount: Int = 0,
    val pendingCount: Int = 0,
    val retryingCount: Int = 0,
    val sendingCount: Int = 0,
    val failedCount: Int = 0,
    val lastDeliveredAt: Long? = null,
    val lastHttpCode: Int? = null
) {
    val activeQueueCount: Int
        get() = pendingCount + retryingCount + sendingCount
}
