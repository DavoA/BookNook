package com.davoa.booknook.data.parser

import android.util.Base64
import com.davoa.booknook.data.model.Block
import com.davoa.booknook.data.model.Chapter
import com.davoa.booknook.data.model.Heading
import com.davoa.booknook.data.model.Img
import com.davoa.booknook.data.model.Para
import com.davoa.booknook.data.model.Span
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.parser.Parser
import java.io.File

/** FictionBook 2 parser (the usual format for Russian e-books, e.g. from LitRes). */
class Fb2Parser(private val imagesDir: File) {

    private var binaries: Map<String, Element> = emptyMap()
    private val imageCache = HashMap<String, String?>()
    private val chapters = ArrayList<Chapter>()

    private val textTags = setOf("p", "poem", "cite", "subtitle", "empty-line", "table", "image", "epigraph", "text-author")

    fun parse(file: File, fallbackTitle: String): ParsedBook {
        val doc = file.inputStream().use { Jsoup.parse(it, null, "", Parser.xmlParser()) }
        val all = doc.allElements

        val titleInfo = all.firstOrNull { it.local() == "title-info" }
        fun child(parent: Element?, name: String) = parent?.children()?.firstOrNull { it.local() == name }

        val title = child(titleInfo, "book-title")?.text()?.trim().orEmpty().ifBlank { fallbackTitle }
        val author = titleInfo?.children()?.filter { it.local() == "author" }?.joinToString(", ") { a ->
            listOf("first-name", "middle-name", "last-name")
                .mapNotNull { n -> child(a, n)?.text()?.trim()?.takeIf { it.isNotEmpty() } }
                .joinToString(" ")
                .ifBlank { child(a, "nickname")?.text()?.trim().orEmpty() }
        }.orEmpty()
        val annotation = child(titleInfo, "annotation")?.let { ann ->
            ann.children().joinToString("\n") { it.text().trim() }.trim()
        }.orEmpty()

        binaries = all.filter { it.local() == "binary" }.associateBy { it.attr("id") }

        val coverHref = child(titleInfo, "coverpage")?.children()?.firstOrNull { it.local() == "image" }?.let { href(it) }
        val coverPath = coverHref?.let { image(it) }

        val bodies = all.filter { it.local() == "body" }
        val main = bodies.firstOrNull { it.attr("name").isEmpty() } ?: bodies.firstOrNull()
            ?: error("В файле FB2 нет текста")

        val sections = main.children().filter { it.local() == "section" }
        if (sections.isEmpty()) {
            val blocks = main.children().flatMap { convert(it, false) }
            if (blocks.isNotEmpty()) chapters += Chapter(title, blocks)
        } else {
            val intro = main.children().filter { it.local() != "section" && it.local() != "title" }
                .flatMap { convert(it, false) }
            if (intro.any { it !is Heading }) chapters += Chapter("Вступление", intro)
            sections.forEach { collect(it, emptyList()) }
        }
        if (chapters.isEmpty()) error("В файле FB2 нет текста")

        return ParsedBook(title, author, annotation, coverPath, chapters.toList())
    }

    /** Each innermost section that holds its own text becomes a chapter. */
    private fun collect(section: Element, prefix: List<Block>) {
        val subs = section.children().filter { it.local() == "section" }
        val hasOwnText = section.children().any { it.local() in textTags && it.local() != "epigraph" && it.local() != "image" }
        if (subs.isNotEmpty() && !hasOwnText) {
            // A "part" with its own title/epigraph: show them at the start of its first chapter
            val partBlocks = prefix + section.children().filter { it.local() != "section" }.flatMap { convert(it, false) }
            subs.forEachIndexed { i, s -> collect(s, if (i == 0) partBlocks else emptyList()) }
        } else {
            val blocks = prefix + section.children().flatMap { convert(it, false) }
            if (blocks.isEmpty()) return
            val t = titleOf(section)
                ?: prefix.filterIsInstance<Heading>().firstOrNull()?.text
                ?: "Глава ${chapters.size + 1}"
            chapters += Chapter(t.take(150), blocks)
        }
    }

    private fun titleOf(section: Element): String? =
        section.children().firstOrNull { it.local() == "title" }?.let { titleText(it) }?.takeIf { it.isNotBlank() }

    private fun titleText(title: Element): String {
        val ps = title.children().filter { it.local() == "p" }.map { collapse(it.text()).trim() }.filter { it.isNotEmpty() }
        return if (ps.isNotEmpty()) ps.joinToString(". ") else collapse(title.text()).trim()
    }

    private fun convert(el: Element, italic: Boolean): List<Block> = when (el.local()) {
        "title" -> titleText(el).takeIf { it.isNotEmpty() }?.let { listOf(Heading(it, 1)) }.orEmpty()
        "subtitle" -> collapse(el.text()).trim().takeIf { it.isNotEmpty() }?.let { listOf(Heading(it, 3)) }.orEmpty()
        "p", "v" -> para(el, italic)
        "text-author" -> para(el, true)
        "image" -> image(href(el))?.let { listOf(Img(it)) }.orEmpty()
        "empty-line" -> emptyList()
        "epigraph", "cite" -> el.children().flatMap { convert(it, true) }
        "poem", "stanza", "section", "annotation" -> el.children().flatMap { convert(it, italic) }
        "table" -> el.children().filter { it.local() == "tr" }.flatMap { tr ->
            val text = tr.children().joinToString(" | ") { collapse(it.text()).trim() }
            if (text.isBlank()) emptyList() else listOf(Para(listOf(Span(text))))
        }

        else -> if (el.children().isNotEmpty()) el.children().flatMap { convert(it, italic) } else para(el, italic)
    }

    private fun para(el: Element, italic: Boolean): List<Block> {
        val spans = ArrayList<Span>()
        fun walk(node: Node, b: Boolean, i: Boolean) {
            when (node) {
                is TextNode -> {
                    val t = collapse(node.wholeText)
                    if (t.isNotEmpty()) spans += Span(t, b, i)
                }

                is Element -> when (node.local()) {
                    "strong" -> node.childNodes().forEach { walk(it, true, i) }
                    "emphasis" -> node.childNodes().forEach { walk(it, b, true) }
                    "image" -> Unit
                    else -> node.childNodes().forEach { walk(it, b, i) }
                }
            }
        }
        el.childNodes().forEach { walk(it, false, italic) }
        val n = normalizeSpans(spans)
        return if (n.isEmpty()) emptyList() else listOf(Para(n))
    }

    private fun href(el: Element): String =
        el.attributes().firstOrNull { it.key.endsWith("href", ignoreCase = true) }?.value.orEmpty()

    private fun image(href: String): String? {
        val id = href.removePrefix("#")
        if (id.isEmpty()) return null
        if (imageCache.containsKey(id)) return imageCache[id]
        val bin = binaries[id]
        val result = if (bin == null) null else try {
            val bytes = Base64.decode(bin.text().replace(Regex("\\s"), ""), Base64.DEFAULT)
            val type = bin.attr("content-type").lowercase()
            val ext = when {
                "png" in type -> "png"
                "gif" in type -> "gif"
                else -> "jpg"
            }
            val out = File(imagesDir, "fb${imageCache.size}.$ext")
            out.writeBytes(bytes)
            out.absolutePath
        } catch (e: Exception) {
            null
        }
        imageCache[id] = result
        return result
    }
}
