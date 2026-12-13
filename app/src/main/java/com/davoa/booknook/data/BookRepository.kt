package com.davoa.booknook.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.davoa.booknook.data.db.AppDatabase
import com.davoa.booknook.data.db.BookEntity
import com.davoa.booknook.data.db.BookmarkEntity
import com.davoa.booknook.data.model.BookSource
import com.davoa.booknook.data.model.Chapter
import com.davoa.booknook.data.model.ChapterRef
import com.davoa.booknook.data.parser.EpubParser
import com.davoa.booknook.data.parser.Fb2Parser
import com.davoa.booknook.data.remote.GBook
import com.davoa.booknook.data.remote.RRDetails
import com.davoa.booknook.data.remote.RoyalRoadApi
import com.davoa.booknook.data.remote.download
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.zip.ZipFile

class BookRepository(
    private val context: Context,
    db: AppDatabase,
    private val storage: BookStorage,
    private val http: OkHttpClient,
    private val royalRoad: RoyalRoadApi,
) {
    private val books = db.bookDao()
    private val marks = db.bookmarkDao()

    val library: Flow<List<BookEntity>> = books.observeAll()

    suspend fun getBook(id: String): BookEntity? = books.get(id)

    suspend fun findBySourceUrl(url: String): BookEntity? = books.findBySourceUrl(url)

    fun bookmarks(bookId: String): Flow<List<BookmarkEntity>> = marks.observe(bookId)

    suspend fun toc(bookId: String): List<ChapterRef> = withContext(Dispatchers.IO) { storage.loadToc(bookId) }

    // ------------------------------------------------------------------ import

    suspend fun importFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        val name = displayName(uri) ?: "Книга"
        val tmp = File(context.cacheDir, "import_${System.nanoTime()}")
        try {
            val input = context.contentResolver.openInputStream(uri) ?: throw IOException("Не удалось прочитать файл")
            input.use { i -> tmp.outputStream().use { i.copyTo(it) } }
            importFile(tmp, name.substringBeforeLast('.').substringBeforeLast(".fb2"), BookSource.LOCAL, null, null)
        } finally {
            tmp.delete()
        }
    }

    suspend fun downloadGutenberg(book: GBook): String = withContext(Dispatchers.IO) {
        books.findBySourceUrl(book.pageUrl)?.let { return@withContext it.id }
        val url = book.epubUrl ?: throw IOException("У этой книги нет EPUB-версии")
        val tmp = File(context.cacheDir, "gutenberg_${book.id}.epub")
        try {
            http.download(url, tmp)
            importFile(tmp, book.title, BookSource.GUTENBERG, book.pageUrl, book.cover)
        } finally {
            tmp.delete()
        }
    }

    suspend fun addRoyalRoad(details: RRDetails): String = withContext(Dispatchers.IO) {
        books.findBySourceUrl(details.url)?.let { return@withContext it.id }
        val id = UUID.randomUUID().toString()
        storage.saveToc(id, details.chapters)
        books.insert(
            BookEntity(
                id = id,
                title = details.title,
                author = details.author,
                description = details.description,
                coverPath = details.cover,
                source = BookSource.ROYALROAD.name,
                sourceUrl = details.url,
                chapterCount = details.chapters.size,
                addedAt = System.currentTimeMillis(),
            )
        )
        id
    }

    /** Re-reads the chapter list of an online book. Returns how many chapters were added. */
    suspend fun refreshRoyalRoad(book: BookEntity): Int = withContext(Dispatchers.IO) {
        val url = book.sourceUrl ?: return@withContext 0
        val details = royalRoad.details(url)
        val old = storage.loadToc(book.id)
        storage.saveToc(book.id, details.chapters)
        books.updateChapterCount(book.id, details.chapters.size)
        (details.chapters.size - old.size).coerceAtLeast(0)
    }

    private suspend fun importFile(
        file: File,
        fallbackTitle: String,
        source: BookSource,
        sourceUrl: String?,
        coverFallback: String?,
    ): String {
        val id = UUID.randomUUID().toString()
        val images = storage.imagesDir(id)
        try {
            val parsed = when (detectFormat(file)) {
                Format.EPUB -> EpubParser(images).parse(file, fallbackTitle)
                Format.FB2 -> Fb2Parser(images).parse(file, fallbackTitle)
                Format.FB2_ZIP -> {
                    val inner = extractFb2(file)
                    try {
                        Fb2Parser(images).parse(inner, fallbackTitle)
                    } finally {
                        inner.delete()
                    }
                }
            }
            parsed.chapters.forEachIndexed { i, ch -> storage.saveChapter(id, i, ch) }
            storage.saveToc(id, parsed.chapters.map { ChapterRef(it.title) })
            books.insert(
                BookEntity(
                    id = id,
                    title = parsed.title,
                    author = parsed.author,
                    description = parsed.description,
                    coverPath = parsed.coverPath ?: coverFallback,
                    source = source.name,
                    sourceUrl = sourceUrl,
                    chapterCount = parsed.chapters.size,
                    addedAt = System.currentTimeMillis(),
                )
            )
            return id
        } catch (e: Throwable) {
            storage.delete(id)
            throw e
        }
    }

    private enum class Format { EPUB, FB2, FB2_ZIP }

    private fun detectFormat(file: File): Format {
        val head = ByteArray(1024)
        val n = file.inputStream().use { it.read(head) }
        if (n >= 2 && head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte()) {
            ZipFile(file).use { zip ->
                if (zip.getEntry("META-INF/container.xml") != null) return Format.EPUB
                if (zip.entries().asSequence().any { it.name.lowercase().endsWith(".fb2") }) return Format.FB2_ZIP
            }
            throw IOException("Архив не похож на книгу EPUB или FB2")
        }
        val text = String(head, 0, n.coerceAtLeast(0), Charsets.ISO_8859_1)
        if (text.contains("FictionBook")) return Format.FB2
        throw IOException("Поддерживаются только EPUB и FB2")
    }

    private fun extractFb2(file: File): File = ZipFile(file).use { zip ->
        val entry = zip.entries().asSequence().first { it.name.lowercase().endsWith(".fb2") }
        val out = File(context.cacheDir, "inner_${System.nanoTime()}.fb2")
        zip.getInputStream(entry).use { input -> out.outputStream().use { input.copyTo(it) } }
        out
    }

    private fun displayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    // ------------------------------------------------------------------ reading

    suspend fun loadChapter(book: BookEntity, index: Int, toc: List<ChapterRef>): Chapter = withContext(Dispatchers.IO) {
        storage.loadChapter(book.id, index)?.let { return@withContext it }
        val ref = toc.getOrNull(index) ?: throw IOException("Глава не найдена")
        val url = ref.url ?: throw IOException("Глава не найдена")
        val fetched = royalRoad.chapter(url)
        val chapter = if (fetched.title.isBlank()) fetched.copy(title = ref.title) else fetched
        storage.saveChapter(book.id, index, chapter)
        chapter
    }

    suspend fun saveProgress(id: String, chapter: Int, block: Int, progress: Float) {
        books.updateProgress(id, chapter, block, progress, System.currentTimeMillis())
    }

    suspend fun addBookmark(bookmark: BookmarkEntity) {
        marks.insert(bookmark)
    }

    suspend fun deleteBookmark(id: Long) = marks.delete(id)

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        books.delete(id)
        marks.deleteForBook(id)
        storage.delete(id)
    }
}
