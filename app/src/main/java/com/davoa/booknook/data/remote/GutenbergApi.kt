package com.davoa.booknook.data.remote

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import org.jsoup.Jsoup
import org.jsoup.parser.Parser

data class GBook(
    val id: Int,
    val title: String,
    val author: String,
    val downloads: Int = 0,
) {
    val cover: String get() = "https://www.gutenberg.org/cache/epub/$id/pg$id.cover.medium.jpg"
    val epubUrl: String get() = "https://www.gutenberg.org/ebooks/$id.epub3.images"
    val pageUrl: String get() = "https://www.gutenberg.org/ebooks/$id"
}

data class GPage(val items: List<GBook>, val hasNext: Boolean)

data class GDetails(val summary: String, val language: String, val subjects: List<String>)

/**
 * Project Gutenberg catalogue, read straight from gutenberg.org (public-domain books).
 * Uses the HTML search page, falls back to the OPDS feed if the layout changes.
 */
class GutenbergApi(private val http: OkHttpClient) {
    private val base = "https://www.gutenberg.org"
    private val perPage = 25

    private fun searchUrl(path: String, query: String, language: String, page: Int): String {
        val q = listOf(query.trim(), if (language.isNotBlank()) "l.$language" else "")
            .filter { it.isNotBlank() }
            .joinToString(" ")
        return "$base$path".toHttpUrl().newBuilder().apply {
            if (q.isNotBlank()) addQueryParameter("query", q)
            addQueryParameter("sort_order", "downloads")
            if (page > 0) addQueryParameter("start_index", (1 + page * perPage).toString())
        }.build().toString()
    }

    suspend fun search(query: String, language: String, page: Int): GPage {
        val html = runCatching { parseHtml(http.getString(searchUrl("/ebooks/search/", query, language, page))) }
        html.getOrNull()?.let { if (it.isNotEmpty()) return GPage(it, it.size >= perPage) }
        // Fallback: OPDS feed
        val opds = runCatching { parseOpds(http.getString(searchUrl("/ebooks/search.opds/", query, language, page))) }
        opds.getOrNull()?.let { return GPage(it, it.size >= perPage) }
        // Both failed: report the first real error, or an empty result
        html.exceptionOrNull()?.let { throw it }
        opds.exceptionOrNull()?.let { throw it }
        return GPage(emptyList(), false)
    }

    private fun parseHtml(body: String): List<GBook> {
        val doc = Jsoup.parse(body, base)
        return doc.select("li.booklink").mapNotNull { li ->
            val href = li.selectFirst("a.link")?.attr("href") ?: li.selectFirst("a[href]")?.attr("href") ?: return@mapNotNull null
            val id = Regex("""/ebooks/(\d+)""").find(href)?.groupValues?.get(1)?.toIntOrNull() ?: return@mapNotNull null
            val downloads = li.selectFirst("span.extra")?.text()?.filter { it.isDigit() }?.toIntOrNull() ?: 0
            GBook(
                id = id,
                title = li.selectFirst("span.title")?.text()?.trim().orEmpty().ifBlank { "Без названия" },
                author = li.selectFirst("span.subtitle")?.text()?.trim().orEmpty(),
                downloads = downloads,
            )
        }
    }

    private fun parseOpds(body: String): List<GBook> {
        val doc = Jsoup.parse(body, base, Parser.xmlParser())
        return doc.getElementsByTag("entry").mapNotNull { e ->
            val idText = e.getElementsByTag("id").firstOrNull()?.text().orEmpty()
            val id = Regex("""/ebooks/(\d+)""").find(idText)?.groupValues?.get(1)?.toIntOrNull() ?: return@mapNotNull null
            GBook(
                id = id,
                title = e.getElementsByTag("title").firstOrNull()?.text()?.trim().orEmpty(),
                author = e.getElementsByTag("content").firstOrNull()?.text()?.trim().orEmpty(),
            )
        }
    }

    suspend fun details(id: Int): GDetails {
        val doc = Jsoup.parse(http.getString("$base/ebooks/$id"), base)
        val rows = doc.select("table.bibrec tr")
        fun row(name: String) = rows.filter { it.selectFirst("th")?.text()?.contains(name, true) == true }
            .mapNotNull { it.selectFirst("td")?.text()?.trim() }
        val summary = row("Summary").firstOrNull().orEmpty()
            .replace("(This is an automatically generated summary.)", "")
            .trim()
        return GDetails(
            summary = summary,
            language = row("Language").firstOrNull().orEmpty(),
            subjects = row("Subject").take(4),
        )
    }
}
