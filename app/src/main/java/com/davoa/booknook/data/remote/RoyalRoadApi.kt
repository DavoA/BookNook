package com.davoa.booknook.data.remote

import com.davoa.booknook.data.model.Chapter
import com.davoa.booknook.data.model.ChapterRef
import com.davoa.booknook.data.parser.HtmlToBlocks
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.io.IOException
import java.net.URLEncoder

data class RRItem(
    val url: String,
    val title: String,
    val cover: String?,
    val description: String,
)

data class RRDetails(
    val url: String,
    val title: String,
    val author: String,
    val cover: String?,
    val description: String,
    val chapters: List<ChapterRef>,
)

@Serializable
private data class RRChapterJson(val title: String = "", val url: String = "")

/**
 * Royal Road — a site where authors publish their own web novels for free.
 * Only publicly available chapters are read, the same pages anyone can open in a browser.
 */
class RoyalRoadApi(private val http: OkHttpClient) {
    private val base = "https://www.royalroad.com"
    private val json = Json { ignoreUnknownKeys = true }

    private suspend fun doc(url: String): Document = Jsoup.parse(http.getString(url), url)

    suspend fun list(query: String, page: Int): List<RRItem> {
        val url = if (query.isBlank()) {
            "$base/fictions/best-rated?page=$page"
        } else {
            "$base/fictions/search?title=${URLEncoder.encode(query.trim(), "UTF-8")}&page=$page"
        }
        val d = doc(url)
        return d.select("div.fiction-list-item").mapNotNull { el ->
            val a = el.selectFirst("h2.fiction-title a, .fiction-title a") ?: return@mapNotNull null
            RRItem(
                url = a.absUrl("href"),
                title = a.text().trim(),
                cover = el.selectFirst("img")?.absUrl("src")?.takeIf { it.startsWith("http") },
                description = el.selectFirst("div[id^=description]")?.text()?.trim().orEmpty(),
            )
        }
    }

    suspend fun details(url: String): RRDetails {
        val d = doc(url)
        val title = d.selectFirst("div.fic-title h1, .fic-header h1, h1")?.text()?.trim().orEmpty()
        val author = d.selectFirst("div.fic-title h4 a, .fic-header h4 a, a[href^=/profile/]")?.text()?.trim().orEmpty()
        val cover = d.selectFirst("div.cover-art-container img, img.thumbnail")?.absUrl("src")?.takeIf { it.startsWith("http") }
        val description = d.selectFirst("div.description")?.let { desc ->
            desc.select("p").joinToString("\n\n") { it.text().trim() }.ifBlank { desc.text().trim() }
        }.orEmpty()

        var chapters = d.select("table#chapters tbody tr").mapNotNull { tr ->
            val a = tr.selectFirst("td a[href]") ?: return@mapNotNull null
            ChapterRef(a.text().trim(), a.absUrl("href"))
        }
        if (chapters.isEmpty()) {
            val script = d.select("script").joinToString("\n") { it.data() }
            val match = Regex("""window\.chapters\s*=\s*(\[.*?\]);""", RegexOption.DOT_MATCHES_ALL).find(script)
            if (match != null) {
                chapters = runCatching {
                    json.decodeFromString(
                        kotlinx.serialization.builtins.ListSerializer(RRChapterJson.serializer()),
                        match.groupValues[1],
                    ).map { ChapterRef(it.title, base + it.url) }
                }.getOrDefault(emptyList())
            }
        }
        if (chapters.isEmpty()) throw IOException("Не удалось получить список глав")
        return RRDetails(url, title, author, cover, description, chapters)
    }

    suspend fun chapter(url: String): Chapter {
        val d = doc(url)
        // Royal Road hides "stolen content" notices with CSS classes set to display:none — drop them
        val css = d.select("style").joinToString("\n") { it.data() }
        Regex("""\.([\w-]+)\s*\{[^}]*display\s*:\s*none""").findAll(css)
            .map { it.groupValues[1] }.toSet()
            .forEach { d.getElementsByClass(it).remove() }

        val content = d.selectFirst("div.chapter-content") ?: throw IOException("Глава недоступна")
        val title = d.selectFirst(".fic-header h1, h1")?.text()?.trim().orEmpty()
        val blocks = HtmlToBlocks.convert(content) { src ->
            val abs = if (src.startsWith("//")) "https:$src" else src
            abs.takeIf { it.startsWith("http") }
        }
        return Chapter(title, blocks)
    }
}
