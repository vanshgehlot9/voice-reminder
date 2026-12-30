package com.voicereminder.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// ============================================================
// RHIVII Universal Android UI Design System
// Pure white foundation + RHIVII orange accent (#C96A2E)
// Legacy token names are preserved to apply universally across every screen.
// ============================================================

// Background & surface layers
val Navy900 = Color(0xFFFFFFFF)   // base background: #FFFFFF
val Navy800 = Color(0xFFFFFFFF)   // card background: #FFFFFF
val Navy700 = Color(0xFFF8F8F8)   // secondary surface: #F8F8F8
val Navy600 = Color(0xFFEAEAEA)   // divider / border: #EAEAEA

// Brand Orange accents
val Violet500 = Color(0xFFC96A2E)  // primary orange: #C96A2E
val Violet400 = Color(0xFFE9B17E)  // secondary orange / focus: #E9B17E
val Violet300 = Color(0xFFE9B17E)  // secondary accent

// Semantic status colours
val GreenSuccess = Color(0xFF258653)   // success: #258653
val RedError = Color(0xFFC84444)       // error: #C84444
val OrangeWarning = Color(0xFFC96A2E)  // warning / primary orange
val InfoBlue = Color(0xFF3977A8)       // information: #3977A8

// Typography colours
val White = Color(0xFF252525)      // primary text: #252525
val White50 = Color(0x80252525)
val Grey300 = Color(0xFF303030)    // default icon: #303030
val Grey500 = Color(0xFF6B6B6B)    // secondary text: #6B6B6B

// Legacy alias
val Coral500 = Color(0xFFC96A2E)

private val LightColorScheme = lightColorScheme(
    primary = Violet500,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFCEBDD), // light orange: #FCEBDD
    onPrimaryContainer = White,

    secondary = Violet300,
    onSecondary = White,

    background = Navy900,
    onBackground = White,

    surface = Navy800,
    onSurface = White,
    surfaceVariant = Navy700,
    onSurfaceVariant = Grey500,

    error = RedError,
    onError = Color.White,

    outline = Navy600,
)

private val RhiviiUniversalTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
)

@Composable
fun VoiceReminderTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = RhiviiUniversalTypography,
        content = content,
    )
}
