package com.mohatamim.smsbridge.ui.navigation

import kotlinx.serialization.Serializable

sealed interface AppRoute {
    @Serializable
    data object Onboarding : AppRoute

    @Serializable
    data object Home : AppRoute

    @Serializable
    data object Queue : AppRoute

    @Serializable
    data object Logs : AppRoute

    @Serializable
    data object Settings : AppRoute

    @Serializable
    data object WebhookConfig : AppRoute

    @Serializable
    data object WebhookGuide : AppRoute

    @Serializable
    data object SmsInbox : AppRoute

    @Serializable
    data object Filters : AppRoute

    @Serializable
    data object About : AppRoute
}
