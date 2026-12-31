package com.mohatamim.smsbridge.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mohatamim.smsbridge.data.preferences.AppPreferences
import com.mohatamim.smsbridge.data.repository.SmsBridgeRepository
import com.mohatamim.smsbridge.queue.QueueScheduler
import com.mohatamim.smsbridge.service.ServiceController
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Recovers interrupted SENDING events after device reboot or app update and resumes
 * scheduled WorkManager queue processing (and optional foreground service if enabled).
 */
class BootReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface BootReceiverEntryPoint {
        fun repository(): SmsBridgeRepository
        fun preferences(): AppPreferences
        fun queueScheduler(): QueueScheduler
        fun serviceController(): ServiceController
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    BootReceiverEntryPoint::class.java
                )
                val repository = entryPoint.repository()
                repository.recoverInterruptedSending()

                val settings = entryPoint.preferences().getSettings()
                if (settings.smsConsentGranted && settings.forwardingEnabled) {
                    if (!settings.queuePaused && repository.getOldestActiveEvent() != null) {
                        entryPoint.queueScheduler().scheduleImmediate(replace = false)
                    }
                    if (settings.foregroundServiceEnabled) {
                        entryPoint.serviceController().startMonitoringIfPermitted()
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
