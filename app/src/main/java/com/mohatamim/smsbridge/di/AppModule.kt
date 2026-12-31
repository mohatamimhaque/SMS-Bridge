package com.mohatamim.smsbridge.di

import android.content.Context
import androidx.room.Room
import com.mohatamim.smsbridge.core.constants.AppConstants
import com.mohatamim.smsbridge.core.network.ConnectivityMonitor
import com.mohatamim.smsbridge.core.network.ConnectivityProvider
import com.mohatamim.smsbridge.data.database.SmsBridgeDatabase
import com.mohatamim.smsbridge.data.preferences.AppPreferences
import com.mohatamim.smsbridge.data.preferences.PreferencesRepository
import com.mohatamim.smsbridge.queue.QueueScheduler
import com.mohatamim.smsbridge.queue.QueueWorkScheduler
import com.mohatamim.smsbridge.webhook.WebhookClient
import com.mohatamim.smsbridge.webhook.WebhookSender
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppProvidesModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SmsBridgeDatabase {
        return Room.databaseBuilder(
            context,
            SmsBridgeDatabase::class.java,
            AppConstants.DATABASE_NAME
        )
            .addMigrations(*SmsBridgeDatabase.ALL_MIGRATIONS)
            .build()
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .build()
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class AppBindsModule {

    @Binds
    @Singleton
    abstract fun bindPreferencesRepository(impl: AppPreferences): PreferencesRepository

    @Binds
    @Singleton
    abstract fun bindWebhookSender(impl: WebhookClient): WebhookSender

    @Binds
    @Singleton
    abstract fun bindQueueWorkScheduler(impl: QueueScheduler): QueueWorkScheduler

    @Binds
    @Singleton
    abstract fun bindConnectivityProvider(impl: ConnectivityMonitor): ConnectivityProvider
}
