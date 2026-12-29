package com.skyatelier.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Sky Atelier design tokens: airy frosted rice paper, warm charcoal ink,
 * and gentle Studio Ghibli sky & meadow accents.
 */
object SkyColors {
    val RicePaper = Color(0xFFFDFAF2)
    val RicePaperFrosted = Color(0xD6FDFAF2)
    val RicePaperSolid = Color(0xF2FDFAF2)
    val RicePaperSubtle = Color(0xB8FDFAF2)
    val ParchmentChip = Color(0xFFF3EDE0)
    val WarmInk = Color(0xFF2B2823)
    val WarmInkSoft = Color(0xFF5C564B)
    val WarmInkFaint = Color(0x382B2823)
    val ShadowInk = Color(0xD92B2823)
    val MeadowSage = Color(0xFF6A9E5A)
    val MeadowSageSoft = Color(0xFFE7F1E2)
    val SkyCerulean = Color(0xFF5E98C8)
    val WarmOchre = Color(0xFFD6A246)
    val Terracotta = Color(0xFFC85A3F)
    val Scrim = Color(0x521F1D19)
}

private val SkyAtelierColorScheme = lightColorScheme(
    primary = SkyColors.WarmInk,
    onPrimary = SkyColors.RicePaper,
    secondary = SkyColors.MeadowSage,
    onSecondary = SkyColors.RicePaper,
    tertiary = SkyColors.SkyCerulean,
    background = Color.Transparent,
    onBackground = SkyColors.WarmInk,
    surface = SkyColors.RicePaper,
    onSurface = SkyColors.WarmInk,
    surfaceVariant = SkyColors.ParchmentChip,
    onSurfaceVariant = SkyColors.WarmInkSoft,
    outline = SkyColors.WarmInk,
    error = SkyColors.Terracotta
)

private val SkyTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        letterSpacing = (-1.0).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        letterSpacing = (-0.2).sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        letterSpacing = 0.2.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp
    )
)

@Composable
fun SkyAtelierTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SkyAtelierColorScheme,
        typography = SkyTypography,
        content = content
    )
}
