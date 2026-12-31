package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.mohatamim.smsbridge.data.preferences.AppPreferences
import com.mohatamim.smsbridge.data.preferences.AppSettings
import com.mohatamim.smsbridge.service.ServiceController
import com.mohatamim.smsbridge.ui.SmsBridgeRoot
import com.mohatamim.smsbridge.ui.theme.SmsBridgeTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var preferences: AppPreferences

    @Inject
    lateinit var serviceController: ServiceController

    @Volatile
    private var initialSettingsReady = false

    @Volatile
    private var initialOnboardingCompleted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        // Keep splash visible only while reading initial local DataStore preferences (no artificial delay).
        splashScreen.setKeepOnScreenCondition { !initialSettingsReady }

        lifecycleScope.launch {
            val initial = preferences.settings.first()
            initialOnboardingCompleted = initial.onboardingCompleted
            initialSettingsReady = true
        }

        enableEdgeToEdge()

        setContent {
            val settings by preferences.settings.collectAsStateWithLifecycle(initialValue = null)
            var permTick by remember { mutableIntStateOf(0) }

            val currentSettings = settings
            val activeSettings = currentSettings ?: AppSettings(onboardingCompleted = initialOnboardingCompleted)

            LaunchedEffect(currentSettings) {
                if (currentSettings != null && !initialSettingsReady) {
                    initialOnboardingCompleted = currentSettings.onboardingCompleted
                    initialSettingsReady = true
                }
            }

            val darkTheme = when (activeSettings.themeMode) {
                com.mohatamim.smsbridge.data.model.ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
                com.mohatamim.smsbridge.data.model.ThemeMode.LIGHT -> false
                com.mohatamim.smsbridge.data.model.ThemeMode.DARK -> true
            }
            val view = androidx.compose.ui.platform.LocalView.current
            if (!view.isInEditMode) {
                androidx.compose.runtime.SideEffect {
                    val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !darkTheme
                    controller.isAppearanceLightNavigationBars = !darkTheme
                }
            }

            SmsBridgeTheme(
                themeMode = activeSettings.themeMode,
                dynamicColor = activeSettings.dynamicColorEnabled
            ) {
                if (currentSettings != null) {
                    val hasSms = remember(permTick) { serviceController.hasReceiveSmsPermission() }
                    val hasNotif = remember(permTick) { serviceController.hasNotificationPermission() }
                    val hasTelephony = remember { serviceController.hasTelephonyFeature() }

                    SmsBridgeRoot(
                        onboardingCompleted = currentSettings.onboardingCompleted,
                        hasSmsPermission = hasSms,
                        hasNotificationPermission = hasNotif,
                        hasTelephonyFeature = hasTelephony,
                        onRefreshPermissions = { permTick += 1 },
                        onCompleteOnboarding = { consentGranted, enableForwarding ->
                            lifecycleScope.launch {
                                preferences.setOnboardingCompleted(true)
                                preferences.setSmsConsent(consentGranted)
                                if (consentGranted && enableForwarding && serviceController.hasReceiveSmsPermission()) {
                                    preferences.setForwardingEnabled(true)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}
