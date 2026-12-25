package com.piano.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object PianoColors {
    val Background = Color(0xFF0E121B)
    val Surface = Color(0xFF161C29)
    val SurfaceElevated = Color(0xFF1E2638)
    val SurfaceBorder = Color(0xFF2B354C)

    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)

    val RightHand = Color(0xFF38BDF8)      // Cyan blue
    val RightHandDark = Color(0xFF0284C7)
    val LeftHand = Color(0xFFA78BFA)       // Soft violet
    val LeftHandDark = Color(0xFF7C3AED)

    val HitGreen = Color(0xFF22C55E)
    val WrongRed = Color(0xFFEF4444)
    val Gold = Color(0xFFFBBF24)
    val OrangeStreak = Color(0xFFFB923C)

    val WhiteKeyTop = Color(0xFFF8FAFC)
    val WhiteKeyBottom = Color(0xFFE2E8F0)
    val BlackKeyTop = Color(0xFF262E40)
    val BlackKeyBottom = Color(0xFF0F141F)
}

private val StudioColorScheme = darkColorScheme(
    primary = PianoColors.RightHand,
    onPrimary = Color(0xFF062032),
    secondary = PianoColors.LeftHand,
    onSecondary = Color(0xFF1E103D),
    tertiary = PianoColors.Gold,
    background = PianoColors.Background,
    onBackground = PianoColors.TextPrimary,
    surface = PianoColors.Surface,
    onSurface = PianoColors.TextPrimary,
    surfaceVariant = PianoColors.SurfaceElevated,
    onSurfaceVariant = PianoColors.TextSecondary,
    error = PianoColors.WrongRed,
    outline = PianoColors.SurfaceBorder
)

private val StudioTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 12.sp
    )
)

@Composable
fun PianoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StudioColorScheme,
        typography = StudioTypography,
        content = content
    )
}
