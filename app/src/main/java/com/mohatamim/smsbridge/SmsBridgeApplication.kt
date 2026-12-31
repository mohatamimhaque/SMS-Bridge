package com.mohatamim.smsbridge

import android.app.Application
import com.mohatamim.smsbridge.data.repository.SmsBridgeRepository
import com.mohatamim.smsbridge.service.MonitoringService
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class SmsBridgeApplication : Application() {

    @Inject
    lateinit var repository: SmsBridgeRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        MonitoringService.ensureNotificationChannel(this)
        appScope.launch {
            // Recover any event interrupted mid-flight if the OS terminated the process.
            runCatching { repository.recoverInterruptedSending() }
        }
    }
}
