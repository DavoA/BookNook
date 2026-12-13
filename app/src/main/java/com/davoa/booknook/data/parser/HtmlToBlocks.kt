package com.davoa.booknook.data.parser

import com.davoa.booknook.data.model.Block
import com.davoa.booknook.data.model.Chapter
import com.davoa.booknook.data.model.Heading
import com.davoa.booknook.data.model.Img
import com.davoa.booknook.data.model.Para
import com.davoa.booknook.data.model.Span
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import java.net.URLDecoder

data class ParsedBook(
    val title: String,
    val author: String,
    val description: String,
    val coverPath: String?,
    val chapters: List<Chapter>,
)

/** Lower-cased tag name without namespace prefix ("dc:title" -> "title"). */
internal fun Element.local(): String = tagName().substringAfter(':').lowercase()

private val WHITESPACE = Regex("[ \\t\\r\\n\\f]+")

internal fun collapse(text: String): String = text.replace(WHITESPACE, " ")

/** Merge neighbouring spans with the same style and trim the paragraph edges. */
internal fun normalizeSpans(spans: List<Span>): List<Span> {
    val merged = ArrayList<Span>()
    for (s in spans) {
        if (s.t.isEmpty()) continue
        val last = merged.lastOrNull()
        if (last != null && last.b == s.b && last.i == s.i) {
            merged[merged.size - 1] = last.copy(t = last.t + s.t)
        } else {
            merged += s
        }
    }
    for (i in merged.indices) {
        merged[i] = merged[i].copy(t = merged[i].t.replace(Regex(" ?\n ?"), "\n"))
    }
    while (merged.isNotEmpty()) {
        val t = merged[0].t.trimStart()
        if (t.isEmpty()) merged.removeAt(0) else { merged[0] = merged[0].copy(t = t); break }
    }
    while (merged.isNotEmpty()) {
        val i = merged.size - 1
        val t = merged[i].t.trimEnd()
        if (t.isEmpty()) merged.removeAt(i) else { merged[i] = merged[i].copy(t = t); break }
    }
    return merged
}

/** Resolve a (possibly relative, URL-encoded) href against a directory inside an archive. */
internal fun resolvePath(baseDir: String, href: String): String {
    val decoded = try {
        URLDecoder.decode(href.replace("+", "%2B"), "UTF-8")
    } catch (e: Exception) {
        href
    }
    val joined = when {
        decoded.startsWith("/") -> decoded.drop(1)
        baseDir.isEmpty() -> decoded
        else -> "$baseDir/$decoded"
    }
    val stack = ArrayDeque<String>()
    for (part in joined.split('/')) {
        when (part) {
            "", "." -> Unit
            ".." -> stack.removeLastOrNull()
            else -> stack.addLast(part)
        }
    }
    return stack.joinToString("/")
}

/** Converts an HTML/XHTML element tree (EPUB chapters, Royal Road pages) into [Block]s. */
object HtmlToBlocks {
    private val skipTags = setOf("script", "style", "head", "title", "noscript", "svg:title")
    private val blockTags = setOf(
        "p", "div", "section", "article", "blockquote", "li", "ul", "ol", "table", "tr", "td", "th",
        "tbody", "thead", "body", "header", "footer", "aside", "figure", "figcaption", "pre", "hr",
        "dd", "dt", "dl", "center", "nav", "main", "address", "svg",
    )
    private val headingRegex = Regex("h([1-6])")

    fun convert(root: Element, imageResolver: (String) -> String?): List<Block> {
        val out = ArrayList<Block>()
        val spans = ArrayList<Span>()

        fun flush() {
            val n = normalizeSpans(spans)
            if (n.isNotEmpty()) out += Para(n)
            spans.clear()
        }

        fun walk(node: Node, bold: Boolean, italic: Boolean) {
            when (node) {
                is TextNode -> {
                    val t = collapse(node.wholeText)
                    if (t.isNotEmpty()) spans += Span(t, bold, italic)
                }

                is Element -> {
                    val tag = node.tagName().lowercase()
                    val heading = headingRegex.matchEntire(tag)
                    when {
                        tag in skipTags -> Unit
                        heading != null -> {
                            flush()
                            val text = collapse(node.text()).trim()
                            if (text.isNotEmpty()) out += Heading(text, heading.groupValues[1].toInt())
                        }

                        tag == "img" || tag == "image" || tag == "svg:image" -> {
                            val src = node.attr("src").ifEmpty { node.attr("xlink:href") }.ifEmpty { node.attr("href") }
                            if (src.isNotEmpty()) {
                                val path = imageResolver(src)
                                if (path != null) {
                                    flush()
                                    out += Img(path)
                                }
                            }
                        }

                        tag == "br" -> spans += Span("\n", bold, italic)
                        tag in blockTags -> {
                            flush()
                            node.childNodes().forEach { walk(it, bold, italic) }
                            flush()
                        }

                        else -> {
                            val b = bold || tag == "b" || tag == "strong"
                            val i = italic || tag == "i" || tag == "em" || tag == "cite"
                            node.childNodes().forEach { walk(it, b, i) }
                        }
                    }
                }
            }
        }

        root.childNodes().forEach { walk(it, false, false) }
        flush()
        return out
    }
}
