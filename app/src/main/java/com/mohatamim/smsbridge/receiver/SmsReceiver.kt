package com.mohatamim.smsbridge.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import android.telephony.SubscriptionManager
import com.mohatamim.smsbridge.data.preferences.AppPreferences
import com.mohatamim.smsbridge.data.repository.SmsBridgeRepository
import com.mohatamim.smsbridge.filtering.FilterEngine
import com.mohatamim.smsbridge.queue.QueueScheduler
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Detects incoming SIM SMS broadcasts, merges multipart segments, checks explicit consent
 * and local filtering rules, persists eligible events to Room, and schedules background
 * WorkManager delivery. Never performs network calls inside BroadcastReceiver.
 */
class SmsReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface SmsReceiverEntryPoint {
        fun repository(): SmsBridgeRepository
        fun preferences(): AppPreferences
        fun filterEngine(): FilterEngine
        fun queueScheduler(): QueueScheduler
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return

        val sender = messages.firstOrNull()?.displayOriginatingAddress?.trim().orEmpty()
        if (sender.isEmpty()) return

        val bodyBuilder = StringBuilder()
        var receivedAt = 0L
        for (sms in messages) {
            bodyBuilder.append(sms.messageBody ?: "")
            if (receivedAt == 0L && sms.timestampMillis > 0L) {
                receivedAt = sms.timestampMillis
            }
        }
        val body = bodyBuilder.toString()
        if (receivedAt <= 0L) receivedAt = System.currentTimeMillis()

        val simSlot = extractSimSlot(context, intent)

        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    SmsReceiverEntryPoint::class.java
                )
                val prefs = entryPoint.preferences().getSettings()
                if (!prefs.smsConsentGranted || !prefs.forwardingEnabled) {
                    return@launch
                }

                val repository = entryPoint.repository()
                val rules = repository.getEnabledFilterRules()
                val decision = entryPoint.filterEngine().evaluate(rules, sender, body)
                if (!decision.allowed) {
                    return@launch
                }

                val inserted = repository.enqueueSmsEvent(
                    sender = sender,
                    message = body,
                    receivedAt = receivedAt,
                    simSlot = simSlot
                )

                if (inserted != null && !prefs.queuePaused) {
                    entryPoint.queueScheduler().scheduleImmediate(replace = false)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    @Suppress("MissingPermission")
    private fun extractSimSlot(context: Context, intent: Intent): Int? {
        val extras = intent.extras ?: return null
        val subId = when {
            extras.containsKey("subscription") -> extras.getInt("subscription", SubscriptionManager.INVALID_SUBSCRIPTION_ID)
            extras.containsKey("android.telephony.extra.SUBSCRIPTION_INDEX") ->
                extras.getInt("android.telephony.extra.SUBSCRIPTION_INDEX", SubscriptionManager.INVALID_SUBSCRIPTION_ID)
            else -> SubscriptionManager.INVALID_SUBSCRIPTION_ID
        }

        val slotFromExtra = when {
            extras.containsKey("slot") -> extras.getInt("slot", -1)
            extras.containsKey("simSlot") -> extras.getInt("simSlot", -1)
            else -> -1
        }
        if (slotFromExtra >= 0) return slotFromExtra + 1

        if (subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return runCatching {
                val manager = context.getSystemService(SubscriptionManager::class.java)
                val info = manager?.getActiveSubscriptionInfo(subId)
                info?.simSlotIndex?.let { it + 1 }
            }.getOrNull()
        }
        return null
    }
}
