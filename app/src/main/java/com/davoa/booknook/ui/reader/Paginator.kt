package com.davoa.booknook.ui.reader

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.davoa.booknook.data.ReaderTheme
import com.davoa.booknook.ui.components.parchment
import com.davoa.booknook.ui.theme.AppFonts
import com.davoa.booknook.data.ReaderSettings
import com.davoa.booknook.data.model.Block
import com.davoa.booknook.data.model.Heading
import com.davoa.booknook.data.model.Img
import com.davoa.booknook.data.model.Para

data class ReaderStyles(
    val body: TextStyle,
    val heading: TextStyle,
    val subheading: TextStyle,
    val initial: SpanStyle,
    val ornament: SpanStyle,
) {
    fun forBlock(b: Block): TextStyle = when (b) {
        is Heading -> if (b.level >= 3) subheading else heading
        else -> body
    }
}

fun readerStyles(s: ReaderSettings, language: String = "ru"): ReaderStyles {
    val body = TextStyle(
        color = s.theme.text,
        fontSize = s.fontSize.sp,
        lineHeight = (s.fontSize * s.lineHeight).sp,
        fontFamily = s.font.family,
        textAlign = if (s.justify) TextAlign.Justify else TextAlign.Start,
        textIndent = if (s.indent) TextIndent(firstLine = (s.fontSize * 1.4f).sp) else TextIndent.None,
        // Real hyphenation instead of huge gaps between words in justified text
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Paragraph,
        localeList = LocaleList(language),
    )
    val heading = body.copy(
        color = s.theme.accent,
        fontFamily = AppFonts.cormorant,
        fontSize = (s.fontSize * 1.45f).sp,
        lineHeight = (s.fontSize * 1.45f * 1.25f).sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        textIndent = TextIndent.None,
        hyphens = Hyphens.None,
        lineBreak = LineBreak.Heading,
    )
    val sub = heading.copy(
        fontSize = (s.fontSize * 1.15f).sp,
        lineHeight = (s.fontSize * 1.15f * 1.3f).sp,
    )
    val initial = SpanStyle(
        color = s.theme.accent,
        fontFamily = AppFonts.cormorant,
        fontWeight = FontWeight.Bold,
        fontSize = (s.fontSize * 2.3f).sp,
    )
    val ornament = SpanStyle(
        color = s.theme.accent.copy(alpha = 0.75f),
        fontSize = (s.fontSize * 1.1f).sp,
        fontWeight = FontWeight.Normal,
    )
    return ReaderStyles(body, heading, sub, initial, ornament)
}

/** Parchment texture for the reading page (only for textured themes). */
fun Modifier.readerPaper(theme: ReaderTheme): Modifier = if (!theme.textured) this else parchment(
    top = theme.background,
    bottom = theme.background.copy(
        red = theme.background.red * (if (theme.isDark) 0.6f else 0.93f),
        green = theme.background.green * (if (theme.isDark) 0.6f else 0.91f),
        blue = theme.background.blue * (if (theme.isDark) 0.6f else 0.86f),
    ),
    stain = if (theme.isDark) Color(0xFF5A3A1A) else Color(0xFF9C6B2E),
    fiber = if (theme.isDark) Color(0xFFC9A46A) else Color(0xFF7A5A32),
    edge = if (theme.isDark) Color.Black else Color(0xFF5A3512),
    dark = theme.isDark,
    seed = 13,
)

fun Block.annotated(): AnnotatedString = when (this) {
    is Heading -> AnnotatedString(text)
    is Img -> AnnotatedString("")
    is Para -> buildAnnotatedString {
        spans.forEach { s ->
            if (!s.b && !s.i) {
                append(s.t)
            } else {
                withStyle(
                    SpanStyle(
                        fontWeight = if (s.b) FontWeight.Bold else null,
                        fontStyle = if (s.i) FontStyle.Italic else null,
                    )
                ) { append(s.t) }
            }
        }
    }
}

/** Index of the paragraph that gets the illuminated initial, or -1. */
fun dropCapIndex(blocks: List<Block>): Int = blocks.indexOfFirst { it is Para && it.spans.isNotEmpty() }

/** Text of a block as rendered in the reader: ornamented headings, rubric initial. */
fun readerText(block: Block, styles: ReaderStyles, dropCap: Boolean): AnnotatedString = when (block) {
    is Heading -> buildAnnotatedString {
        if (block.level < 3) {
            withStyle(styles.ornament) { append("❦") }
            append("\n")
        }
        append(block.text)
    }

    is Para -> if (!dropCap) block.annotated() else {
        val plain = block.annotated()
        val first = plain.text.indexOfFirst { it.isLetterOrDigit() }
        if (first < 0) plain else buildAnnotatedString {
            append(plain.subSequence(0, first))
            withStyle(styles.initial) { append(plain.text[first]) }
            append(plain.subSequence(first + 1, plain.length))
        }
    }

    is Img -> AnnotatedString("")
}

sealed interface PageItem {
    val blockIndex: Int
    val topSpacing: Float

    data class TextPart(
        val text: AnnotatedString,
        val style: TextStyle,
        override val topSpacing: Float,
        override val blockIndex: Int,
    ) : PageItem

    data class ImagePart(
        val path: String,
        val height: Float,
        override val topSpacing: Float,
        override val blockIndex: Int,
    ) : PageItem
}

data class Page(val items: List<PageItem>) {
    val firstBlock: Int get() = items.firstOrNull()?.blockIndex ?: 0
}

/** Splits a chapter into screen-sized pages by measuring every paragraph line by line. */
object Paginator {

    fun paginate(
        blocks: List<Block>,
        measurer: TextMeasurer,
        styles: ReaderStyles,
        widthPx: Int,
        heightPx: Int,
        paraSpacing: Float,
        headingSpacing: Float,
    ): List<Page> {
        if (widthPx <= 0 || heightPx <= 0) return listOf(Page(emptyList()))
        val pages = ArrayList<Page>()
        var items = ArrayList<PageItem>()
        var used = 0f
        val limit = heightPx * 0.985f

        fun newPage() {
            if (items.isNotEmpty()) pages += Page(items)
            items = ArrayList()
            used = 0f
        }

        val capIndex = dropCapIndex(blocks)
        blocks.forEachIndexed { index, block ->
            when (block) {
                is Img -> {
                    val h = heightPx * 0.5f
                    if (items.isNotEmpty() && used + paraSpacing + h > limit) newPage()
                    val sp = if (items.isEmpty()) 0f else paraSpacing
                    items += PageItem.ImagePart(block.path, h, sp, index)
                    used += sp + h
                }

                else -> {
                    val isHeading = block is Heading
                    val style = styles.forBlock(block)
                    val text = readerText(block, styles, index == capIndex)
                    if (text.isEmpty()) return@forEachIndexed
                    // Don't leave a heading stranded at the bottom of a page
                    if (isHeading && items.isNotEmpty() && used > limit * 0.7f) newPage()

                    val layout = measurer.measure(
                        text = text,
                        style = style,
                        constraints = Constraints(maxWidth = widthPx),
                    )
                    val lineCount = layout.lineCount
                    var start = 0
                    var first = true
                    while (start < lineCount) {
                        val spacing = when {
                            items.isEmpty() -> 0f
                            isHeading -> headingSpacing
                            else -> paraSpacing
                        }
                        val available = limit - used - spacing
                        val top = layout.getLineTop(start)
                        var end = start - 1
                        while (end + 1 < lineCount && layout.getLineBottom(end + 1) - top <= available) end++
                        if (end < start) {
                            if (items.isNotEmpty()) {
                                newPage()
                                continue
                            }
                            end = start // a single line taller than the page: place it anyway
                        }
                        val s = layout.getLineStart(start)
                        val e = layout.getLineEnd(end)
                        val partStyle = if (first) style else style.copy(textIndent = TextIndent.None)
                        var part = text.subSequence(s, e)
                        // The page ends inside a hyphenated word: draw the hyphen ourselves
                        if (end + 1 < lineCount && e in 1 until text.length &&
                            text[e - 1].isLetter() && text[e].isLetter()
                        ) {
                            part = part + AnnotatedString("-")
                        }
                        items += PageItem.TextPart(part, partStyle, spacing, index)
                        used += spacing + (layout.getLineBottom(end) - top)
                        first = false
                        start = end + 1
                        if (start < lineCount) newPage()
                    }
                }
            }
        }
        newPage()
        if (pages.isEmpty()) pages += Page(emptyList())
        return pages
    }

    /** Page that should be shown for a saved block position. */
    fun pageFor(pages: List<Page>, block: Int): Int {
        if (pages.isEmpty()) return 0
        if (block == CHAPTER_END) return pages.lastIndex
        val exact = pages.indexOfFirst { it.firstBlock == block }
        if (exact >= 0) return exact
        return pages.indexOfLast { it.firstBlock < block }.coerceAtLeast(0)
    }
}
