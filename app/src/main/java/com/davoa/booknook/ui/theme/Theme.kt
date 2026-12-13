package com.davoa.booknook.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.davoa.booknook.data.AppTheme

object BookColors {
    val Gold = Color(0xFFE2BE6A)

    val WoodLight = Color(0xFF8E5E32)
    val WoodMid = Color(0xFF6A4220)
    val WoodDark = Color(0xFF3A230F)

    val coverPalette = listOf(
        Color(0xFF5E1F1A), Color(0xFF243F31), Color(0xFF1F2C47), Color(0xFF4A2E18),
        Color(0xFF3D2240), Color(0xFF173E42), Color(0xFF2B2B2B),
    )
}

/** Everything that defines one look of the app. */
data class BookPalette(
    val name: String,
    val paperTop: Color,
    val paperBottom: Color,
    val stain: Color,
    val fiber: Color,
    val edge: Color,
    /** Main text. */
    val ink: Color,
    /** Secondary text (authors, captions). */
    val inkSoft: Color,
    /** Red initials and accents. */
    val rubric: Color,
    val gold: Color,
    val goldLight: Color,
    val goldDark: Color,
    val card: Color,
    val cardEdge: Color,
    val leather: Color,
    val leatherDark: Color,
    /** Text/icons on leather (nav bar, switches). */
    val onLeather: Color,
    val isDark: Boolean,
) {
    val goldBrush: Brush
        get() = Brush.linearGradient(listOf(goldDark, goldLight, gold, goldLight.copy(alpha = 0.95f), goldDark))
}

/** Black velvet and gold leaf. */
val FolioPalette = BookPalette(
    name = "Фолиант",
    paperTop = Color(0xFF16120E),
    paperBottom = Color(0xFF080706),
    stain = Color(0xFF2E2216),
    fiber = Color(0xFFD8B878),
    edge = Color.Black,
    ink = Color(0xFFF3E9D4),
    inkSoft = Color(0xFFB8A684),
    rubric = Color(0xFFE0674F),
    gold = Color(0xFFE2BE6A),
    goldLight = Color(0xFFFFEAB0),
    goldDark = Color(0xFF9A7426),
    card = Color(0xFF1B1611),
    cardEdge = Color(0xFF5A4524),
    leather = Color(0xFF2B1F15),
    leatherDark = Color(0xFF120C08),
    onLeather = Color(0xFFF3E2B8),
    isDark = true,
)

/** Old library: bottle-green leather and brass. */
val EmeraldPalette = BookPalette(
    name = "Изумруд",
    paperTop = Color(0xFF10211A),
    paperBottom = Color(0xFF06100C),
    stain = Color(0xFF0C2E21),
    fiber = Color(0xFFCBDDB8),
    edge = Color.Black,
    ink = Color(0xFFF1EAD6),
    inkSoft = Color(0xFFA9B89F),
    rubric = Color(0xFFE88A66),
    gold = Color(0xFFDDB963),
    goldLight = Color(0xFFF9E6A6),
    goldDark = Color(0xFF8E6E22),
    card = Color(0xFF132820),
    cardEdge = Color(0xFF3E5E44),
    leather = Color(0xFF1C4031),
    leatherDark = Color(0xFF0B2018),
    onLeather = Color(0xFFF3E6C0),
    isDark = true,
)

/** Oxblood leather and gold. */
val BordeauxPalette = BookPalette(
    name = "Бордо",
    paperTop = Color(0xFF200F0F),
    paperBottom = Color(0xFF0D0505),
    stain = Color(0xFF3E1414),
    fiber = Color(0xFFE3B6A4),
    edge = Color.Black,
    ink = Color(0xFFF5E8D8),
    inkSoft = Color(0xFFC3A797),
    rubric = Color(0xFFF2B05E),
    gold = Color(0xFFE6C274),
    goldLight = Color(0xFFFFEDB8),
    goldDark = Color(0xFF9C7428),
    card = Color(0xFF2A1313),
    cardEdge = Color(0xFF6E2E26),
    leather = Color(0xFF55191A),
    leatherDark = Color(0xFF2A0B0B),
    onLeather = Color(0xFFF6E3C0),
    isDark = true,
)

/** Night sky: ink-blue cloth and silver-gold. */
val MidnightPalette = BookPalette(
    name = "Полночь",
    paperTop = Color(0xFF111729),
    paperBottom = Color(0xFF070A14),
    stain = Color(0xFF16203E),
    fiber = Color(0xFFC6CDE6),
    edge = Color.Black,
    ink = Color(0xFFEDEAF2),
    inkSoft = Color(0xFFA5A9BE),
    rubric = Color(0xFFE9A15C),
    gold = Color(0xFFE0C27A),
    goldLight = Color(0xFFFFEDC0),
    goldDark = Color(0xFF8F7232),
    card = Color(0xFF151C33),
    cardEdge = Color(0xFF3A4670),
    leather = Color(0xFF1E2A52),
    leatherDark = Color(0xFF0C1230),
    onLeather = Color(0xFFF0E4C4),
    isDark = true,
)

/** Light: aged parchment, iron-gall ink, red rubrics. */
val ParchmentPalette = BookPalette(
    name = "Пергамент",
    paperTop = Color(0xFFF3E7C9),
    paperBottom = Color(0xFFE4CFA2),
    stain = Color(0xFF9C6B2E),
    fiber = Color(0xFF7A5A32),
    edge = Color(0xFF5A3512),
    ink = Color(0xFF22160B),
    inkSoft = Color(0xFF5E4628),
    rubric = Color(0xFF9A2617),
    gold = Color(0xFFA88228),
    goldLight = Color(0xFFE2C06A),
    goldDark = Color(0xFF6E5014),
    card = Color(0xFFF8EFD8),
    cardEdge = Color(0xFFB4935A),
    leather = Color(0xFF4E2C17),
    leatherDark = Color(0xFF2A170B),
    onLeather = Color(0xFFF6E3B8),
    isDark = false,
)

fun paletteFor(theme: AppTheme, systemDark: Boolean): BookPalette = when (theme) {
    AppTheme.SYSTEM -> if (systemDark) FolioPalette else ParchmentPalette
    AppTheme.FOLIO -> FolioPalette
    AppTheme.EMERALD -> EmeraldPalette
    AppTheme.BORDEAUX -> BordeauxPalette
    AppTheme.MIDNIGHT -> MidnightPalette
    AppTheme.PARCHMENT -> ParchmentPalette
}

val LocalBookPalette = staticCompositionLocalOf { FolioPalette }

private fun schemeFor(p: BookPalette): ColorScheme {
    val bg = p.paperBottom
    fun mix(f: Float) = lerp(p.card, p.ink, f)
    return if (p.isDark) {
        darkColorScheme(
            primary = p.gold,
            onPrimary = p.leatherDark,
            primaryContainer = lerp(p.leather, p.gold, 0.22f),
            onPrimaryContainer = p.goldLight,
            secondary = p.gold,
            onSecondary = p.leatherDark,
            secondaryContainer = lerp(p.card, p.gold, 0.16f),
            onSecondaryContainer = p.goldLight,
            tertiary = p.rubric,
            onTertiary = p.leatherDark,
            background = bg,
            onBackground = p.ink,
            surface = p.card,
            onSurface = p.ink,
            surfaceVariant = mix(0.08f),
            onSurfaceVariant = p.inkSoft,
            surfaceContainerLowest = lerp(bg, p.card, 0.3f),
            surfaceContainerLow = mix(0.03f),
            surfaceContainer = mix(0.05f),
            surfaceContainerHigh = mix(0.08f),
            surfaceContainerHighest = mix(0.11f),
            inverseSurface = p.ink,
            inverseOnSurface = p.card,
            outline = lerp(p.card, p.inkSoft, 0.55f),
            outlineVariant = lerp(p.card, p.inkSoft, 0.25f),
            error = p.rubric,
        )
    } else {
        lightColorScheme(
            primary = p.rubric,
            onPrimary = p.card,
            primaryContainer = lerp(p.card, p.rubric, 0.15f),
            onPrimaryContainer = p.ink,
            secondary = p.gold,
            onSecondary = p.ink,
            secondaryContainer = lerp(p.card, p.gold, 0.25f),
            onSecondaryContainer = p.ink,
            tertiary = Color(0xFF34503C),
            onTertiary = p.card,
            background = p.paperTop,
            onBackground = p.ink,
            surface = p.card,
            onSurface = p.ink,
            surfaceVariant = lerp(p.card, p.paperBottom, 0.6f),
            onSurfaceVariant = p.inkSoft,
            surfaceContainerLowest = Color(0xFFFCF6E6),
            surfaceContainerLow = lerp(p.card, p.paperBottom, 0.25f),
            surfaceContainer = lerp(p.card, p.paperBottom, 0.4f),
            surfaceContainerHigh = lerp(p.card, p.paperBottom, 0.55f),
            surfaceContainerHighest = lerp(p.card, p.paperBottom, 0.75f),
            outline = lerp(p.card, p.inkSoft, 0.55f),
            outlineVariant = lerp(p.card, p.inkSoft, 0.25f),
            error = p.rubric,
        )
    }
}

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
fun BookNookTheme(theme: AppTheme = AppTheme.SYSTEM, content: @Composable () -> Unit) {
    val palette = paletteFor(theme, isSystemInDarkTheme())
    CompositionLocalProvider(LocalBookPalette provides palette) {
        MaterialTheme(
            colorScheme = schemeFor(palette),
            typography = bookTypography(),
            shapes = BookShapes,
        ) {
            val view = LocalView.current
            SideEffect {
                val window = (view.context as? Activity)?.window ?: return@SideEffect
                val c = WindowCompat.getInsetsController(window, view)
                c.isAppearanceLightStatusBars = !palette.isDark
                c.isAppearanceLightNavigationBars = !palette.isDark
            }
            // Every Text without an explicit colour gets the palette's ink, never system black.
            CompositionLocalProvider(LocalContentColor provides palette.ink, content = content)
        }
    }
}
