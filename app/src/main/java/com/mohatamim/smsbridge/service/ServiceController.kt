package com.mohatamim.smsbridge.service

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ServiceController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val _isForegroundActive = MutableStateFlow(false)
    val isForegroundActive: StateFlow<Boolean> = _isForegroundActive.asStateFlow()

    fun hasReceiveSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECEIVE_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasReadSmsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun hasTelephonyFeature(): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)
    }

    fun startMonitoringIfPermitted(): Boolean {
        if (!hasReceiveSmsPermission()) {
            _isForegroundActive.value = false
            return false
        }
        return runCatching {
            val intent = Intent(context, MonitoringService::class.java)
            ContextCompat.startForegroundService(context, intent)
            _isForegroundActive.value = true
            true
        }.getOrElse {
            _isForegroundActive.value = false
            false
        }
    }

    fun stopMonitoring() {
        runCatching {
            val intent = Intent(context, MonitoringService::class.java).apply {
                action = MonitoringService.ACTION_STOP
            }
            context.startService(intent)
        }
        runCatching {
            context.stopService(Intent(context, MonitoringService::class.java))
        }
        _isForegroundActive.value = false
    }
}
