package com.mohatamim.smsbridge.queue

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

class QueueWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface QueueWorkerEntryPoint {
        fun queueCoordinator(): QueueCoordinator
    }

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            QueueWorkerEntryPoint::class.java
        )
        val coordinator = entryPoint.queueCoordinator()
        return when (coordinator.processQueue()) {
            is QueueRunResult.DrainedAll,
            is QueueRunResult.WaitingRetry,
            is QueueRunResult.Paused,
            is QueueRunResult.ConsentMissing,
            is QueueRunResult.NoWebhookConfigured,
            is QueueRunResult.AlreadyRunning,
            is QueueRunResult.Idle -> Result.success()
        }
    }
}
