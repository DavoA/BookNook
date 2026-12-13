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
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import com.davoa.booknook.data.ReaderSettings
import com.davoa.booknook.data.model.Block
import com.davoa.booknook.data.model.Heading
import com.davoa.booknook.data.model.Img
import com.davoa.booknook.data.model.Para

data class ReaderStyles(val body: TextStyle, val heading: TextStyle, val subheading: TextStyle) {
    fun forBlock(b: Block): TextStyle = when (b) {
        is Heading -> if (b.level >= 3) subheading else heading
        else -> body
    }
}

fun readerStyles(s: ReaderSettings): ReaderStyles {
    val body = TextStyle(
        color = s.theme.text,
        fontSize = s.fontSize.sp,
        lineHeight = (s.fontSize * s.lineHeight).sp,
        fontFamily = s.font.family,
        textAlign = if (s.justify) TextAlign.Justify else TextAlign.Start,
        textIndent = if (s.indent) TextIndent(firstLine = (s.fontSize * 1.4f).sp) else TextIndent.None,
    )
    val heading = body.copy(
        fontSize = (s.fontSize * 1.3f).sp,
        lineHeight = (s.fontSize * 1.3f * 1.3f).sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        textIndent = TextIndent.None,
    )
    val sub = heading.copy(
        fontSize = (s.fontSize * 1.08f).sp,
        lineHeight = (s.fontSize * 1.08f * 1.35f).sp,
    )
    return ReaderStyles(body, heading, sub)
}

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
                    val text = block.annotated()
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
                        items += PageItem.TextPart(text.subSequence(s, e), partStyle, spacing, index)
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
