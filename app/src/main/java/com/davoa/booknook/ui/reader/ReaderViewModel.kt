package com.davoa.booknook.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.davoa.booknook.data.BookRepository
import com.davoa.booknook.data.db.BookEntity
import com.davoa.booknook.data.db.BookmarkEntity
import com.davoa.booknook.data.model.BookSource
import com.davoa.booknook.data.model.Chapter
import com.davoa.booknook.data.model.ChapterRef
import com.davoa.booknook.data.model.plainText
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Start a chapter on its last page (used when paging backwards). */
const val CHAPTER_END = Int.MAX_VALUE

data class ReaderState(
    val book: BookEntity? = null,
    val toc: List<ChapterRef> = emptyList(),
    val chapterIndex: Int = 0,
    val chapter: Chapter? = null,
    val startBlock: Int = 0,
    val loading: Boolean = true,
    val error: String? = null,
    val bookmarks: List<BookmarkEntity> = emptyList(),
    /** Changes every time a chapter is (re)opened, so the UI can reset its scroll position. */
    val openToken: Int = 0,
    val message: String? = null,
)

class ReaderViewModel(
    private val bookId: String,
    private val repo: BookRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ReaderState())
    val state = _state.asStateFlow()

    /** Index of the first block currently on screen. */
    private val _position = MutableStateFlow(0)
    val position = _position.asStateFlow()

    /** Raw value, may be [CHAPTER_END] until the UI reports a real position. */
    var currentBlock: Int = 0
        private set

    private var openJob: Job? = null
    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            val book = repo.getBook(bookId)
            if (book == null) {
                _state.update { it.copy(loading = false, error = "Книга не найдена") }
                return@launch
            }
            val toc = repo.toc(bookId)
            _state.update { it.copy(book = book, toc = toc) }
            if (toc.isEmpty()) {
                _state.update { it.copy(loading = false, error = "В книге нет глав") }
                return@launch
            }
            openChapter(book.chapterIndex.coerceIn(0, toc.lastIndex), book.blockIndex)
        }
        viewModelScope.launch {
            repo.bookmarks(bookId).collect { list -> _state.update { it.copy(bookmarks = list) } }
        }
    }

    fun openChapter(index: Int, startBlock: Int = 0) {
        val s = _state.value
        val book = s.book ?: return
        if (index !in s.toc.indices) return
        openJob?.cancel()
        _state.update { it.copy(loading = true, error = null) }
        openJob = viewModelScope.launch {
            try {
                val chapter = repo.loadChapter(book, index, s.toc)
                currentBlock = startBlock
                _state.update {
                    it.copy(
                        chapterIndex = index,
                        chapter = chapter,
                        startBlock = startBlock,
                        loading = false,
                        openToken = it.openToken + 1,
                    )
                }
                if (startBlock != CHAPTER_END) onPosition(startBlock.coerceIn(0, (chapter.blocks.size - 1).coerceAtLeast(0)))
                prefetch(index + 1)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.message ?: "Не удалось загрузить главу") }
            }
        }
    }

    private fun prefetch(index: Int) {
        val s = _state.value
        val book = s.book ?: return
        if (book.source != BookSource.ROYALROAD.name || index !in s.toc.indices) return
        viewModelScope.launch { runCatching { repo.loadChapter(book, index, s.toc) } }
    }

    fun retry() {
        val s = _state.value
        if (s.book == null) return
        openChapter(s.chapterIndex, currentBlock.takeIf { it != CHAPTER_END } ?: 0)
    }

    fun onPosition(block: Int) {
        currentBlock = block
        _position.value = block
        val s = _state.value
        val chapter = s.chapter ?: return
        val total = s.toc.size.coerceAtLeast(1)
        val inChapter = block.toFloat() / chapter.blocks.size.coerceAtLeast(1)
        val progress = ((s.chapterIndex + inChapter) / total).coerceIn(0f, 1f)
        val chapterIndex = s.chapterIndex
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(400)
            repo.saveProgress(bookId, chapterIndex, block, progress)
        }
    }

    fun isBookmarked(s: ReaderState, block: Int): BookmarkEntity? =
        s.bookmarks.firstOrNull { it.chapterIndex == s.chapterIndex && it.blockIndex == block }

    fun toggleBookmark() {
        val s = _state.value
        val chapter = s.chapter ?: return
        val block = _position.value
        val existing = isBookmarked(s, block)
        viewModelScope.launch {
            if (existing != null) {
                repo.deleteBookmark(existing.id)
            } else {
                repo.addBookmark(
                    BookmarkEntity(
                        bookId = bookId,
                        chapterIndex = s.chapterIndex,
                        blockIndex = block,
                        chapterTitle = s.toc.getOrNull(s.chapterIndex)?.title ?: chapter.title,
                        snippet = chapter.blocks.getOrNull(block)?.plainText()?.take(140).orEmpty(),
                        createdAt = System.currentTimeMillis(),
                    )
                )
                _state.update { it.copy(message = "Закладка добавлена") }
            }
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { repo.deleteBookmark(id) }
    }

    fun refreshChapters() {
        val book = _state.value.book ?: return
        if (book.source != BookSource.ROYALROAD.name) return
        viewModelScope.launch {
            runCatching { repo.refreshRoyalRoad(book) }
                .onSuccess { added ->
                    val toc = repo.toc(bookId)
                    _state.update {
                        it.copy(toc = toc, message = if (added > 0) "Новых глав: $added" else "Новых глав нет")
                    }
                }
                .onFailure { e -> _state.update { it.copy(message = e.message ?: "Нет соединения") } }
        }
    }

    fun messageShown() = _state.update { it.copy(message = null) }
}
