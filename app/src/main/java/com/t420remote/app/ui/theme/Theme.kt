package com.t420remote.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object T420Colors {
    val ObsidianBg = Color(0xFF0D1015)
    val CardSurface = Color(0xFF161B23)
    val ElevatedSurface = Color(0xFF1E2531)
    val TactileButton = Color(0xFF232B39)
    val BorderHairline = Color(0xFF2B3547)
    val LedBlue = Color(0xFF38BDF8)
    val LedBlueDim = Color(0xFF0C4A6E)
    val LedGreen = Color(0xFF10B981)
    val LedAmber = Color(0xFFF59E0B)
    val LedRed = Color(0xFFEF4444)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
}

private val T420ColorScheme = darkColorScheme(
    primary = T420Colors.LedBlue,
    onPrimary = Color(0xFF06131D),
    primaryContainer = T420Colors.LedBlueDim,
    onPrimaryContainer = T420Colors.TextPrimary,
    secondary = T420Colors.LedGreen,
    onSecondary = Color(0xFF041C14),
    tertiary = T420Colors.LedAmber,
    background = T420Colors.ObsidianBg,
    onBackground = T420Colors.TextPrimary,
    surface = T420Colors.CardSurface,
    onSurface = T420Colors.TextPrimary,
    surfaceVariant = T420Colors.ElevatedSurface,
    onSurfaceVariant = T420Colors.TextSecondary,
    outline = T420Colors.BorderHairline,
    error = T420Colors.LedRed
)

private val T420Typography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        letterSpacing = 3.sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        letterSpacing = 0.2.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.5.sp
    )
)

@Composable
fun T420RemoteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = T420ColorScheme,
        typography = T420Typography,
        content = content
    )
}
