package com.davoa.booknook.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape

object BookColors {
    val Gold = Color(0xFFD4AF5A)

    val WoodLight = Color(0xFF8E5E32)
    val WoodMid = Color(0xFF6A4220)
    val WoodDark = Color(0xFF3A230F)

    val coverPalette = listOf(
        Color(0xFF5E1F1A), // oxblood
        Color(0xFF243F31), // forest
        Color(0xFF1F2C47), // midnight
        Color(0xFF4A2E18), // saddle leather
        Color(0xFF3D2240), // plum
        Color(0xFF173E42), // teal
        Color(0xFF2B2B2B), // graphite
    )
}

/**
 * The "old book" palette. Light = aged parchment with iron-gall ink and red rubrics,
 * dark = a leather-bound folio by candlelight with gold leaf.
 */
data class BookPalette(
    val paperTop: Color,
    val paperBottom: Color,
    val stain: Color,
    val fiber: Color,
    val edge: Color,
    val ink: Color,
    val inkSoft: Color,
    val rubric: Color,
    val gold: Color,
    val goldLight: Color,
    val goldDark: Color,
    val card: Color,
    val cardEdge: Color,
    val leather: Color,
    val isDark: Boolean,
) {
    /** Metallic gold-leaf gradient for headings and ornaments. */
    val goldBrush: Brush
        get() = Brush.linearGradient(listOf(goldDark, goldLight, gold, goldLight.copy(alpha = 0.95f), goldDark))
}

private val Parchment = BookPalette(
    paperTop = Color(0xFFF1E4C3),
    paperBottom = Color(0xFFE3CC9C),
    stain = Color(0xFF9C6B2E),
    fiber = Color(0xFF7A5A32),
    edge = Color(0xFF5A3512),
    ink = Color(0xFF2A1B0E),
    inkSoft = Color(0xFF6B5233),
    rubric = Color(0xFF8B2316),
    gold = Color(0xFFB08A2E),
    goldLight = Color(0xFFE2C06A),
    goldDark = Color(0xFF7A5A16),
    card = Color(0xFFF6ECD2),
    cardEdge = Color(0xFFB4935A),
    leather = Color(0xFF4A2A16),
    isDark = false,
)

private val Folio = BookPalette(
    paperTop = Color(0xFF1C140D),
    paperBottom = Color(0xFF0C0805),
    stain = Color(0xFF5A3A1A),
    fiber = Color(0xFFC9A46A),
    edge = Color(0xFF000000),
    ink = Color(0xFFEBDCB8),
    inkSoft = Color(0xFFB29C76),
    rubric = Color(0xFFCF5A43),
    gold = Color(0xFFD4AF5A),
    goldLight = Color(0xFFF6DE97),
    goldDark = Color(0xFF8C6A22),
    card = Color(0xFF221810),
    cardEdge = Color(0xFF6E5428),
    leather = Color(0xFF2E1D11),
    isDark = true,
)

val LocalBookPalette = staticCompositionLocalOf { Parchment }

private val LightColors = lightColorScheme(
    primary = Color(0xFF7A2418),
    onPrimary = Color(0xFFF8EDD3),
    primaryContainer = Color(0xFFEAD3B0),
    onPrimaryContainer = Color(0xFF4A1A10),
    secondary = Parchment.gold,
    onSecondary = Color(0xFF241806),
    secondaryContainer = Color(0xFFEBD9A9),
    onSecondaryContainer = Color(0xFF3A2808),
    tertiary = Color(0xFF34503C),
    onTertiary = Color(0xFFF8EDD3),
    background = Parchment.paperTop,
    onBackground = Parchment.ink,
    surface = Parchment.card,
    onSurface = Parchment.ink,
    surfaceVariant = Color(0xFFE5D3AE),
    onSurfaceVariant = Parchment.inkSoft,
    surfaceContainerLowest = Color(0xFFFBF4E2),
    surfaceContainerLow = Color(0xFFF4E8CB),
    surfaceContainer = Color(0xFFEEDFBD),
    surfaceContainerHigh = Color(0xFFE8D6B0),
    surfaceContainerHighest = Color(0xFFE1CBA2),
    outline = Color(0xFFA88B5C),
    outlineVariant = Color(0xFFD3BC8F),
    error = Color(0xFF8B2316),
)

private val DarkColors = darkColorScheme(
    primary = Folio.gold,
    onPrimary = Color(0xFF1C1206),
    primaryContainer = Color(0xFF4A3414),
    onPrimaryContainer = Color(0xFFF6DE97),
    secondary = Folio.gold,
    onSecondary = Color(0xFF1C1206),
    secondaryContainer = Color(0xFF3A2A12),
    onSecondaryContainer = Color(0xFFF1DCA6),
    tertiary = Color(0xFF8DB59A),
    background = Folio.paperBottom,
    onBackground = Folio.ink,
    surface = Folio.card,
    onSurface = Folio.ink,
    surfaceVariant = Color(0xFF33271A),
    onSurfaceVariant = Folio.inkSoft,
    surfaceContainerLowest = Color(0xFF0A0704),
    surfaceContainerLow = Color(0xFF1A130C),
    surfaceContainer = Color(0xFF211810),
    surfaceContainerHigh = Color(0xFF2A1F14),
    surfaceContainerHighest = Color(0xFF342718),
    outline = Color(0xFF7A6340),
    outlineVariant = Color(0xFF42331F),
    error = Folio.rubric,
)

private fun bookTypography(): Typography {
    val base = Typography()
    val display = AppFonts.cormorant
    val text = AppFonts.garamond
    fun TextStyle.d(size: Int, line: Int, weight: FontWeight = FontWeight.SemiBold, spacing: Double = 0.0) = copy(
        fontFamily = display, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp,
    )
    fun TextStyle.t(size: Double, line: Int, weight: FontWeight = FontWeight.Normal, spacing: Double = 0.0) = copy(
        fontFamily = text, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp,
    )
    return base.copy(
        displayLarge = base.displayLarge.d(56, 62),
        displayMedium = base.displayMedium.d(46, 52),
        displaySmall = base.displaySmall.d(38, 44),
        headlineLarge = base.headlineLarge.d(40, 44, FontWeight.Bold, 0.3),
        headlineMedium = base.headlineMedium.d(32, 38, FontWeight.Bold),
        headlineSmall = base.headlineSmall.d(27, 32, FontWeight.Bold),
        titleLarge = base.titleLarge.d(25, 30, FontWeight.Bold),
        titleMedium = base.titleMedium.t(17.5, 24, FontWeight.SemiBold),
        titleSmall = base.titleSmall.t(15.5, 21, FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.t(17.5, 26),
        bodyMedium = base.bodyMedium.t(16.0, 23),
        bodySmall = base.bodySmall.t(14.0, 19),
        labelLarge = base.labelLarge.t(15.0, 20, FontWeight.Medium, 0.3),
        labelMedium = base.labelMedium.t(13.5, 18, FontWeight.Medium, 0.4),
        labelSmall = base.labelSmall.t(12.5, 16, FontWeight.Medium, 0.4),
    )
}

private val BookShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@Composable
fun BookNookTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalBookPalette provides if (dark) Folio else Parchment) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = bookTypography(),
            shapes = BookShapes,
            content = content,
        )
    }
}
