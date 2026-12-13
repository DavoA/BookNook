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

enum class ReaderTheme(val title: String, val background: Color, val text: Color, val isDark: Boolean) {
    PAPER("Бумага", Color(0xFFF5ECD7), Color(0xFF2E2418), false),
    SEPIA("Сепия", Color(0xFFE6D3AE), Color(0xFF45301B), false),
    WHITE("Белая", Color(0xFFFFFFFF), Color(0xFF1F1F1F), false),
    NIGHT("Ночь", Color(0xFF1B1611), Color(0xFFC9B999), true),
    BLACK("Чёрная", Color(0xFF000000), Color(0xFF9E9A92), true),
}

enum class ReaderFont(val title: String) {
    LITERATA("Literata"),
    LORA("Lora"),
    PLAYFAIR("Playfair"),
    SERIF("Системный"),
    SANS("Без засечек");

    val family: FontFamily
        get() = when (this) {
            LITERATA -> com.davoa.booknook.ui.theme.AppFonts.literata
            LORA -> com.davoa.booknook.ui.theme.AppFonts.lora
            PLAYFAIR -> com.davoa.booknook.ui.theme.AppFonts.playfair
            SERIF -> FontFamily.Serif
            SANS -> FontFamily.SansSerif
        }
}

enum class ReadMode(val title: String) {
    PAGE("Листание"),
    SCROLL("Прокрутка"),
}

data class ReaderSettings(
    val fontSize: Float = 19f,
    val lineHeight: Float = 1.5f,
    val margin: Int = 22,
    val font: ReaderFont = ReaderFont.LITERATA,
    val theme: ReaderTheme = ReaderTheme.PAPER,
    val mode: ReadMode = ReadMode.PAGE,
    val justify: Boolean = true,
    val indent: Boolean = true,
    val keepScreenOn: Boolean = true,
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
    }
}
