package com.davoa.booknook.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ReaderTheme(
    val title: String,
    val background: Color,
    val text: Color,
    val accent: Color,
    val isDark: Boolean,
    val textured: Boolean,
) {
    PARCHMENT("Пергамент", Color(0xFFEEDFBC), Color(0xFF2A1B0E), Color(0xFF8B2316), false, true),
    SEPIA("Сепия", Color(0xFFE4CFA4), Color(0xFF3F2A15), Color(0xFF7A2A16), false, true),
    PAPER("Бумага", Color(0xFFF8F2E4), Color(0xFF26201A), Color(0xFF8B2316), false, false),
    FOLIO("Фолиант", Color(0xFF17110B), Color(0xFFDCC9A2), Color(0xFFD4AF5A), true, true),
    BLACK("Чёрная", Color(0xFF000000), Color(0xFFA39C8E), Color(0xFFB8964A), true, false),
}

enum class ReaderFont(val title: String) {
    GARAMOND("Garamond"),
    OLD_STANDARD("Old Standard"),
    CORMORANT("Cormorant"),
    LITERATA("Literata"),
    LORA("Lora"),
    SANS("Без засечек");

    val family: FontFamily
        get() = when (this) {
            GARAMOND -> com.davoa.booknook.ui.theme.AppFonts.garamond
            OLD_STANDARD -> com.davoa.booknook.ui.theme.AppFonts.oldStandard
            CORMORANT -> com.davoa.booknook.ui.theme.AppFonts.cormorant
            LITERATA -> com.davoa.booknook.ui.theme.AppFonts.literata
            LORA -> com.davoa.booknook.ui.theme.AppFonts.lora
            SANS -> FontFamily.SansSerif
        }
}

enum class AppTheme(val title: String) {
    SYSTEM("Авто"),
    FOLIO("Фолиант"),
    EMERALD("Изумруд"),
    BORDEAUX("Бордо"),
    MIDNIGHT("Полночь"),
    PARCHMENT("Пергамент"),
}

enum class PageAnim(val title: String) {
    COVER("Наложение"),
    SLIDE("Сдвиг"),
    NONE("Без анимации"),
}

enum class ReadMode(val title: String) {
    PAGE("Листание"),
    SCROLL("Прокрутка"),
}

data class ReaderSettings(
    val fontSize: Float = 20f,
    val lineHeight: Float = 1.5f,
    val margin: Int = 22,
    val font: ReaderFont = ReaderFont.GARAMOND,
    val theme: ReaderTheme = ReaderTheme.PARCHMENT,
    val mode: ReadMode = ReadMode.PAGE,
    val justify: Boolean = true,
    val indent: Boolean = true,
    val keepScreenOn: Boolean = true,
    val appTheme: AppTheme = AppTheme.SYSTEM,
    val pageAnim: PageAnim = PageAnim.COVER,
)

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {
    private object K {
        val fontSize = floatPreferencesKey("font_size")
        val lineHeight = floatPreferencesKey("line_height")
        val margin = intPreferencesKey("margin")
        val font = stringPreferencesKey("font")
        val theme = stringPreferencesKey("theme")
        val mode = stringPreferencesKey("mode")
        val justify = booleanPreferencesKey("justify")
        val indent = booleanPreferencesKey("indent")
        val keepScreenOn = booleanPreferencesKey("keep_screen_on")
        val appTheme = stringPreferencesKey("app_theme")
        val pageAnim = stringPreferencesKey("page_anim")
    }

    val flow: Flow<ReaderSettings> = context.dataStore.data.map { read(it) }

    suspend fun update(transform: (ReaderSettings) -> ReaderSettings) {
        context.dataStore.edit { prefs -> write(prefs, transform(read(prefs))) }
    }

    private fun read(p: Preferences): ReaderSettings {
        val d = ReaderSettings()
        return ReaderSettings(
            fontSize = p[K.fontSize] ?: d.fontSize,
            lineHeight = p[K.lineHeight] ?: d.lineHeight,
            margin = p[K.margin] ?: d.margin,
            font = p[K.font]?.let { n -> ReaderFont.entries.firstOrNull { it.name == n } } ?: d.font,
            theme = p[K.theme]?.let { n -> ReaderTheme.entries.firstOrNull { it.name == n } } ?: d.theme,
            mode = p[K.mode]?.let { n -> ReadMode.entries.firstOrNull { it.name == n } } ?: d.mode,
            justify = p[K.justify] ?: d.justify,
            indent = p[K.indent] ?: d.indent,
            keepScreenOn = p[K.keepScreenOn] ?: d.keepScreenOn,
            pageAnim = p[K.pageAnim]?.let { n -> PageAnim.entries.firstOrNull { it.name == n } } ?: d.pageAnim,
            appTheme = p[K.appTheme]?.let { n -> AppTheme.entries.firstOrNull { it.name == n } } ?: d.appTheme,
        )
    }

    private fun write(p: MutablePreferences, s: ReaderSettings) {
        p[K.fontSize] = s.fontSize
        p[K.lineHeight] = s.lineHeight
        p[K.margin] = s.margin
        p[K.font] = s.font.name
        p[K.theme] = s.theme.name
        p[K.mode] = s.mode.name
        p[K.justify] = s.justify
        p[K.indent] = s.indent
        p[K.keepScreenOn] = s.keepScreenOn
        p[K.appTheme] = s.appTheme.name
        p[K.pageAnim] = s.pageAnim.name
    }
}
