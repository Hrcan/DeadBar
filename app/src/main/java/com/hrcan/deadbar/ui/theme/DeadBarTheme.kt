package com.hrcan.deadbar.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object DeadBarColors {
    val BgDeep = Color(0xFF0B0E0F)
    val BgSurface = Color(0xFF13191B)
    val BgCard = Color(0xFF1B2427)
    val BgCardElevated = Color(0xFF232F33)
    val BorderMuted = Color(0xFF2E3D42)
    val BorderHighlight = Color(0xFF4A6158)

    val TextPrimary = Color(0xFFE6E9E4)
    val TextSecondary = Color(0xFF9AA7A0)
    val TextDim = Color(0xFF66746E)

    // DayZ tactical accents
    val Amber = Color(0xFFD9A44E)
    val Khaki = Color(0xFF8FA06B)
    val Olive = Color(0xFF4F6B46)
    val BloodRed = Color(0xFFD94A4A)
    val ToxicGreen = Color(0xFF5AD669)
    val TacticalCyan = Color(0xFF4EC5D9)
    val RustOrange = Color(0xFFE07A3B)

    // Rarity colors
    val RarityCommon = Color(0xFFB5BEB8)
    val RarityUncommon = Color(0xFF5CD669)
    val RarityRare = Color(0xFF4EA8FF)
    val RarityLegendary = Color(0xFFF5B942)
    val RarityMythic = Color(0xFFC26BFF)
}

private val DeadBarDarkColorScheme = darkColorScheme(
    primary = DeadBarColors.Amber,
    onPrimary = Color(0xFF14110B),
    secondary = DeadBarColors.Khaki,
    onSecondary = Color(0xFF11160C),
    tertiary = DeadBarColors.TacticalCyan,
    background = DeadBarColors.BgDeep,
    onBackground = DeadBarColors.TextPrimary,
    surface = DeadBarColors.BgSurface,
    onSurface = DeadBarColors.TextPrimary,
    surfaceVariant = DeadBarColors.BgCard,
    onSurfaceVariant = DeadBarColors.TextSecondary,
    outline = DeadBarColors.BorderMuted,
    error = DeadBarColors.BloodRed
)

private val DeadBarTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        letterSpacing = 1.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        letterSpacing = 0.5.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp
    )
)

@Composable
fun DeadBarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DeadBarDarkColorScheme,
        typography = DeadBarTypography,
        content = content
    )
}
