@file:OptIn(ExperimentalMaterial3Api::class)

package com.davoa.booknook.ui.catalog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.davoa.booknook.appContainer
import com.davoa.booknook.ui.components.BookCover

@Composable
fun CatalogScreen(onOpen: (String) -> Unit) {
    val container = appContainer()
    val vm: CatalogViewModel = viewModel {
        CatalogViewModel(container.gutenberg, container.royalRoad, container.repository)
    }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val detail by vm.detail.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Каталог", fontWeight = FontWeight.SemiBold) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                )
                TabRow(
                    selectedTabIndex = tab,
                    containerColor = MaterialTheme.colorScheme.background,
                ) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Классика") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Веб-новеллы") })
                }
            }
        },
    ) { padding ->
        Box(
            Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            if (tab == 0) GutenbergTab(vm) else RoyalRoadTab(vm)
        }
    }

    detail?.let { d ->
        DetailSheet(
            state = d,
            onDismiss = vm::closeDetail,
            onAdd = { vm.addToLibrary(onOpen) },
        )
    }
}

@Composable
private fun SearchField(value: String, placeholder: String, onChange: (String) -> Unit, onSearch: () -> Unit) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(Icons.Outlined.Search, null) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onChange(""); onSearch() }) { Icon(Icons.Outlined.Close, "Очистить") }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus(); onSearch() }),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun LoadMoreOnScroll(state: LazyListState, onLoadMore: () -> Unit) {
    val nearEnd by remember {
        derivedStateOf {
            val info = state.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd) { if (nearEnd) onLoadMore() }
}

@Composable
private fun GutenbergTab(vm: CatalogViewModel) {
    val s by vm.gutenberg.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { if (!s.loaded && !s.loading) vm.searchGutenberg() }
    val list = rememberLazyListState()
    LoadMoreOnScroll(list) { vm.moreGutenberg() }

    Column(Modifier.fillMaxSize()) {
        SearchField(s.query, "Название или автор", vm::setGutenbergQuery, vm::searchGutenberg)
        Row(
            Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("ru" to "Русский", "en" to "English", "" to "Все языки").forEach { (code, label) ->
                FilterChip(selected = s.language == code, onClick = { vm.setLanguage(code) }, label = { Text(label) })
            }
        }
        Text(
            "Project Gutenberg — свободные от авторских прав книги",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        LazyColumn(state = list, contentPadding = PaddingValues(bottom = 24.dp), modifier = Modifier.fillMaxSize()) {
            items(s.items, key = { it.id }) { b ->
                ResultRow(
                    title = b.title,
                    author = b.author,
                    cover = b.cover,
                    meta = "Скачиваний: ${b.downloads}",
                    onClick = { vm.openGutenberg(b) },
                )
            }
            item { ListFooter(s.loading, s.error, s.loaded && s.items.isEmpty(), vm::searchGutenberg) }
        }
    }
}

@Composable
private fun RoyalRoadTab(vm: CatalogViewModel) {
    val s by vm.royalRoad.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { if (!s.loaded && !s.loading) vm.searchRoyalRoad() }
    val list = rememberLazyListState()
    LoadMoreOnScroll(list) { vm.moreRoyalRoad() }

    Column(Modifier.fillMaxSize()) {
        SearchField(s.query, "Поиск на Royal Road", vm::setRoyalRoadQuery, vm::searchRoyalRoad)
        Text(
            if (s.query.isBlank()) "Лучшие по рейтингу · авторы публикуют их бесплатно (англ.)"
            else "Результаты поиска",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        LazyColumn(state = list, contentPadding = PaddingValues(bottom = 24.dp), modifier = Modifier.fillMaxSize()) {
            items(s.items, key = { it.url }) { item ->
                ResultRow(
                    title = item.title,
                    author = "",
                    cover = item.cover,
                    meta = item.description,
                    onClick = { vm.openRoyalRoad(item) },
                )
            }
            item { ListFooter(s.loading, s.error, s.loaded && s.items.isEmpty(), vm::searchRoyalRoad) }
        }
    }
}

@Composable
private fun ResultRow(title: String, author: String, cover: String?, meta: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookCover(title, author, cover, Modifier.width(58.dp), elevation = 3)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (author.isNotBlank()) {
                Text(author, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (meta.isNotBlank()) {
                Text(
                    meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
    HorizontalDivider(Modifier.padding(start = 88.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
}

@Composable
private fun ListFooter(loading: Boolean, error: String?, empty: Boolean, onRetry: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        when {
            loading -> CircularProgressIndicator(Modifier.size(28.dp))
            error != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                TextButton(onClick = onRetry) { Text("Повторить") }
            }

            empty -> Text("Ничего не найдено", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DetailSheet(state: DetailState, onDismiss: () -> Unit, onAdd: () -> Unit) {
    val g = state.gutenberg
    val r = state.rrDetails
    val title = g?.title ?: r?.title ?: state.royalRoad?.title.orEmpty()
    val author = g?.author ?: r?.author.orEmpty()
    val cover = g?.cover ?: r?.cover ?: state.royalRoad?.cover
    val description = g?.summaries?.firstOrNull() ?: r?.description ?: state.royalRoad?.description.orEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                BookCover(title, author, cover, Modifier.width(110.dp))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    if (author.isNotBlank()) {
                        Text(author, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
                    }
                    Spacer(Modifier.height(8.dp))
                    val meta = when {
                        g != null -> "Project Gutenberg · ${g.languages.joinToString(", ").uppercase()}"
                        r != null -> "Royal Road · глав: ${r.chapters.size}"
                        else -> "Royal Road"
                    }
                    Text(meta, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(16.dp))
            if (description.isNotBlank()) {
                Text(
                    description,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                )
                Spacer(Modifier.height(16.dp))
            }
            if (state.loading) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp))
            }
            val canAdd = !state.loading && !state.adding && (g != null || r != null)
            Button(onClick = onAdd, enabled = canAdd, modifier = Modifier.fillMaxWidth()) {
                if (state.adding) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(10.dp))
                    Text(if (g != null) "Скачиваю…" else "Добавляю…")
                } else {
                    Icon(Icons.Outlined.CloudDownload, null)
                    Spacer(Modifier.width(10.dp))
                    Text("На полку и читать")
                }
            }
        }
    }
}
