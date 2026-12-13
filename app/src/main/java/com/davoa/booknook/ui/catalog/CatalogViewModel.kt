package com.davoa.booknook.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.davoa.booknook.data.BookRepository
import com.davoa.booknook.data.remote.GBook
import com.davoa.booknook.data.remote.GutenbergApi
import com.davoa.booknook.data.remote.RRDetails
import com.davoa.booknook.data.remote.RRItem
import com.davoa.booknook.data.remote.RoyalRoadApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GutenbergState(
    val query: String = "",
    val language: String = "ru",
    val items: List<GBook> = emptyList(),
    val next: String? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val loaded: Boolean = false,
)

data class RoyalRoadState(
    val query: String = "",
    val items: List<RRItem> = emptyList(),
    val page: Int = 1,
    val canLoadMore: Boolean = true,
    val loading: Boolean = false,
    val error: String? = null,
    val loaded: Boolean = false,
)

data class DetailState(
    val gutenberg: GBook? = null,
    val royalRoad: RRItem? = null,
    val rrDetails: RRDetails? = null,
    val loading: Boolean = false,
    val adding: Boolean = false,
    val error: String? = null,
)

class CatalogViewModel(
    private val gutenbergApi: GutenbergApi,
    private val royalRoadApi: RoyalRoadApi,
    private val repo: BookRepository,
) : ViewModel() {

    private val _g = MutableStateFlow(GutenbergState())
    val gutenberg = _g.asStateFlow()

    private val _r = MutableStateFlow(RoyalRoadState())
    val royalRoad = _r.asStateFlow()

    private val _detail = MutableStateFlow<DetailState?>(null)
    val detail = _detail.asStateFlow()

    private var gJob: Job? = null
    private var rJob: Job? = null

    private fun Throwable.readable() = message?.takeIf { it.isNotBlank() } ?: "Нет соединения с интернетом"

    // ---------------------------------------------------------------- Gutenberg

    fun setGutenbergQuery(q: String) = _g.update { it.copy(query = q) }

    fun setLanguage(lang: String) {
        _g.update { it.copy(language = lang) }
        searchGutenberg()
    }

    fun searchGutenberg() {
        gJob?.cancel()
        _g.update { it.copy(loading = true, error = null, items = emptyList(), next = null) }
        val s = _g.value
        gJob = viewModelScope.launch {
            runCatching { gutenbergApi.search(s.query, s.language) }
                .onSuccess { page -> _g.update { it.copy(items = page.results, next = page.next, loading = false, loaded = true) } }
                .onFailure { e -> _g.update { it.copy(loading = false, loaded = true, error = e.readable()) } }
        }
    }

    fun moreGutenberg() {
        val s = _g.value
        val next = s.next ?: return
        if (s.loading) return
        _g.update { it.copy(loading = true, error = null) }
        gJob = viewModelScope.launch {
            runCatching { gutenbergApi.page(next) }
                .onSuccess { page -> _g.update { it.copy(items = it.items + page.results, next = page.next, loading = false) } }
                .onFailure { e -> _g.update { it.copy(loading = false, error = e.readable()) } }
        }
    }

    // ---------------------------------------------------------------- Royal Road

    fun setRoyalRoadQuery(q: String) = _r.update { it.copy(query = q) }

    fun searchRoyalRoad() {
        rJob?.cancel()
        _r.update { it.copy(loading = true, error = null, items = emptyList(), page = 1, canLoadMore = true) }
        val q = _r.value.query
        rJob = viewModelScope.launch {
            runCatching { royalRoadApi.list(q, 1) }
                .onSuccess { list -> _r.update { it.copy(items = list, loading = false, loaded = true, canLoadMore = list.isNotEmpty()) } }
                .onFailure { e -> _r.update { it.copy(loading = false, loaded = true, error = e.readable()) } }
        }
    }

    fun moreRoyalRoad() {
        val s = _r.value
        if (s.loading || !s.canLoadMore || s.items.isEmpty()) return
        _r.update { it.copy(loading = true, error = null) }
        val nextPage = s.page + 1
        rJob = viewModelScope.launch {
            runCatching { royalRoadApi.list(s.query, nextPage) }
                .onSuccess { list ->
                    val known = s.items.map { it.url }.toSet()
                    val fresh = list.filter { it.url !in known }
                    _r.update { it.copy(items = it.items + fresh, page = nextPage, loading = false, canLoadMore = fresh.isNotEmpty()) }
                }
                .onFailure { e -> _r.update { it.copy(loading = false, error = e.readable()) } }
        }
    }

    // ---------------------------------------------------------------- details

    fun openGutenberg(book: GBook) {
        _detail.value = DetailState(gutenberg = book)
    }

    fun openRoyalRoad(item: RRItem) {
        _detail.value = DetailState(royalRoad = item, loading = true)
        viewModelScope.launch {
            runCatching { royalRoadApi.details(item.url) }
                .onSuccess { d -> _detail.update { it?.copy(rrDetails = d, loading = false) } }
                .onFailure { e -> _detail.update { it?.copy(loading = false, error = e.readable()) } }
        }
    }

    fun closeDetail() {
        _detail.value = null
    }

    fun addToLibrary(onDone: (String) -> Unit) {
        val d = _detail.value ?: return
        if (d.adding) return
        _detail.update { it?.copy(adding = true, error = null) }
        viewModelScope.launch {
            runCatching {
                when {
                    d.gutenberg != null -> repo.downloadGutenberg(d.gutenberg)
                    d.rrDetails != null -> repo.addRoyalRoad(d.rrDetails)
                    else -> error("Книга ещё загружается")
                }
            }.onSuccess { id ->
                _detail.value = null
                onDone(id)
            }.onFailure { e ->
                _detail.update { it?.copy(adding = false, error = e.readable()) }
            }
        }
    }
}
