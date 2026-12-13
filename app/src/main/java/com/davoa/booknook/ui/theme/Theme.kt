package com.davoa.booknook.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily

object BookColors {
    val Parchment = Color(0xFFF3EAD7)
    val ParchmentDeep = Color(0xFFE8DCC2)
    val PaperLight = Color(0xFFFBF5E8)
    val Ink = Color(0xFF2F2418)
    val InkSoft = Color(0xFF6B5A45)
    val Leather = Color(0xFF7A4A2A)
    val LeatherDark = Color(0xFF4E2C17)
    val Gold = Color(0xFFC9A227)
    val GoldSoft = Color(0xFFB8892E)
    val Binding = Color(0xFF3E5B45)
    val Ribbon = Color(0xFFB23A2E)

    val WoodLight = Color(0xFF9A6A3C)
    val WoodMid = Color(0xFF7B4E26)
    val WoodDark = Color(0xFF4F3016)

    val coverPalette = listOf(
        Color(0xFF6B2E2E), // burgundy
        Color(0xFF2E4A3A), // bottle green
        Color(0xFF2B3A5A), // navy
        Color(0xFF5A3A22), // brown leather
        Color(0xFF4A2E4A), // plum
        Color(0xFF3A3A3A), // graphite
        Color(0xFF1F4F55), // teal
    )
}

private val LightColors = lightColorScheme(
    primary = BookColors.Leather,
    onPrimary = Color(0xFFFFF8EC),
    primaryContainer = Color(0xFFEBD3B6),
    onPrimaryContainer = BookColors.LeatherDark,
    secondary = BookColors.GoldSoft,
    onSecondary = Color(0xFF2A1A0C),
    secondaryContainer = Color(0xFFF1E0B8),
    onSecondaryContainer = Color(0xFF3D2A08),
    tertiary = BookColors.Binding,
    onTertiary = Color.White,
    background = BookColors.Parchment,
    onBackground = BookColors.Ink,
    surface = BookColors.PaperLight,
    onSurface = BookColors.Ink,
    surfaceVariant = BookColors.ParchmentDeep,
    onSurfaceVariant = BookColors.InkSoft,
    surfaceContainer = Color(0xFFF0E5CF),
    surfaceContainerLow = Color(0xFFF6EEDD),
    surfaceContainerHigh = Color(0xFFEBDFC6),
    surfaceContainerHighest = Color(0xFFE5D8BC),
    outline = Color(0xFFB8A282),
    outlineVariant = Color(0xFFD9C8A8),
    error = Color(0xFFA03A2C),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFD9A86C),
    onPrimary = Color(0xFF2A1A0C),
    primaryContainer = Color(0xFF5A3A20),
    onPrimaryContainer = Color(0xFFF5DDB9),
    secondary = Color(0xFFC9A24A),
    onSecondary = Color(0xFF2A1E05),
    secondaryContainer = Color(0xFF4A3A14),
    onSecondaryContainer = Color(0xFFF1E0B8),
    tertiary = Color(0xFF8DB59A),
    background = Color(0xFF1C1712),
    onBackground = Color(0xFFEADCC4),
    surface = Color(0xFF241E18),
    onSurface = Color(0xFFEADCC4),
    surfaceVariant = Color(0xFF3A3027),
    onSurfaceVariant = Color(0xFFCDBB9E),
    surfaceContainer = Color(0xFF2A231C),
    surfaceContainerLow = Color(0xFF221C16),
    surfaceContainerHigh = Color(0xFF322A22),
    surfaceContainerHighest = Color(0xFF3A3128),
    outline = Color(0xFF8A7860),
    outlineVariant = Color(0xFF4A3F33),
)

private fun Typography.serif(): Typography {
    fun TextStyle.s() = copy(fontFamily = FontFamily.Serif)
    return copy(
        displayLarge = displayLarge.s(), displayMedium = displayMedium.s(), displaySmall = displaySmall.s(),
        headlineLarge = headlineLarge.s(), headlineMedium = headlineMedium.s(), headlineSmall = headlineSmall.s(),
        titleLarge = titleLarge.s(), titleMedium = titleMedium.s(), titleSmall = titleSmall.s(),
        bodyLarge = bodyLarge.s(), bodyMedium = bodyMedium.s(), bodySmall = bodySmall.s(),
        labelLarge = labelLarge.s(), labelMedium = labelMedium.s(), labelSmall = labelSmall.s(),
    )
}

@Composable
fun BookNookTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = Typography().serif(),
        content = content,
    )
}
