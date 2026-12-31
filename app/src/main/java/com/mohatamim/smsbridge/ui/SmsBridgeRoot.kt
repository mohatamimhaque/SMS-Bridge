package com.mohatamim.smsbridge.ui

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import com.example.R
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mohatamim.smsbridge.ui.about.AboutScreen
import com.mohatamim.smsbridge.ui.components.glassCanvasBackdrop
import com.mohatamim.smsbridge.ui.dashboard.DashboardScreen
import com.mohatamim.smsbridge.ui.filters.FiltersScreen
import com.mohatamim.smsbridge.ui.guide.WebhookGuideScreen
import com.mohatamim.smsbridge.ui.inbox.SmsInboxScreen
import com.mohatamim.smsbridge.ui.logs.LogsScreen
import com.mohatamim.smsbridge.ui.navigation.AppRoute
import com.mohatamim.smsbridge.ui.onboarding.OnboardingScreen
import com.mohatamim.smsbridge.ui.queue.QueueScreen
import com.mohatamim.smsbridge.ui.settings.SettingsScreen
import com.mohatamim.smsbridge.ui.theme.LocalGlassTokens
import com.mohatamim.smsbridge.ui.webhook.WebhookConfigScreen

private data class TopNavItem(
    val route: AppRoute,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val testTag: String
)

private val topNavItems = listOf(
    TopNavItem(AppRoute.Home, "Home", Icons.Outlined.Home, Icons.Filled.Home, "nav_home"),
    TopNavItem(AppRoute.Queue, "Queue", Icons.AutoMirrored.Outlined.ListAlt, Icons.AutoMirrored.Filled.ListAlt, "nav_queue"),
    TopNavItem(AppRoute.Logs, "Logs", Icons.Outlined.History, Icons.Filled.History, "nav_logs"),
    TopNavItem(AppRoute.Settings, "Settings", Icons.Outlined.Settings, Icons.Filled.Settings, "nav_settings")
)

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun SmsBridgeRoot(
    onboardingCompleted: Boolean,
    hasSmsPermission: Boolean,
    hasNotificationPermission: Boolean,
    hasTelephonyFeature: Boolean,
    onRefreshPermissions: () -> Unit,
    onCompleteOnboarding: (consentGranted: Boolean, enableForwarding: Boolean) -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination

    val isTopLevel = destination != null && (
        destination.hasRoute<AppRoute.Home>() ||
            destination.hasRoute<AppRoute.Queue>() ||
            destination.hasRoute<AppRoute.Logs>() ||
            destination.hasRoute<AppRoute.Settings>()
        )

    val navigateToTab: (AppRoute) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val startDestination: AppRoute = if (onboardingCompleted) AppRoute.Home else AppRoute.Onboarding
    val glass = LocalGlassTokens.current

    val navBarItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = glass.navActiveContent,
        selectedTextColor = glass.navActiveContent,
        indicatorColor = glass.navActiveIndicator,
        unselectedIconColor = glass.navInactiveContent,
        unselectedTextColor = glass.navInactiveContent
    )

    val navRailItemColors = NavigationRailItemDefaults.colors(
        selectedIconColor = glass.navActiveContent,
        selectedTextColor = glass.navActiveContent,
        indicatorColor = glass.navActiveIndicator,
        unselectedIconColor = glass.navInactiveContent,
        unselectedTextColor = glass.navInactiveContent
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .glassCanvasBackdrop(),
            containerColor = Color.Transparent,
            // Screens own top status-bar insets via TopAppBar / GlassTopBar so glass chrome
            // extends edge-to-edge behind the status bar without double top padding.
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (isTopLevel && !useRail) {
                    Surface(
                        color = glass.navSurface,
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = glass.borderSubtle
                            )
                            NavigationBar(
                                containerColor = Color.Transparent,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                topNavItems.forEach { item ->
                                    val selected = destination?.hasRoute(item.route::class) == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(item.route) },
                                        alwaysShowLabel = true,
                                        colors = navBarItemColors,
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.icon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = item.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (isTopLevel && useRail) {
                    Surface(
                        color = glass.navSurface,
                        tonalElevation = 0.dp,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        NavigationRail(
                            containerColor = Color.Transparent,
                            windowInsets = WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Vertical + WindowInsetsSides.Start
                            ),
                            header = {
                                Box(modifier = Modifier.padding(top = 12.dp, bottom = 16.dp)) {
                                    Image(
                                        painter = painterResource(id = R.drawable.sms_bridge_icon_fg_1798353121983),
                                        contentDescription = "SMS Bridge",
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                            }
                        ) {
                            Spacer(Modifier.height(4.dp))
                            topNavItems.forEach { item ->
                                val selected = destination?.hasRoute(item.route::class) == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(item.route) },
                                    colors = navRailItemColors,
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.icon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                    VerticalDivider(
                        thickness = 1.dp,
                        color = glass.borderSubtle
                    )
                }

                NavHost(
                    navController = navController,
                    startDestination = startDestination,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .windowInsetsPadding(
                            if (useRail) WindowInsets.displayCutout.only(WindowInsetsSides.End)
                            else WindowInsets(0, 0, 0, 0)
                        )
                ) {
                    composable<AppRoute.Onboarding> {
                        OnboardingScreen(
                            hasSmsPermission = hasSmsPermission,
                            hasNotificationPermission = hasNotificationPermission,
                            hasTelephonyFeature = hasTelephonyFeature,
                            onRefreshPermissions = onRefreshPermissions,
                            onCompleteOnboarding = { consent, enable ->
                                onCompleteOnboarding(consent, enable)
                                navController.navigate(AppRoute.Home) {
                                    popUpTo(AppRoute.Onboarding) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable<AppRoute.Home> {
                        DashboardScreen(
                            onOpenQueue = { navigateToTab(AppRoute.Queue) },
                            onOpenInbox = { navController.navigate(AppRoute.SmsInbox) },
                            onOpenLogs = { navigateToTab(AppRoute.Logs) },
                            onOpenWebhookConfig = { navController.navigate(AppRoute.WebhookConfig) },
                            onOpenSettings = { navigateToTab(AppRoute.Settings) }
                        )
                    }

                    composable<AppRoute.Queue> {
                        QueueScreen()
                    }

                    composable<AppRoute.Logs> {
                        LogsScreen()
                    }

                    composable<AppRoute.Settings> {
                        SettingsScreen(
                            onOpenWebhookConfig = { navController.navigate(AppRoute.WebhookConfig) },
                            onOpenGuide = { navController.navigate(AppRoute.WebhookGuide) },
                            onOpenInbox = { navController.navigate(AppRoute.SmsInbox) },
                            onOpenFilters = { navController.navigate(AppRoute.Filters) },
                            onOpenLogs = { navigateToTab(AppRoute.Logs) },
                            onOpenAbout = { navController.navigate(AppRoute.About) }
                        )
                    }

                    composable<AppRoute.WebhookConfig> {
                        WebhookConfigScreen(
                            onBack = { navController.popBackStack() },
                            onOpenGuide = { navController.navigate(AppRoute.WebhookGuide) }
                        )
                    }

                    composable<AppRoute.WebhookGuide> {
                        WebhookGuideScreen(onBack = { navController.popBackStack() })
                    }

                    composable<AppRoute.SmsInbox> {
                        SmsInboxScreen(onBack = { navController.popBackStack() })
                    }

                    composable<AppRoute.Filters> {
                        FiltersScreen(onBack = { navController.popBackStack() })
                    }

                    composable<AppRoute.About> {
                        AboutScreen(onBack = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}
