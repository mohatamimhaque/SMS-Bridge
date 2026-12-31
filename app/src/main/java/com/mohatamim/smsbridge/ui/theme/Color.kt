package com.mohatamim.smsbridge.ui.theme

import androidx.compose.ui.graphics.Color

// =====================================================================
// Modern Glassmorphism — Violet & Teal Palette (Light)
// Opaque M3 semantic surfaces + dedicated frosted glass tokens
// =====================================================================
val LightCanvas = Color(0xFFF5F7FC)              // --bg-canvas-rgb: 245 247 252
val LightSurfaceSolid = Color(0xFFFFFFFF)        // --bg-surface-rgb: 255 255 255
val LightSurfaceGlass = Color(0xEBFFFFFF)        // frosted white (~92% alpha for crisp text)
val LightSurfaceElevated = Color(0xFFEEF2FF)     // --bg-surface-elevated-rgb: 238 242 255
val LightSurfaceContainer = Color(0xFFF1F5F9)    // crisp opaque light container
val LightSurfaceContainerHigh = Color(0xFFE8EDF5)
val LightSurfaceContainerHighest = Color(0xFFCBD5E1)

val LightOutline = Color(0xFF94A3B8)             // crisp visible borders for inputs/buttons
val LightOutlineVariant = Color(0xFFE2E8F0)      // subtle dividers
val LightBorderGlass = Color(0x99CBD5E1)         // delicate glass rim
val LightInnerRing = Color(0x140F172A)           // rgba(15, 23, 42, 0.08)
val LightTopHighlight = Color(0xE6FFFFFF)        // specular rim light

val LightPrimary = Color(0xFF6D28D9)             // Violet #6d28d9 (6.8:1 on white)
val LightPrimaryHover = Color(0xFF5B21B6)        // #5b21b6
val LightPrimaryContainer = Color(0xFFEDE9FE)    // opaque soft violet (fixes muddy alpha!)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightOnPrimaryContainer = Color(0xFF3B0764)  // crisp deep violet

val LightAccent = Color(0xFF0D9488)              // Teal #0d9488
val LightAccentText = Color(0xFF0F766E)          // WCAG AA darker teal for badge/label text
val LightAccentContainer = Color(0xFFCCFBF1)     // opaque soft teal
val LightOnAccent = Color(0xFFFFFFFF)
val LightOnAccentContainer = Color(0xFF042F2E)

val LightTextMain = Color(0xFF0F172A)            // --text-main-rgb: 15 23 42
val LightTextMuted = Color(0xFF475569)           // --text-muted-rgb: 71 85 105
val LightTextMutedSoft = Color(0xFF64748B)       // accessible muted text (4.7:1 on white)

val LightWarning = Color(0xFFB45309)             // amber-700 (4.9:1 on light)
val LightWarningContainer = Color(0xFFFEF3C7)
val LightDanger = Color(0xFFDC2626)              // red-600 (4.8:1 on light)
val LightDangerContainer = Color(0xFFFEE2E2)
val LightInfo = Color(0xFF2563EB)                // blue-600
val LightInfoContainer = Color(0xFFDBEAFE)

val LightSkeletonBase = Color(0xFFE2E8F0)
val LightSkeletonHighlight = Color(0xB8FFFFFF)
val LightShadowColor = Color(0x160F172A)
val LightNavGlass = Color(0xECFFFFFF)

// =====================================================================
// Modern Glassmorphism — Violet & Teal Palette (Dark)
// High-contrast accessible accents + opaque dialogs/sheets/inputs
// =====================================================================
val DarkCanvas = Color(0xFF070912)               // --bg-canvas-rgb: 7 9 18
val DarkSurfaceSolid = Color(0xFF101423)         // --bg-surface-rgb: 16 20 35
val DarkSurfaceGlass = Color(0xD6101423)         // frosted dark (~84% alpha for sharp text)
val DarkSurfaceElevated = Color(0xFF181F36)      // --bg-surface-elevated-rgb: 24 31 54
val DarkSurfaceContainer = Color(0xFF13182B)     // crisp opaque dark container
val DarkSurfaceContainerHigh = Color(0xFF1B233D) // dialogs / menus / sheets
val DarkSurfaceContainerHighest = Color(0xFF283252) // switch unchecked track, etc.

val DarkOutline = Color(0xFF475569)              // crisp visible borders (no more 10% invisible!)
val DarkOutlineVariant = Color(0xFF242E4C)       // subtle readable dividers
val DarkBorderGlass = Color(0x2E94A3B8)          // delicate frosted glass rim (~18% alpha)
val DarkInnerRing = Color(0x1A94A3B8)            // subtle inner ring
val DarkTopHighlight = Color(0x24FFFFFF)         // crisp specular top highlight

val DarkPrimary = Color(0xFF7C3AED)              // Violet #7c3aed (5.7:1 with white text!)
val DarkPrimaryText = Color(0xFFA78BFA)          // soft luminous violet for labels/icons on dark
val DarkPrimaryContainer = Color(0xFF2E1F5E)     // opaque deep violet container
val DarkOnPrimary = Color(0xFFFFFFFF)
val DarkOnPrimaryContainer = Color(0xFFEDE9FE)

val DarkAccent = Color(0xFF2DD4BF)               // Teal #2dd4bf (10:1 on dark)
val DarkAccentContainer = Color(0xFF133A3A)      // opaque deep teal container
val DarkOnAccent = Color(0xFF042F2E)
val DarkOnAccentContainer = Color(0xFFCCFBF1)

val DarkTextMain = Color(0xFFF1F5F9)             // --text-main-rgb: 241 245 249
val DarkTextMuted = Color(0xFF94A3B8)            // --text-muted-rgb: 148 163 184
val DarkTextMutedSoft = Color(0xFF94A3B8)

val DarkWarning = Color(0xFFFBBF24)              // amber-400 (11:1 on dark)
val DarkWarningContainer = Color(0xFF3A2910)
val DarkDanger = Color(0xFFF87171)               // red-400 (6.5:1 on dark)
val DarkDangerContainer = Color(0xFF3D161E)
val DarkInfo = Color(0xFF60A5FA)                 // blue-400
val DarkInfoContainer = Color(0xFF15294A)

val DarkSkeletonBase = Color(0xFF1E2642)
val DarkSkeletonHighlight = Color(0x2E94A3B8)
val DarkShadowColor = Color(0x52000000)
val DarkNavGlass = Color(0xE00D1120)
