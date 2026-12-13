package com.davoa.booknook.ui.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.davoa.booknook.appContainer
import com.davoa.booknook.data.db.BookEntity
import com.davoa.booknook.data.model.BookSource
import com.davoa.booknook.ui.LocalBottomBarSpace
import com.davoa.booknook.ui.catalog.Ornament
import com.davoa.booknook.ui.components.BookCover
import com.davoa.booknook.ui.components.ShelfPlank
import com.davoa.booknook.ui.components.appear
import com.davoa.booknook.ui.components.bouncyClick
import com.davoa.booknook.ui.components.imageModel
import com.davoa.booknook.ui.theme.LocalBookPalette
import kotlinx.coroutines.launch
import java.util.Calendar

private const val PER_SHELF = 3

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Доброе утро"
    in 12..17 -> "Добрый день"
    in 18..22 -> "Добрый вечер"
    else -> "Доброй ночи"
}

private fun booksWord(n: Int): String {
    val mod10 = n % 10
    val mod100 = n % 100
    return when {
        mod10 == 1 && mod100 != 11 -> "книга"
        mod10 in 2..4 && mod100 !in 12..14 -> "книги"
        else -> "книг"
    }
}

@Composable
fun LibraryScreen(onOpen: (String) -> Unit, onOpenCatalog: () -> Unit) {
    val repo = appContainer().repository
    val books by repo.library.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var importing by remember { mutableStateOf(false) }
    var sort by rememberSaveable { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<BookEntity?>(null) }
    val bottom = LocalBottomBarSpace.current
    val listState = rememberLazyListState()
    val expandedFab by remember { derivedStateOf { listState.firstVisibleItemIndex == 0 } }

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
                lastError == null && ok == 1 -> "Книга встала на полку"
                lastError == null -> "Добавлено: $ok ${booksWord(ok)}"
                ok == 0 -> "Не удалось открыть: $lastError"
                else -> "Добавлено $ok, часть файлов не открылась: $lastError"
            }
            snackbar.showSnackbar(msg)
        }
    }

    Box(Modifier.fillMaxSize()) {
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
                val reading = list.count { it.progress > 0f && it.progress < 0.99f }
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = bottom + 72.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(key = "header") {
                        Column(
                            Modifier
                                .statusBarsPadding()
                                .padding(horizontal = 20.dp)
                                .padding(top = 16.dp, bottom = 8.dp)
                        ) {
                            Text(
                                greeting(),
                                style = MaterialTheme.typography.labelLarge,
                                color = LocalBookPalette.current.gold,
                                modifier = Modifier.appear(0),
                            )
                            Text("Моя библиотека", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.appear(1))
                            Text(
                                "${list.size} ${booksWord(list.size)} на полках" + if (reading > 0) " · читаю $reading" else "",
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.appear(2),
                            )
                        }
                    }
                    if (current != null) {
                        item(key = "continue") {
                            ContinueCard(current, Modifier.appear(3), onClick = { onOpen(current.id) })
                        }
                    }
                    item(key = "sort") {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp)
                                .appear(4),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Полки", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                            SortSwitch(sort) { sort = it }
                        }
                    }
                    itemsIndexed(sorted.chunked(PER_SHELF), key = { _, row -> "shelf-" + row.first().id }) { shelfIndex, row ->
                        Shelf(
                            row = row,
                            shelfIndex = shelfIndex,
                            onOpen = onOpen,
                            onLongPress = { selected = it },
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { if (!importing) picker.launch(arrayOf("*/*")) },
            expanded = expandedFab || books.isNullOrEmpty(),
            icon = {
                if (importing) {
                    androidx.compose.material3.CircularProgressIndicator(
                        Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Icon(Icons.Outlined.Add, null)
                }
            },
            text = { Text(if (importing) "Открываю…" else "Добавить книгу") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = bottom + 4.dp),
        )
        SnackbarHost(
            snackbar,
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottom + 72.dp)
        )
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
private fun SortSwitch(selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(3.dp)
    ) {
        listOf("Недавние", "А–Я", "Автор").forEachIndexed { i, label ->
            val active = i == selected
            val bg by androidx.compose.animation.animateColorAsState(
                if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                label = "sort",
            )
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(11.dp))
                    .background(bg)
                    .clickable { onSelect(i) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
private fun Shelf(
    row: List<BookEntity>,
    shelfIndex: Int,
    onOpen: (String) -> Unit,
    onLongPress: (BookEntity) -> Unit,
) {
    Column(Modifier.padding(top = 14.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            row.forEachIndexed { i, book ->
                Box(
                    Modifier
                        .weight(1f)
                        .appear(shelfIndex * PER_SHELF + i + 4, book.id)
                        .bouncyClick(onLongClick = { onLongPress(book) }) { onOpen(book.id) }
                ) {
                    BookCover(book.title, book.author, book.coverPath, Modifier.fillMaxWidth(), elevation = 10)
                    if (book.progress > 0f) {
                        LinearProgressIndicator(
                            progress = { book.progress },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(3.dp),
                            color = LocalBookPalette.current.gold,
                            trackColor = Color.Black.copy(alpha = 0.35f),
                            drawStopIndicator = {},
                        )
                    }
                }
            }
            repeat(PER_SHELF - row.size) { Spacer(Modifier.weight(1f)) }
        }
        ShelfPlank(Modifier.padding(horizontal = 10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            row.forEach { book ->
                Column(Modifier.weight(1f)) {
                    Text(
                        book.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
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
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun ContinueCard(book: BookEntity, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalBookPalette.current
    val shape = RoundedCornerShape(22.dp)
    val progress = remember(book.id) { Animatable(0f) }
    LaunchedEffect(book.id, book.progress) {
        progress.animateTo(book.progress, tween(1100, delayMillis = 250, easing = FastOutSlowInEasing))
    }

    Box(
        modifier
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .fillMaxWidth()
            .bouncyClick(pressedScale = 0.97f, onClick = onClick)
            .clip(shape)
            .background(palette.card)
            .border(1.dp, palette.gold.copy(alpha = 0.35f), shape)
    ) {
        if (book.coverPath != null) {
            AsyncImage(
                model = imageModel(book.coverPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .blur(36.dp)
                    .graphicsLayer { alpha = if (palette.isDark) 0.45f else 0.35f },
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .background(Brush.horizontalGradient(listOf(palette.card.copy(alpha = 0.3f), palette.card.copy(alpha = 0.9f))))
        )
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            BookCover(book.title, book.author, book.coverPath, Modifier.width(86.dp), elevation = 12)
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AutoStories, null, Modifier.size(16.dp), tint = palette.gold)
                    Spacer(Modifier.width(6.dp))
                    Text("Продолжить чтение", style = MaterialTheme.typography.labelLarge, color = palette.gold)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    book.title,
                    style = MaterialTheme.typography.titleLarge,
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
                Spacer(Modifier.height(14.dp))
                LinearProgressIndicator(
                    progress = { progress.value },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = palette.gold,
                    trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
                Text(
                    "${(progress.value * 100).toInt()}% · глава ${book.chapterIndex + 1} из ${book.chapterCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun EmptyLibrary(onOpenCatalog: () -> Unit) {
    val bob = rememberInfiniteTransition(label = "bob")
    val dy by bob.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dy",
    )
    val bottom = LocalBottomBarSpace.current
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 32.dp)
            .padding(bottom = bottom),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.AutoMirrored.Outlined.MenuBook,
            contentDescription = null,
            modifier = Modifier
                .size(88.dp)
                .graphicsLayer { translationY = dy.dp.toPx() }
                .appear(0),
            tint = LocalBookPalette.current.gold,
        )
        Box(Modifier.width(180.dp).appear(1)) { ShelfPlank() }
        Spacer(Modifier.height(20.dp))
        Text("Полки пока пусты", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.appear(2))
        Spacer(Modifier.height(10.dp))
        Text(
            "Добавьте свои EPUB и FB2 или загляните в каталог — там классика и веб-новеллы.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.appear(3),
        )
        Spacer(Modifier.height(24.dp))
        FilledTonalButton(onClick = onOpenCatalog, modifier = Modifier.appear(4)) { Text("Открыть каталог") }
    }
}

@Composable
private fun BookInfoDialog(book: BookEntity, onDismiss: () -> Unit, onRead: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by remember { mutableStateOf(false) }
    val source = BookSource.entries.firstOrNull { it.name == book.source }?.label ?: book.source
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LocalBookPalette.current.card,
        title = { Text(book.title, style = MaterialTheme.typography.headlineSmall) },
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
                    Box(Modifier.align(Alignment.CenterHorizontally)) { Ornament(LocalBookPalette.current.gold) }
                    Spacer(Modifier.height(8.dp))
                    Text(book.description, style = MaterialTheme.typography.bodyMedium)
                }
                AnimatedVisibility(confirmDelete, enter = fadeIn() + slideInVertically { -it / 2 }, exit = fadeOut() + slideOutVertically()) {
                    Text(
                        "Убрать книгу с полки? Прогресс и закладки удалятся.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 12.dp),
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
