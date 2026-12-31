package com.mohatamim.smsbridge.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.mohatamim.smsbridge.core.constants.AppConstants
import com.mohatamim.smsbridge.data.preferences.AppPreferences
import com.mohatamim.smsbridge.queue.QueueScheduler
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Optional user-enabled foreground monitoring service (dataSync).
 * Never claims uninterrupted execution — respects Android background limits and force-stop rules.
 */
class MonitoringService : Service() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface MonitoringServiceEntryPoint {
        fun preferences(): AppPreferences
        fun queueScheduler(): QueueScheduler
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            MonitoringServiceEntryPoint::class.java
        )

        when (intent?.action) {
            ACTION_PAUSE -> {
                serviceScope.launch {
                    entryPoint.preferences().setQueuePaused(true)
                    entryPoint.queueScheduler().cancelAll()
                }
            }
            ACTION_RESUME -> {
                serviceScope.launch {
                    entryPoint.preferences().setQueuePaused(false)
                    entryPoint.queueScheduler().scheduleImmediate(replace = false)
                }
            }
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        val initialNotification = buildNotification(isPaused = false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                AppConstants.MONITORING_NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(AppConstants.MONITORING_NOTIFICATION_ID, initialNotification)
        }

        serviceScope.launch {
            entryPoint.preferences().settings.collectLatest { settings ->
                if (!settings.smsConsentGranted || !settings.forwardingEnabled || !settings.foregroundServiceEnabled) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                } else {
                    val manager = getSystemService(NotificationManager::class.java)
                    manager?.notify(
                        AppConstants.MONITORING_NOTIFICATION_ID,
                        buildNotification(isPaused = settings.queuePaused)
                    )
                }
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun buildNotification(isPaused: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleAction = if (isPaused) ACTION_RESUME else ACTION_PAUSE
        val toggleLabel = if (isPaused) {
            getString(R.string.notification_action_resume)
        } else {
            getString(R.string.notification_action_pause)
        }
        val toggleIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, MonitoringService::class.java).apply { action = toggleAction },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val bodyText = if (isPaused) {
            getString(R.string.notification_monitoring_body_paused)
        } else {
            getString(R.string.notification_monitoring_body_active)
        }

        return NotificationCompat.Builder(this, AppConstants.MONITORING_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_sms_bridge)
            .setContentTitle(getString(R.string.notification_monitoring_title))
            .setContentText(bodyText)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, toggleLabel, toggleIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        const val ACTION_PAUSE = "com.mohatamim.smsbridge.action.PAUSE"
        const val ACTION_RESUME = "com.mohatamim.smsbridge.action.RESUME"
        const val ACTION_STOP = "com.mohatamim.smsbridge.action.STOP"

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                val channel = NotificationChannel(
                    AppConstants.MONITORING_CHANNEL_ID,
                    context.getString(R.string.notification_channel_monitoring_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.notification_channel_monitoring_desc)
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}
