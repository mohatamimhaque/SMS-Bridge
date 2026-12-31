package com.mohatamim.smsbridge.queue

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.mohatamim.smsbridge.core.constants.AppConstants
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

interface QueueWorkScheduler {
    fun scheduleImmediate(replace: Boolean = false)
    fun scheduleDelayed(delayMs: Long)
    fun cancelAll()
}

@Singleton
class QueueScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) : QueueWorkScheduler {

    override fun scheduleImmediate(replace: Boolean) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<QueueWorker>()
            .setConstraints(constraints)
            .addTag(AppConstants.QUEUE_WORK_NAME)
            .build()

        val policy = if (replace) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP
        WorkManager.getInstance(context)
            .enqueueUniqueWork(AppConstants.QUEUE_WORK_NAME, policy, request)
    }

    override fun scheduleDelayed(delayMs: Long) {
        val safeDelay = delayMs.coerceAtLeast(1_000L)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<QueueWorker>()
            .setInitialDelay(safeDelay, TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .addTag(AppConstants.QUEUE_WORK_NAME)
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(AppConstants.QUEUE_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    override fun cancelAll() {
        WorkManager.getInstance(context).cancelUniqueWork(AppConstants.QUEUE_WORK_NAME)
    }
}
