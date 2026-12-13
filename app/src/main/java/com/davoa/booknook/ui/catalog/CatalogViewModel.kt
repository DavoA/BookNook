package com.davoa.booknook.ui.catalog

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.davoa.booknook.appContainer
import com.davoa.booknook.data.BookRepository
import com.davoa.booknook.data.remote.GBook
import com.davoa.booknook.data.remote.GDetails
import com.davoa.booknook.data.remote.GutenbergApi
import com.davoa.booknook.data.remote.RRDetails
import com.davoa.booknook.data.remote.RRItem
import com.davoa.booknook.data.remote.RoyalRoadApi
import com.davoa.booknook.data.remote.friendly
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GutenbergState(
    val query: String = "",
    val language: String = "ru",
    val items: List<GBook> = emptyList(),
    val page: Int = 0,
    val canLoadMore: Boolean = false,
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
    val gDetails: GDetails? = null,
    val royalRoad: RRItem? = null,
    val rrDetails: RRDetails? = null,
    val loading: Boolean = false,
    val adding: Boolean = false,
    val error: String? = null,
) {
    val sharedKey: String
        get() = gutenberg?.let { "cover-g-${it.id}" } ?: "cover-rr-${royalRoad?.url}"
}

fun Context.findActivity(): ComponentActivity {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is ComponentActivity) return c
        c = c.baseContext
    }
    error("Activity not found")
}

/** One catalog view model for the whole activity, shared by the catalog and the book screen. */
@Composable
fun catalogViewModel(): CatalogViewModel {
    val container = appContainer()
    val activity = LocalContext.current.findActivity()
    return viewModel(viewModelStoreOwner = activity) {
        CatalogViewModel(container.gutenberg, container.royalRoad, container.repository)
    }
}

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
    private var dJob: Job? = null

    // ---------------------------------------------------------------- Gutenberg

    fun setGutenbergQuery(q: String) = _g.update { it.copy(query = q) }

    fun setLanguage(lang: String) {
        if (_g.value.language == lang && _g.value.loaded) return
        _g.update { it.copy(language = lang) }
        searchGutenberg()
    }

    fun searchGutenberg() {
        gJob?.cancel()
        _g.update { it.copy(loading = true, error = null, items = emptyList(), page = 0, canLoadMore = false) }
        val s = _g.value
        gJob = viewModelScope.launch {
            runCatching { gutenbergApi.search(s.query, s.language, 0) }
                .onSuccess { p -> _g.update { it.copy(items = p.items, canLoadMore = p.hasNext, loading = false, loaded = true) } }
                .onFailure { e -> _g.update { it.copy(loading = false, loaded = true, error = e.friendly()) } }
        }
    }

    fun moreGutenberg() {
        val s = _g.value
        if (s.loading || !s.canLoadMore || s.items.isEmpty()) return
        _g.update { it.copy(loading = true, error = null) }
        val next = s.page + 1
        gJob = viewModelScope.launch {
            runCatching { gutenbergApi.search(s.query, s.language, next) }
                .onSuccess { p ->
                    val known = s.items.map { it.id }.toSet()
                    val fresh = p.items.filter { it.id !in known }
                    _g.update { it.copy(items = it.items + fresh, page = next, canLoadMore = p.hasNext && fresh.isNotEmpty(), loading = false) }
                }
                .onFailure { e -> _g.update { it.copy(loading = false, error = e.friendly()) } }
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
                .onFailure { e -> _r.update { it.copy(loading = false, loaded = true, error = e.friendly()) } }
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
                .onFailure { e -> _r.update { it.copy(loading = false, error = e.friendly()) } }
        }
    }

    // ---------------------------------------------------------------- details

    fun openGutenberg(book: GBook) {
        dJob?.cancel()
        _detail.value = DetailState(gutenberg = book, loading = true)
        dJob = viewModelScope.launch {
            val d = runCatching { gutenbergApi.details(book.id) }.getOrNull()
            _detail.update { if (it?.gutenberg?.id == book.id) it.copy(gDetails = d, loading = false) else it }
        }
    }

    fun openRoyalRoad(item: RRItem) {
        dJob?.cancel()
        _detail.value = DetailState(royalRoad = item, loading = true)
        dJob = viewModelScope.launch {
            runCatching { royalRoadApi.details(item.url) }
                .onSuccess { d -> _detail.update { if (it?.royalRoad?.url == item.url) it.copy(rrDetails = d, loading = false) else it } }
                .onFailure { e -> _detail.update { it?.copy(loading = false, error = e.friendly()) } }
        }
    }

    fun retryDetail() {
        val d = _detail.value ?: return
        d.gutenberg?.let { openGutenberg(it) }
        d.royalRoad?.let { openRoyalRoad(it) }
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
                _detail.update { it?.copy(adding = false) }
                onDone(id)
            }.onFailure { e ->
                _detail.update { it?.copy(adding = false, error = e.friendly()) }
            }
        }
    }
}
