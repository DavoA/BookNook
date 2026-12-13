package com.davoa.booknook.data

import android.content.Context
import com.davoa.booknook.data.model.Chapter
import com.davoa.booknook.data.model.ChapterRef
import kotlinx.serialization.json.Json
import java.io.File

/**
 * On-disk layout of a book:
 *   books/<id>/toc.json        — list of ChapterRef
 *   books/<id>/ch/<n>.json     — parsed chapter
 *   books/<id>/img/            — extracted images
 */
class BookStorage(context: Context) {
    private val root = File(context.filesDir, "books")

    val json = Json {
        ignoreUnknownKeys = true
        classDiscriminator = "k"
    }

    fun dir(id: String): File = File(root, id).apply { mkdirs() }

    fun imagesDir(id: String): File = File(dir(id), "img").apply { mkdirs() }

    private fun chapterFile(id: String, index: Int) = File(File(dir(id), "ch").apply { mkdirs() }, "$index.json")

    fun saveChapter(id: String, index: Int, chapter: Chapter) {
        chapterFile(id, index).writeText(json.encodeToString(Chapter.serializer(), chapter))
    }

    fun loadChapter(id: String, index: Int): Chapter? {
        val f = chapterFile(id, index)
        if (!f.exists()) return null
        return runCatching { json.decodeFromString(Chapter.serializer(), f.readText()) }.getOrNull()
    }

    fun saveToc(id: String, toc: List<ChapterRef>) {
        File(dir(id), "toc.json").writeText(
            json.encodeToString(kotlinx.serialization.builtins.ListSerializer(ChapterRef.serializer()), toc)
        )
    }

    fun loadToc(id: String): List<ChapterRef> {
        val f = File(dir(id), "toc.json")
        if (!f.exists()) return emptyList()
        return runCatching {
            json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(ChapterRef.serializer()), f.readText())
        }.getOrDefault(emptyList())
    }

    fun delete(id: String) {
        File(root, id).deleteRecursively()
    }
}
