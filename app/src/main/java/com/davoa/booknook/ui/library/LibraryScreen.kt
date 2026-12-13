@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)

package com.davoa.booknook.ui.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.davoa.booknook.appContainer
import com.davoa.booknook.data.db.BookEntity
import com.davoa.booknook.data.model.BookSource
import com.davoa.booknook.ui.components.BookCover
import com.davoa.booknook.ui.components.ShelfPlank
import kotlinx.coroutines.launch

private const val PER_SHELF = 3

@Composable
fun LibraryScreen(onOpen: (String) -> Unit, onOpenCatalog: () -> Unit) {
    val container = appContainer()
    val repo = container.repository
    val books by repo.library.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var importing by remember { mutableStateOf(false) }
    var sort by rememberSaveable { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<BookEntity?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            importing = true
            var ok = 0
            var lastError: String? = null
            for (uri in uris) {
                runCatching { repo.importFromUri(uri) }
                    .onSuccess { ok++ }
                    .onFailure { lastError = it.message ?: "неизвестная ошибка" }
            }
            importing = false
            val msg = when {
                lastError == null && ok == 1 -> "Книга добавлена на полку"
                lastError == null -> "Добавлено книг: $ok"
                ok == 0 -> "Не удалось открыть: $lastError"
                else -> "Добавлено $ok, часть файлов не открылась: $lastError"
            }
            snackbar.showSnackbar(msg)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Моя библиотека", fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { if (!importing) picker.launch(arrayOf("*/*")) },
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text(if (importing) "Открываю…" else "Добавить") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(
            Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            val list = books
            when {
                list == null -> Unit
                list.isEmpty() -> EmptyLibrary(onOpenCatalog)
                else -> {
                    val sorted = when (sort) {
                        1 -> list.sortedBy { it.title.lowercase() }
                        2 -> list.sortedBy { it.author.lowercase() }
                        else -> list
                    }
                    val current = list.filter { it.lastReadAt > 0 }.maxByOrNull { it.lastReadAt }
                    LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
                        if (current != null) {
                            item(key = "continue") {
                                ContinueCard(current, onClick = { onOpen(current.id) })
                            }
                        }
                        item(key = "header") {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    "На полках · ${list.size}",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Row(
                                Modifier.padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf("Недавние", "Название", "Автор").forEachIndexed { i, label ->
                                    FilterChip(selected = sort == i, onClick = { sort = i }, label = { Text(label) })
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                        items(sorted.chunked(PER_SHELF), key = { row -> row.first().id }) { row ->
                            Shelf(row, onOpen = onOpen, onLongPress = { selected = it })
                        }
                    }
                }
            }
        }
    }

    selected?.let { book ->
        BookInfoDialog(
            book = book,
            onDismiss = { selected = null },
            onRead = { selected = null; onOpen(book.id) },
            onDelete = {
                selected = null
                scope.launch {
                    repo.delete(book.id)
                    snackbar.showSnackbar("«${book.title}» убрана с полки")
                }
            },
        )
    }
}

@Composable
private fun Shelf(row: List<BookEntity>, onOpen: (String) -> Unit, onLongPress: (BookEntity) -> Unit) {
    Column(Modifier.padding(top = 8.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            row.forEach { book ->
                Box(
                    Modifier
                        .weight(1f)
                        .combinedClickable(onClick = { onOpen(book.id) }, onLongClick = { onLongPress(book) })
                ) {
                    BookCover(book.title, book.author, book.coverPath, Modifier.fillMaxWidth())
                    if (book.progress > 0f) {
                        LinearProgressIndicator(
                            progress = { book.progress },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(3.dp),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.4f),
                        )
                    }
                }
            }
            repeat(PER_SHELF - row.size) { Spacer(Modifier.weight(1f)) }
        }
        ShelfPlank(Modifier.padding(horizontal = 8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            row.forEach { book ->
                Column(Modifier.weight(1f)) {
                    Text(
                        book.title,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (book.author.isNotBlank()) {
                        Text(
                            book.author,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontStyle = FontStyle.Italic,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            repeat(PER_SHELF - row.size) { Spacer(Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun ContinueCard(book: BookEntity, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            BookCover(book.title, book.author, book.coverPath, Modifier.width(72.dp), elevation = 4)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Продолжить чтение",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    book.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (book.author.isNotBlank()) {
                    Text(
                        book.author,
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { book.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outlineVariant,
                )
                Text(
                    "${(book.progress * 100).toInt()}% · глава ${book.chapterIndex + 1} из ${book.chapterCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun EmptyLibrary(onOpenCatalog: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.AutoMirrored.Outlined.MenuBook,
            contentDescription = null,
            modifier = Modifier.size(72.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text("Полки пока пусты", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            "Добавьте книги EPUB или FB2 с телефона кнопкой «Добавить» или найдите что-нибудь в каталоге.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(20.dp))
        OutlinedButton(onClick = onOpenCatalog) { Text("Открыть каталог") }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth(0.6f)) { ShelfPlank() }
    }
}

@Composable
private fun BookInfoDialog(book: BookEntity, onDismiss: () -> Unit, onRead: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    val source = BookSource.entries.firstOrNull { it.name == book.source }?.label ?: book.source
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(book.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (book.author.isNotBlank()) Text(book.author, fontStyle = FontStyle.Italic)
                Text(
                    "$source · глав: ${book.chapterCount} · прочитано ${(book.progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                if (book.description.isNotBlank()) {
                    Text(book.description, style = MaterialTheme.typography.bodyMedium)
                }
                if (confirmDelete) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Убрать книгу с полки? Прогресс и закладки удалятся.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            if (confirmDelete) {
                Button(onClick = onDelete) { Text("Удалить") }
            } else {
                Button(onClick = onRead) { Text("Читать") }
            }
        },
        dismissButton = {
            if (confirmDelete) {
                TextButton(onClick = { confirmDelete = false }) { Text("Отмена") }
            } else {
                TextButton(onClick = { confirmDelete = true }) { Text("Удалить") }
            }
        },
    )
}
