package com.davoa.booknook.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient

@Serializable
data class GutenbergPage(
    val count: Int = 0,
    val next: String? = null,
    val results: List<GBook> = emptyList(),
)

@Serializable
data class GPerson(val name: String = "") {
    /** "Tolstoy, Leo" -> "Leo Tolstoy" */
    val displayName: String
        get() {
            val parts = name.split(", ", limit = 2)
            return if (parts.size == 2) "${parts[1]} ${parts[0]}" else name
        }
}

@Serializable
data class GBook(
    val id: Int,
    val title: String = "",
    val authors: List<GPerson> = emptyList(),
    val languages: List<String> = emptyList(),
    val formats: Map<String, String> = emptyMap(),
    @SerialName("download_count") val downloads: Int = 0,
    val summaries: List<String> = emptyList(),
) {
    val author: String get() = authors.joinToString(", ") { it.displayName }
    val cover: String? get() = formats["image/jpeg"]
    val epubUrl: String? get() = formats.entries.firstOrNull { it.key.startsWith("application/epub+zip") }?.value
    val pageUrl: String get() = "https://www.gutenberg.org/ebooks/$id"
}

/** Project Gutenberg catalogue through the public Gutendex API. All books here are public domain. */
class GutenbergApi(private val http: OkHttpClient) {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    suspend fun search(query: String, language: String): GutenbergPage {
        val url = "https://gutendex.com/books/".toHttpUrl().newBuilder().apply {
            if (query.isNotBlank()) addQueryParameter("search", query.trim())
            if (language.isNotBlank()) addQueryParameter("languages", language)
        }.build().toString()
        return page(url)
    }

    suspend fun page(url: String): GutenbergPage =
        json.decodeFromString(GutenbergPage.serializer(), http.getString(url))
}
