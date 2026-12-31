package com.mohatamim.smsbridge.data.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "webhook_configs")
data class WebhookConfigEntity(
    @PrimaryKey
    val id: Int = SINGLETON_ID,
    val url: String,
    val method: String = "POST",
    @ColumnInfo(name = "timeout_seconds")
    val timeoutSeconds: Int = 15,
    @ColumnInfo(name = "headers_json")
    val headersJson: String = "{}",
    @ColumnInfo(name = "auth_enabled")
    val authEnabled: Boolean = false,
    @ColumnInfo(name = "auth_header_name")
    val authHeaderName: String = "Authorization",
    @ColumnInfo(name = "auth_header_value")
    val authHeaderValue: String = "",
    @ColumnInfo(name = "allow_private_lan")
    val allowPrivateLan: Boolean = false,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}
