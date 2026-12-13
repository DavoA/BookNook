package com.davoa.booknook.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object BookColors {
    val Gold = Color(0xFFD4AF5A)
    val GoldDeep = Color(0xFFB08A3A)
    val Ribbon = Color(0xFFB23A2E)

    val WoodLight = Color(0xFFA0703F)
    val WoodMid = Color(0xFF7B4E26)
    val WoodDark = Color(0xFF4A2C12)

    val coverPalette = listOf(
        Color(0xFF6B2E2E), // burgundy
        Color(0xFF2E4A3A), // bottle green
        Color(0xFF2B3A5A), // navy
        Color(0xFF5A3A22), // brown leather
        Color(0xFF4A2E4A), // plum
        Color(0xFF1F4F55), // teal
        Color(0xFF3B3B3B), // graphite
    )
}

/** Extra colours that Material's scheme has no slot for. */
data class BookPalette(
    val paperTop: Color,
    val paperBottom: Color,
    val speck: Color,
    val vignette: Color,
    val wall: Color,
    val card: Color,
    val gold: Color,
    val isDark: Boolean,
)

val LocalBookPalette = staticCompositionLocalOf {
    BookPalette(
        Color(0xFFF6EEDC), Color(0xFFEADCC0), Color(0xFF8B6B42), Color(0xFF6B4A2A),
        Color(0xFFE4D3B3), Color(0xFFFBF5E8), BookColors.GoldDeep, false,
    )
}

private val LightPalette = BookPalette(
    paperTop = Color(0xFFF7EFDD),
    paperBottom = Color(0xFFEBDDC1),
    speck = Color(0xFF8B6B42),
    vignette = Color(0xFF6B4A2A),
    wall = Color(0xFFE2D0AE),
    card = Color(0xFFFCF7EC),
    gold = BookColors.GoldDeep,
    isDark = false,
)

private val DarkPalette = BookPalette(
    paperTop = Color(0xFF2A2018),
    paperBottom = Color(0xFF15100C),
    speck = Color(0xFFD9B98A),
    vignette = Color(0xFF000000),
    wall = Color(0xFF1E1610),
    card = Color(0xFF2B221A),
    gold = BookColors.Gold,
    isDark = true,
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF7A4A2A),
    onPrimary = Color(0xFFFFF8EC),
    primaryContainer = Color(0xFFEBD3B6),
    onPrimaryContainer = Color(0xFF4E2C17),
    secondary = BookColors.GoldDeep,
    onSecondary = Color(0xFF2A1A0C),
    secondaryContainer = Color(0xFFF1E0B8),
    onSecondaryContainer = Color(0xFF3D2A08),
    tertiary = Color(0xFF3E5B45),
    onTertiary = Color.White,
    background = Color(0xFFF3EAD7),
    onBackground = Color(0xFF2F2418),
    surface = Color(0xFFFBF5E8),
    onSurface = Color(0xFF2F2418),
    surfaceVariant = Color(0xFFE8DCC2),
    onSurfaceVariant = Color(0xFF6B5A45),
    surfaceContainerLowest = Color(0xFFFFFBF3),
    surfaceContainerLow = Color(0xFFF8F0E0),
    surfaceContainer = Color(0xFFF2E8D3),
    surfaceContainerHigh = Color(0xFFECE0C8),
    surfaceContainerHighest = Color(0xFFE5D7BB),
    outline = Color(0xFFB8A282),
    outlineVariant = Color(0xFFDCCBAB),
    error = Color(0xFFA03A2C),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE0B57A),
    onPrimary = Color(0xFF2A1A0C),
    primaryContainer = Color(0xFF5A3A20),
    onPrimaryContainer = Color(0xFFF5DDB9),
    secondary = BookColors.Gold,
    onSecondary = Color(0xFF2A1E05),
    secondaryContainer = Color(0xFF4A3A14),
    onSecondaryContainer = Color(0xFFF1E0B8),
    tertiary = Color(0xFF8DB59A),
    background = Color(0xFF1A140F),
    onBackground = Color(0xFFEFE2CA),
    surface = Color(0xFF221A14),
    onSurface = Color(0xFFEFE2CA),
    surfaceVariant = Color(0xFF3A3027),
    onSurfaceVariant = Color(0xFFC9B79A),
    surfaceContainerLowest = Color(0xFF130E0A),
    surfaceContainerLow = Color(0xFF1F1812),
    surfaceContainer = Color(0xFF261E17),
    surfaceContainerHigh = Color(0xFF30271F),
    surfaceContainerHighest = Color(0xFF3A3027),
    outline = Color(0xFF8A7860),
    outlineVariant = Color(0xFF473B2F),
    error = Color(0xFFE8907E),
)

private fun bookTypography(): Typography {
    val base = Typography()
    val display = AppFonts.playfair
    val text = AppFonts.lora
    fun TextStyle.d(weight: FontWeight = FontWeight.SemiBold) = copy(fontFamily = display, fontWeight = weight)
    fun TextStyle.t() = copy(fontFamily = text)
    return base.copy(
        displayLarge = base.displayLarge.d(), displayMedium = base.displayMedium.d(), displaySmall = base.displaySmall.d(),
        headlineLarge = base.headlineLarge.d().copy(fontSize = 34.sp, lineHeight = 40.sp),
        headlineMedium = base.headlineMedium.d(),
        headlineSmall = base.headlineSmall.d(),
        titleLarge = base.titleLarge.d(),
        titleMedium = base.titleMedium.t().copy(fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.t().copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.t(), bodyMedium = base.bodyMedium.t(), bodySmall = base.bodySmall.t(),
        labelLarge = base.labelLarge.t(), labelMedium = base.labelMedium.t(), labelSmall = base.labelSmall.t(),
    )
}

@Composable
fun BookNookTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalBookPalette provides if (dark) DarkPalette else LightPalette) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = bookTypography(),
            content = content,
        )
    }
}
