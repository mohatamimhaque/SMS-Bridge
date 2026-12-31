package com.mohatamim.smsbridge.data.inbox

import android.content.Context
import android.provider.Telephony
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class DeviceSmsMessage(
    val id: Long,
    val sender: String,
    val body: String,
    val receivedAt: Long,
    val simSlot: Int? = null
)

sealed interface SmsInboxLoadResult {
    data class Success(val messages: List<DeviceSmsMessage>) : SmsInboxLoadResult
    data object PermissionDenied : SmsInboxLoadResult
    data class Error(val message: String) : SmsInboxLoadResult
}

@Singleton
class SmsInboxReader @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun loadRecentMessages(limit: Int = DEFAULT_LIMIT): SmsInboxLoadResult =
        withContext(Dispatchers.IO) {
            try {
                val results = mutableListOf<DeviceSmsMessage>()
                val projection = arrayOf(
                    Telephony.Sms._ID,
                    Telephony.Sms.ADDRESS,
                    Telephony.Sms.BODY,
                    Telephony.Sms.DATE
                )
                context.contentResolver.query(
                    Telephony.Sms.Inbox.CONTENT_URI,
                    projection,
                    null,
                    null,
                    "${Telephony.Sms.DATE} DESC"
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndexOrThrow(Telephony.Sms._ID)
                    val addrIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                    val bodyIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                    val dateIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                    val subIdx = cursor.getColumnIndex("sub_id")

                    while (cursor.moveToNext() && results.size < limit) {
                        val id = cursor.getLong(idIdx)
                        val sender = cursor.getString(addrIdx).orEmpty().ifBlank { "Unknown" }
                        val body = cursor.getString(bodyIdx).orEmpty()
                        val date = cursor.getLong(dateIdx)
                        val subId = if (subIdx >= 0 && !cursor.isNull(subIdx)) {
                            cursor.getInt(subIdx).takeIf { it >= 0 }
                        } else {
                            null
                        }
                        results.add(
                            DeviceSmsMessage(
                                id = id,
                                sender = sender,
                                body = body,
                                receivedAt = date,
                                simSlot = subId
                            )
                        )
                    }
                }
                SmsInboxLoadResult.Success(results)
            } catch (_: SecurityException) {
                SmsInboxLoadResult.PermissionDenied
            } catch (e: Exception) {
                SmsInboxLoadResult.Error(e.message ?: "Unable to read SMS inbox.")
            }
        }

    companion object {
        const val DEFAULT_LIMIT = 500
    }
}
