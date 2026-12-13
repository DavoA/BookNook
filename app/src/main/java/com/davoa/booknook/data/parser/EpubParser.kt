package com.davoa.booknook.data.parser

import com.davoa.booknook.data.model.Chapter
import com.davoa.booknook.data.model.Heading
import com.davoa.booknook.data.model.Img
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

class EpubParser(private val imagesDir: File) {

    private data class Item(val id: String, val href: String, val type: String, val props: List<String>)

    fun parse(file: File, fallbackTitle: String): ParsedBook = ZipFile(file).use { zip ->
        val entries = zip.entries().asSequence().associateBy { it.name }
        val lower = entries.keys.associateBy { it.lowercase() }

        fun entry(path: String): ZipEntry? = entries[path] ?: lower[path.lowercase()]?.let { entries[it] }
        fun readText(path: String): String? =
            entry(path)?.let { e -> zip.getInputStream(e).use { it.readBytes().toString(Charsets.UTF_8) } }

        val container = readText("META-INF/container.xml") ?: error("Это не EPUB: нет container.xml")
        val opfPath = Jsoup.parse(container, "", Parser.xmlParser()).allElements
            .firstOrNull { it.local() == "rootfile" }?.attr("full-path")
            ?.takeIf { it.isNotBlank() } ?: error("Повреждённый EPUB")
        val opfDir = opfPath.substringBeforeLast('/', "")
        val opf = Jsoup.parse(readText(opfPath) ?: error("Повреждённый EPUB"), "", Parser.xmlParser())
        val all = opf.allElements

        val metadata: Element? = all.firstOrNull { it.local() == "metadata" }
        val metaEls = metadata?.allElements.orEmpty()
        fun meta(name: String) = metaEls.firstOrNull { it.local() == name }?.text()?.trim().orEmpty()

        val title = meta("title").ifBlank { fallbackTitle }
        val author = metaEls.filter { it.local() == "creator" }.map { it.text().trim() }
            .filter { it.isNotEmpty() }.distinct().joinToString(", ")
        val description = Jsoup.parse(meta("description")).text().trim()

        val manifest = all.filter { it.local() == "item" }.map {
            Item(
                id = it.attr("id"),
                href = resolvePath(opfDir, it.attr("href")),
                type = it.attr("media-type"),
                props = it.attr("properties").split(' ').filter { p -> p.isNotBlank() },
            )
        }
        val byId = manifest.associateBy { it.id }
        val spineEl = all.firstOrNull { it.local() == "spine" }
        val spine = spineEl?.children()?.filter { it.local() == "itemref" }
            ?.mapNotNull { byId[it.attr("idref")] }.orEmpty()

        // ---- images
        val imageCache = HashMap<String, String?>()
        fun extractImage(path: String): String? {
            if (imageCache.containsKey(path)) return imageCache[path]
            val e = entry(path)
            val result = if (e == null) null else {
                val ext = path.substringAfterLast('.', "img").take(5).lowercase()
                val out = File(imagesDir, "img${imageCache.size}.$ext")
                zip.getInputStream(e).use { input -> out.outputStream().use { input.copyTo(it) } }
                out.absolutePath
            }
            imageCache[path] = result
            return result
        }

        // ---- table of contents titles
        val titles = HashMap<String, String>()
        manifest.firstOrNull { "nav" in it.props }?.let { nav ->
            readText(nav.href)?.let { html ->
                val doc = Jsoup.parse(html)
                val navEl = doc.select("nav").firstOrNull { it.attr("epub:type") == "toc" } ?: doc.selectFirst("nav")
                val navDir = nav.href.substringBeforeLast('/', "")
                navEl?.select("a[href]")?.forEach { a ->
                    val target = resolvePath(navDir, a.attr("href").substringBefore('#'))
                    val text = a.text().trim()
                    if (text.isNotEmpty()) titles.putIfAbsent(target, text)
                }
            }
        }
        if (titles.isEmpty()) {
            val ncx = spineEl?.attr("toc")?.let { byId[it] }
                ?: manifest.firstOrNull { it.type == "application/x-dtbncx+xml" }
            ncx?.let { item ->
                readText(item.href)?.let { xml ->
                    val ncxDir = item.href.substringBeforeLast('/', "")
                    Jsoup.parse(xml, "", Parser.xmlParser()).allElements
                        .filter { it.local() == "navpoint" }
                        .forEach { np ->
                            val label = np.children().firstOrNull { it.local() == "navlabel" }?.text()?.trim().orEmpty()
                            val src = np.children().firstOrNull { it.local() == "content" }?.attr("src").orEmpty()
                            if (label.isNotEmpty() && src.isNotEmpty()) {
                                titles.putIfAbsent(resolvePath(ncxDir, src.substringBefore('#')), label)
                            }
                        }
                }
            }
        }

        // ---- chapters
        val chapters = ArrayList<Chapter>()
        for (item in spine) {
            if (!item.type.contains("html") && !item.href.endsWith("html", true) && !item.href.endsWith("htm", true)) continue
            val html = readText(item.href) ?: continue
            val doc = Jsoup.parse(html)
            val baseDir = item.href.substringBeforeLast('/', "")
            val blocks = HtmlToBlocks.convert(doc.body()) { src ->
                if (src.startsWith("data:") || src.startsWith("http")) null
                else extractImage(resolvePath(baseDir, src.substringBefore('#')))
            }
            if (blocks.isEmpty()) continue
            val chapterTitle = titles[item.href]
                ?: blocks.filterIsInstance<Heading>().firstOrNull()?.text
                ?: "Глава ${chapters.size + 1}"
            chapters += Chapter(chapterTitle.take(150), blocks)
        }
        if (chapters.isEmpty()) error("В книге не найден текст")

        // ---- cover
        val coverItem = manifest.firstOrNull { "cover-image" in it.props }
            ?: metaEls.firstOrNull { it.local() == "meta" && it.attr("name") == "cover" }
                ?.attr("content")?.let { byId[it] }
            ?: manifest.firstOrNull {
                it.type.startsWith("image") && (it.id.contains("cover", true) || it.href.contains("cover", true))
            }
        val coverPath = coverItem?.let { extractImage(it.href) }
            ?: chapters.first().blocks.firstOrNull { it is Img }?.let { (it as Img).path }

        // Drop a leading chapter that is only the cover picture
        val cleaned = if (chapters.size > 1 && chapters.first().blocks.all { it is Img }) chapters.drop(1) else chapters

        ParsedBook(title, author, description, coverPath, cleaned)
    }
}
