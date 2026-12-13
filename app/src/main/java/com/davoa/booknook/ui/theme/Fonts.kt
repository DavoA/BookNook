@file:OptIn(ExperimentalTextApi::class)

package com.davoa.booknook.ui.theme

import android.content.res.AssetManager
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight

/**
 * Old-book fonts downloaded by CI into assets/fonts (see .github/fetch_fonts.py):
 *  - Cormorant Garamond — display / headings (Garamond-style, Cyrillic)
 *  - EB Garamond        — UI and reading text
 *  - Old Standard       — 19th-century book face, Russian classics feel
 *  - Literata, Lora     — modern reading alternatives
 * Anything missing falls back to the system serif.
 */
object AppFonts {
    var cormorant: FontFamily = FontFamily.Serif
        private set
    var garamond: FontFamily = FontFamily.Serif
        private set
    var oldStandard: FontFamily = FontFamily.Serif
        private set
    var literata: FontFamily = FontFamily.Serif
        private set
    var lora: FontFamily = FontFamily.Serif
        private set

    private val weights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

    fun init(assets: AssetManager) {
        val files = runCatching { assets.list("fonts")?.toSet() }.getOrNull().orEmpty()

        fun family(name: String): FontFamily? {
            val regular = "$name.ttf"
            if (regular !in files) return null
            val bold = "$name-Bold.ttf".takeIf { it in files }
            val italic = "$name-Italic.ttf".takeIf { it in files }
            val fonts = ArrayList<Font>()
            for (w in weights) {
                val file = if (bold != null && w.weight >= 600) bold else regular
                fonts += Font("fonts/$file", assets, w, FontStyle.Normal)
                if (italic != null) fonts += Font("fonts/$italic", assets, w, FontStyle.Italic)
            }
            return runCatching { FontFamily(fonts) }.getOrNull()
        }

        family("CormorantGaramond")?.let { cormorant = it }
        family("EBGaramond")?.let { garamond = it }
        family("OldStandard")?.let { oldStandard = it }
        family("Literata")?.let { literata = it }
        family("Lora")?.let { lora = it }
    }
}
