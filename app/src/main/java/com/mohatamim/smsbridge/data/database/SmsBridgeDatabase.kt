package com.mohatamim.smsbridge.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SmsEventEntity::class,
        DeliveryLogEntity::class,
        WebhookConfigEntity::class,
        FilterRuleEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class SmsBridgeDatabase : RoomDatabase() {
    abstract fun smsEventDao(): SmsEventDao
    abstract fun deliveryLogDao(): DeliveryLogDao
    abstract fun webhookConfigDao(): WebhookConfigDao
    abstract fun filterRuleDao(): FilterRuleDao

    companion object {
        /**
         * Example explicit migration preserving all queued events and logs when upgrading
         * from v1 (initial schema without endpoint_sanitized on delivery_logs) to v2.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE delivery_logs ADD COLUMN endpoint_sanitized TEXT"
                )
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)
    }
}
