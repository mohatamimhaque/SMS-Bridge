package com.mohatamim.smsbridge.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mohatamim.smsbridge.data.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightAccent,
    onSecondary = LightOnAccent,
    secondaryContainer = LightAccentContainer,
    onSecondaryContainer = LightOnAccentContainer,
    tertiary = LightInfo,
    onTertiary = Color.White,
    tertiaryContainer = LightInfoContainer,
    onTertiaryContainer = Color(0xFF1E3A8A),
    error = LightDanger,
    onError = Color.White,
    errorContainer = LightDangerContainer,
    onErrorContainer = Color(0xFF7F1D1D),
    background = LightCanvas,
    onBackground = LightTextMain,
    surface = LightSurfaceSolid,
    onSurface = LightTextMain,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextMuted,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    surfaceContainerLowest = LightSurfaceSolid,
    surfaceContainerLow = LightSurfaceContainer,
    surfaceContainer = LightSurfaceSolid,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkAccent,
    onSecondary = DarkOnAccent,
    secondaryContainer = DarkAccentContainer,
    onSecondaryContainer = DarkOnAccentContainer,
    tertiary = DarkInfo,
    onTertiary = Color(0xFF082F49),
    tertiaryContainer = DarkInfoContainer,
    onTertiaryContainer = Color(0xFFDBEAFE),
    error = DarkDanger,
    onError = Color(0xFF450A0A),
    errorContainer = DarkDangerContainer,
    onErrorContainer = Color(0xFFFECACA),
    background = DarkCanvas,
    onBackground = DarkTextMain,
    surface = DarkSurfaceSolid,
    onSurface = DarkTextMain,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    surfaceContainerLowest = DarkCanvas,
    surfaceContainerLow = DarkSurfaceContainer,
    surfaceContainer = DarkSurfaceSolid,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest
)

val SmsBridgeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Immutable
data class SemanticColors(
    val delivered: Color,
    val pending: Color,
    val sending: Color,
    val failed: Color,
    val info: Color,
    val muted: Color,
    val primaryAccentText: Color
)

@Immutable
data class GlassTokens(
    val isDark: Boolean,
    val canvasColor: Color,
    val cardSurface: Color,
    val cardSurfaceElevated: Color,
    val navSurface: Color,
    val borderSubtle: Color,
    val borderTopHighlight: Color,
    val innerRing: Color,
    val primaryGlow: Color,
    val accentGlow: Color,
    val shadowColor: Color,
    val skeletonBase: Color,
    val skeletonHighlight: Color,
    val navActiveIndicator: Color,
    val navActiveContent: Color,
    val navInactiveContent: Color
)

private val LightSemanticColors = SemanticColors(
    delivered = LightAccentText,      // accessible teal #0f766e
    pending = LightWarning,           // #b45309
    sending = LightPrimary,           // #6d28d9
    failed = LightDanger,             // #dc2626
    info = LightInfo,                 // #2563eb
    muted = LightTextMutedSoft,       // #64748b
    primaryAccentText = LightPrimary  // #6d28d9
)

private val DarkSemanticColors = SemanticColors(
    delivered = DarkAccent,            // #2dd4bf
    pending = DarkWarning,             // #fbbf24
    sending = DarkPrimaryText,         // luminous violet #a78bfa
    failed = DarkDanger,               // #f87171
    info = DarkInfo,                   // #60a5fa
    muted = DarkTextMutedSoft,         // #94a3b8
    primaryAccentText = DarkPrimaryText // #a78bfa
)

private val LightGlassTokens = GlassTokens(
    isDark = false,
    canvasColor = LightCanvas,
    cardSurface = LightSurfaceGlass,
    cardSurfaceElevated = LightSurfaceElevated,
    navSurface = LightNavGlass,
    borderSubtle = LightBorderGlass,
    borderTopHighlight = LightTopHighlight,
    innerRing = LightInnerRing,
    primaryGlow = LightPrimary.copy(alpha = 0.08f),
    accentGlow = LightAccent.copy(alpha = 0.07f),
    shadowColor = LightShadowColor,
    skeletonBase = LightSkeletonBase,
    skeletonHighlight = LightSkeletonHighlight,
    navActiveIndicator = LightPrimaryContainer,
    navActiveContent = LightPrimary,
    navInactiveContent = LightTextMuted
)

private val DarkGlassTokens = GlassTokens(
    isDark = true,
    canvasColor = DarkCanvas,
    cardSurface = DarkSurfaceGlass,
    cardSurfaceElevated = DarkSurfaceElevated,
    navSurface = DarkNavGlass,
    borderSubtle = DarkBorderGlass,
    borderTopHighlight = DarkTopHighlight,
    innerRing = DarkInnerRing,
    primaryGlow = DarkPrimary.copy(alpha = 0.16f),
    accentGlow = DarkAccent.copy(alpha = 0.10f),
    shadowColor = DarkShadowColor,
    skeletonBase = DarkSkeletonBase,
    skeletonHighlight = DarkSkeletonHighlight,
    navActiveIndicator = DarkPrimaryContainer,
    navActiveContent = Color(0xFFDDD6FE),
    navInactiveContent = DarkTextMuted
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }
val LocalGlassTokens = staticCompositionLocalOf { LightGlassTokens }

@Composable
fun SmsBridgeTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = when {
        useDynamic -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    val glassTokens = when {
        useDynamic && darkTheme -> DarkGlassTokens.copy(
            canvasColor = colorScheme.background,
            cardSurface = colorScheme.surfaceContainerLow.copy(alpha = 0.90f),
            cardSurfaceElevated = colorScheme.surfaceContainerHigh,
            navSurface = colorScheme.surface.copy(alpha = 0.92f),
            primaryGlow = colorScheme.primary.copy(alpha = 0.14f),
            accentGlow = colorScheme.secondary.copy(alpha = 0.10f),
            navActiveIndicator = colorScheme.primaryContainer,
            navActiveContent = colorScheme.onPrimaryContainer,
            navInactiveContent = colorScheme.onSurfaceVariant
        )
        useDynamic && !darkTheme -> LightGlassTokens.copy(
            canvasColor = colorScheme.background,
            cardSurface = colorScheme.surface.copy(alpha = 0.92f),
            cardSurfaceElevated = colorScheme.surfaceContainerHigh,
            navSurface = colorScheme.surface.copy(alpha = 0.94f),
            primaryGlow = colorScheme.primary.copy(alpha = 0.08f),
            accentGlow = colorScheme.secondary.copy(alpha = 0.07f),
            navActiveIndicator = colorScheme.primaryContainer,
            navActiveContent = colorScheme.onPrimaryContainer,
            navInactiveContent = colorScheme.onSurfaceVariant
        )
        darkTheme -> DarkGlassTokens
        else -> LightGlassTokens
    }

    CompositionLocalProvider(
        LocalSemanticColors provides semanticColors,
        LocalGlassTokens provides glassTokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SmsBridgeTypography,
            shapes = SmsBridgeShapes,
            content = content
        )
    }
}
