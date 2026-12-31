package com.mohatamim.smsbridge.core.constants

object AppConstants {
    const val APP_NAME = "SMS Bridge"
    const val TAGLINE = "Connect SMS to Webhooks"
    const val DEVELOPER_NAME = "Mohatamim"
    const val COPYRIGHT = "© 2026 Mohatamim. All rights reserved."

    const val DATABASE_NAME = "sms_bridge.db"
    const val DATASTORE_NAME = "sms_bridge_prefs"

    const val DEFAULT_TIMEOUT_SECONDS = 15
    const val MIN_TIMEOUT_SECONDS = 5
    const val MAX_TIMEOUT_SECONDS = 60

    const val DEFAULT_BASE_RETRY_SECONDS = 5
    const val MAX_RETRY_DELAY_MS = 15L * 60L * 1000L // 15 minutes

    const val MONITORING_CHANNEL_ID = "sms_bridge_monitoring"
    const val MONITORING_NOTIFICATION_ID = 4101
    const val QUEUE_WORK_NAME = "sms_bridge_sequential_queue"

    const val MAX_WEBHOOK_URL_LENGTH = 2048
    const val MAX_HEADER_NAME_LENGTH = 128
    const val MAX_HEADER_VALUE_LENGTH = 1024
    const val MAX_HEADERS_COUNT = 20
    const val MAX_REGEX_LENGTH = 256
    const val MAX_TEST_INPUT_LENGTH = 4000
}
