@file:OptIn(ExperimentalTextApi::class)

package com.davoa.booknook.ui.theme

import android.content.res.AssetManager
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight

/**
 * Book fonts (Lora, Playfair Display, Literata). The TTF files are downloaded from
 * Google Fonts by the CI build into assets/fonts; if any is missing we fall back to system serif.
 */
object AppFonts {
    var lora: FontFamily = FontFamily.Serif
        private set
    var playfair: FontFamily = FontFamily.Serif
        private set
    var literata: FontFamily = FontFamily.Serif
        private set

    private val weights = listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

    fun init(assets: AssetManager) {
        val files = runCatching { assets.list("fonts")?.toSet() }.getOrNull().orEmpty()

        fun family(regular: String, italic: String): FontFamily? {
            if (regular !in files) return null
            val fonts = ArrayList<Font>()
            for (w in weights) {
                fonts += Font("fonts/$regular", assets, w, FontStyle.Normal)
                if (italic in files) fonts += Font("fonts/$italic", assets, w, FontStyle.Italic)
            }
            return runCatching { FontFamily(fonts) }.getOrNull()
        }

        family("Lora.ttf", "Lora-Italic.ttf")?.let { lora = it }
        family("PlayfairDisplay.ttf", "PlayfairDisplay-Italic.ttf")?.let { playfair = it }
        family("Literata.ttf", "Literata-Italic.ttf")?.let { literata = it }
    }
}
