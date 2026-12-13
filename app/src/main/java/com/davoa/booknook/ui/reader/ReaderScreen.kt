@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.davoa.booknook.ui.reader

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import com.davoa.booknook.data.PageAnim
import com.davoa.booknook.ui.theme.AppFonts
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.davoa.booknook.appContainer
import com.davoa.booknook.data.ReadMode
import com.davoa.booknook.data.ReaderSettings
import com.davoa.booknook.data.model.Block
import com.davoa.booknook.data.model.BookSource
import com.davoa.booknook.data.model.Chapter
import com.davoa.booknook.data.model.Img
import com.davoa.booknook.ui.components.imageModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class Sheet { TOC, BOOKMARKS, SETTINGS }

@Composable
fun ReaderScreen(bookId: String, onBack: () -> Unit) {
    val container = appContainer()
    val vm: ReaderViewModel = viewModel(key = "reader_$bookId") { ReaderViewModel(bookId, container.repository) }
    val state by vm.state.collectAsStateWithLifecycle()
    val position by vm.position.collectAsStateWithLifecycle()
    val settingsOrNull by container.settings.flow.collectAsStateWithLifecycle(initialValue = null)
    val settings = settingsOrNull ?: return

    var menuVisible by remember { mutableStateOf(false) }
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val theme = settings.theme

    SystemBars(hidden = !menuVisible, lightBars = !theme.isDark, keepScreenOn = settings.keepScreenOn)

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            vm.messageShown()
        }
    }

    val updateSettings: ((ReaderSettings) -> ReaderSettings) -> Unit = { t ->
        scope.launch { container.settings.update(t) }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(theme.background)
            .readerPaper(theme)
    ) {
        val chapter = state.chapter
        val toggleMenu = { menuVisible = !menuVisible }
        when {
            chapter != null -> {
                if (settings.mode == ReadMode.PAGE) {
                    PagedReader(state, chapter, settings, vm, toggleMenu)
                } else {
                    ScrollReader(state, chapter, settings, vm, toggleMenu)
                }
            }

            state.error != null -> ErrorView(state.error ?: "", settings, onRetry = vm::retry, onBack = onBack)
            else -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = theme.text)
        }

        if (chapter != null && state.loading) {
            LinearProgressIndicator(
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
            )
        }
        if (chapter != null && state.error != null) {
            Surface(
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp),
                tonalElevation = 6.dp,
                shape = MaterialTheme.shapes.medium,
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(state.error ?: "", modifier = Modifier.weight(1f, fill = false), maxLines = 2)
                    TextButton(onClick = vm::retry) { Text("Повторить") }
                }
            }
        }

        AnimatedVisibility(
            visible = menuVisible,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            val bookmarked = vm.isBookmarked(state, position) != null
            TopMenu(
                title = state.book?.title.orEmpty(),
                chapterTitle = state.toc.getOrNull(state.chapterIndex)?.title.orEmpty(),
                bookmarked = bookmarked,
                canRefresh = state.book?.source == BookSource.ROYALROAD.name,
                onBack = onBack,
                onBookmark = vm::toggleBookmark,
                onRefresh = vm::refreshChapters,
            )
        }
        AnimatedVisibility(
            visible = menuVisible,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            BottomMenu(
                chapterIndex = state.chapterIndex,
                chapterCount = state.toc.size,
                progress = state.book?.let { ((state.chapterIndex + position.toFloat() / (state.chapter?.blocks?.size ?: 1).coerceAtLeast(1)) / state.toc.size.coerceAtLeast(1)) } ?: 0f,
                onChapter = { vm.openChapter(it, 0) },
                onToc = { sheet = Sheet.TOC },
                onBookmarks = { sheet = Sheet.BOOKMARKS },
                onSettings = { sheet = Sheet.SETTINGS },
            )
        }
        SnackbarHost(
            snackbar,
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (menuVisible) 140.dp else 16.dp)
        )
    }

    when (sheet) {
        Sheet.TOC -> TocSheet(
            toc = state.toc.map { it.title },
            current = state.chapterIndex,
            onPick = { i -> sheet = null; menuVisible = false; vm.openChapter(i, 0) },
            onDismiss = { sheet = null },
        )

        Sheet.BOOKMARKS -> BookmarksSheet(
            state = state,
            onPick = { b -> sheet = null; menuVisible = false; vm.openChapter(b.chapterIndex, b.blockIndex) },
            onDelete = { vm.deleteBookmark(it.id) },
            onDismiss = { sheet = null },
        )

        Sheet.SETTINGS -> ModalBottomSheet(
            onDismissRequest = { sheet = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            ReaderSettingsPanel(
                settings = settings,
                onChange = updateSettings,
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
            )
        }

        null -> Unit
    }
}

// ---------------------------------------------------------------------------- paging mode

@Composable
private fun PagedReader(
    state: ReaderState,
    chapter: Chapter,
    settings: ReaderSettings,
    vm: ReaderViewModel,
    onToggleMenu: () -> Unit,
) {
    val language = remember(chapter) { detectLanguage(chapter) }
    val styles = remember(settings, language) { readerStyles(settings, language) }
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val toggle by rememberUpdatedState(onToggleMenu)
    val theme = settings.theme
    val infoStyle = TextStyle(
        fontSize = 13.sp,
        fontFamily = AppFonts.cormorant,
        fontWeight = FontWeight.SemiBold,
        color = theme.text.copy(alpha = 0.5f),
        letterSpacing = 0.6.sp,
    )
    val insets = WindowInsets.systemBarsIgnoringVisibility.asPaddingValues()
    val topInset = insets.calculateTopPadding()
    val bottomInset = insets.calculateBottomPadding()
    val headerH = 40.dp
    val footerH = 36.dp
    val margin = settings.margin.dp

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val textWidthPx = with(density) { (maxWidth - margin * 2).roundToPx() }.coerceAtLeast(1)
        val textHeightDp = maxHeight - topInset - bottomInset - headerH - footerH
        val textHeightPx = with(density) { textHeightDp.roundToPx() }.coerceAtLeast(1)
        val paraSpacing = with(density) { (settings.fontSize * if (settings.indent) 0.25f else 0.7f).sp.toPx() }
        val headingSpacing = with(density) { (settings.fontSize * 1.4f).sp.toPx() }

        val pages = remember(chapter, settings, language, textWidthPx, textHeightPx) {
            Paginator.paginate(chapter.blocks, measurer, styles, textWidthPx, textHeightPx, paraSpacing, headingSpacing)
        }
        val hasPrev = state.chapterIndex > 0
        val hasNext = state.chapterIndex < state.toc.lastIndex
        val offset = if (hasPrev) 1 else 0
        val total = pages.size + offset + if (hasNext) 1 else 0
        val chapterTitle = state.toc.getOrNull(state.chapterIndex)?.title ?: chapter.title

        key(state.openToken, pages) {
            val pagerState = rememberPagerState(
                initialPage = offset + Paginator.pageFor(pages, vm.currentBlock),
            ) { total }

            LaunchedEffect(pagerState) {
                snapshotFlow { pagerState.settledPage }.collect { p ->
                    when {
                        hasPrev && p == 0 -> vm.openChapter(state.chapterIndex - 1, CHAPTER_END)
                        hasNext && p == total - 1 -> vm.openChapter(state.chapterIndex + 1, 0)
                        else -> pages.getOrNull(p - offset)?.let { vm.onPosition(it.firstBlock) }
                    }
                }
            }

            val animated = settings.pageAnim != PageAnim.NONE
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(pagerState, total, animated) {
                        detectTapGestures { o ->
                            val third = size.width / 3f
                            val target = when {
                                o.x < third -> pagerState.currentPage - 1
                                o.x > size.width - third -> pagerState.currentPage + 1
                                else -> null
                            }
                            if (target == null) {
                                toggle()
                            } else {
                                val t = target.coerceIn(0, total - 1)
                                scope.launch {
                                    if (animated) {
                                        pagerState.animateScrollToPage(t, animationSpec = tween(420, easing = FastOutSlowInEasing))
                                    } else {
                                        pagerState.scrollToPage(t)
                                    }
                                }
                            }
                        }
                    },
            ) { p ->
                val page = pages.getOrNull(p - offset)
                Box(
                    Modifier
                        .fillMaxSize()
                        .pageTurnEffect(settings.pageAnim) {
                            (pagerState.currentPage - p) + pagerState.currentPageOffsetFraction
                        }
                        .background(theme.background)
                        .readerPaper(theme)
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(top = topInset, bottom = bottomInset)
                            .padding(horizontal = margin)
                    ) {
                        // running head, like in a printed book
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(headerH),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                chapterTitle.uppercase(),
                                style = infoStyle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(textHeightDp)
                        ) {
                            if (page == null) {
                                ChapterTurn(
                                    text = if (hasPrev && p == 0) "Предыдущая глава" else "Следующая глава",
                                    settings = settings,
                                )
                            } else {
                                PageView(page)
                            }
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(footerH),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (page != null) {
                                val n = p - offset + 1
                                val bookPercent = ((state.chapterIndex + n.toFloat() / pages.size) /
                                    state.toc.size.coerceAtLeast(1) * 100).roundToInt()
                                Text("— $n —", style = infoStyle.copy(fontSize = 14.sp))
                                Text(
                                    "$bookPercent%",
                                    style = infoStyle.copy(fontSize = 11.sp),
                                    modifier = Modifier.align(Alignment.CenterEnd),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Page transition. [offsetOf] returns how far this page is from the settled position:
 * > 0 for the page underneath (lower index), < 0 for the page coming in on top.
 */
private fun Modifier.pageTurnEffect(anim: PageAnim, offsetOf: () -> Float): Modifier = when (anim) {
    PageAnim.SLIDE -> this
    PageAnim.NONE -> this
    PageAnim.COVER -> this
        .graphicsLayer {
            val o = offsetOf()
            if (o > 0f) {
                // the lower page stays in place instead of sliding away
                translationX = o.coerceIn(0f, 1f) * size.width
            }
        }
        .drawWithContent {
            val o = offsetOf()
            if (o < 0f && o > -1f) {
                // soft shadow cast by the sheet being turned
                val w = 26.dp.toPx()
                val strength = (1f + o).coerceIn(0f, 1f)
                drawRect(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.10f + 0.25f * strength)),
                        startX = -w,
                        endX = 0f,
                    ),
                    topLeft = Offset(-w, 0f),
                    size = Size(w, size.height),
                )
            }
            drawContent()
            if (o > 0f) {
                // the uncovered page is in the shadow of the sheet above it
                drawRect(Color.Black.copy(alpha = 0.22f * (1f - o.coerceIn(0f, 1f))))
            }
            if (o < 0f && o > -1f) {
                // light falling on the curved edge of the moving sheet
                val w = 18.dp.toPx()
                drawRect(
                    Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.10f), Color.Transparent), 0f, w),
                    size = Size(w, size.height),
                )
            }
        }
}

/** Russian or not — chooses the hyphenation dictionary. */
private fun detectLanguage(chapter: Chapter): String {
    val sample = chapter.blocks.asSequence()
        .filterIsInstance<com.davoa.booknook.data.model.Para>()
        .take(10)
        .joinToString(" ") { p -> p.spans.joinToString("") { it.t } }
    val letters = sample.count { it.isLetter() }
    if (letters == 0) return "ru"
    val cyr = sample.count { it in '\u0400'..'\u04FF' }
    return if (cyr * 2 >= letters) "ru" else "en"
}

@Composable
private fun PageView(page: Page) {
    val density = LocalDensity.current
    Column(Modifier.fillMaxSize()) {
        page.items.forEach { item ->
            if (item.topSpacing > 0f) Spacer(Modifier.height(with(density) { item.topSpacing.toDp() }))
            when (item) {
                is PageItem.TextPart -> Text(item.text, style = item.style, modifier = Modifier.fillMaxWidth())
                is PageItem.ImagePart -> AsyncImage(
                    model = imageModel(item.path),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(with(density) { item.height.toDp() }),
                )
            }
        }
    }
}

@Composable
private fun ChapterTurn(text: String, settings: ReaderSettings) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text,
            color = settings.theme.text.copy(alpha = 0.6f),
            fontFamily = settings.font.family,
            fontStyle = FontStyle.Italic,
            fontSize = 16.sp,
        )
    }
}

// ---------------------------------------------------------------------------- scroll mode

@Composable
private fun ScrollReader(
    state: ReaderState,
    chapter: Chapter,
    settings: ReaderSettings,
    vm: ReaderViewModel,
    onToggleMenu: () -> Unit,
) {
    val language = remember(chapter) { detectLanguage(chapter) }
    val styles = remember(settings, language) { readerStyles(settings, language) }
    val toggle by rememberUpdatedState(onToggleMenu)
    val paraSpacing = (settings.fontSize * if (settings.indent) 0.25f else 0.7f).dp
    val blocks = chapter.blocks

    key(state.openToken) {
        val startItem = when {
            vm.currentBlock == CHAPTER_END -> blocks.size
            vm.currentBlock <= 0 -> 0
            else -> (vm.currentBlock + 1).coerceAtMost(blocks.size)
        }
        val listState = rememberLazyListState(initialFirstVisibleItemIndex = startItem)
        LaunchedEffect(listState) {
            snapshotFlow { listState.firstVisibleItemIndex }.collect { i ->
                vm.onPosition((i - 1).coerceIn(0, (blocks.size - 1).coerceAtLeast(0)))
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBarsIgnoringVisibility)
                .pointerInput(Unit) { detectTapGestures { toggle() } }
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = settings.margin.dp, vertical = 16.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "top") {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (state.chapterIndex > 0) {
                            TextButton(onClick = { vm.openChapter(state.chapterIndex - 1, CHAPTER_END) }) {
                                Text("← Предыдущая глава", color = settings.theme.text.copy(alpha = 0.7f))
                            }
                        }
                        Text(
                            "Глава ${state.chapterIndex + 1} из ${state.toc.size}",
                            color = settings.theme.text.copy(alpha = 0.5f),
                            fontSize = 12.sp,
                            fontFamily = settings.font.family,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                }
                val capIndex = dropCapIndex(blocks)
                itemsIndexed(blocks) { i, block ->
                    ScrollBlock(block, styles, paraSpacing, i == capIndex)
                }
                item(key = "bottom") {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (state.chapterIndex < state.toc.lastIndex) {
                            OutlinedButton(onClick = { vm.openChapter(state.chapterIndex + 1, 0) }) {
                                Text("Следующая глава →", color = settings.theme.text)
                            }
                        } else {
                            Text(
                                "Конец книги",
                                color = settings.theme.text.copy(alpha = 0.6f),
                                fontStyle = FontStyle.Italic,
                                fontFamily = settings.font.family,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScrollBlock(block: Block, styles: ReaderStyles, paraSpacing: androidx.compose.ui.unit.Dp, dropCap: Boolean) {
    when (block) {
        is Img -> AsyncImage(
            model = imageModel(block.path),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .padding(vertical = 12.dp),
        )

        is com.davoa.booknook.data.model.Heading -> Text(
            remember(block, styles) { readerText(block, styles, false) },
            style = styles.forBlock(block),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp, bottom = 12.dp),
        )

        is com.davoa.booknook.data.model.Para -> {
            val text = remember(block, styles, dropCap) { readerText(block, styles, dropCap) }
            Text(text, style = styles.body, modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = paraSpacing))
        }
    }
}

// ---------------------------------------------------------------------------- menus & sheets

@Composable
private fun TopMenu(
    title: String,
    chapterTitle: String,
    bookmarked: Boolean,
    canRefresh: Boolean,
    onBack: () -> Unit,
    onBookmark: () -> Unit,
    onRefresh: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 3.dp, shadowElevation = 4.dp) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Назад") }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(chapterTitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (canRefresh) {
                IconButton(onClick = onRefresh) { Icon(Icons.Outlined.Refresh, "Проверить новые главы") }
            }
            IconButton(onClick = onBookmark) {
                Icon(
                    if (bookmarked) Icons.Outlined.Bookmark else Icons.Outlined.BookmarkBorder,
                    "Закладка",
                    tint = if (bookmarked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun BottomMenu(
    chapterIndex: Int,
    chapterCount: Int,
    progress: Float,
    onChapter: (Int) -> Unit,
    onToc: () -> Unit,
    onBookmarks: () -> Unit,
    onSettings: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 3.dp, shadowElevation = 4.dp) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            if (chapterCount > 1) {
                var dragValue by remember(chapterIndex) { mutableFloatStateOf(chapterIndex.toFloat()) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onChapter(chapterIndex - 1) }, enabled = chapterIndex > 0) {
                        Icon(Icons.Outlined.SkipPrevious, "Предыдущая глава")
                    }
                    Slider(
                        value = dragValue,
                        onValueChange = { dragValue = it },
                        onValueChangeFinished = {
                            val target = dragValue.roundToInt()
                            if (target != chapterIndex) onChapter(target)
                        },
                        valueRange = 0f..(chapterCount - 1).toFloat(),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { onChapter(chapterIndex + 1) }, enabled = chapterIndex < chapterCount - 1) {
                        Icon(Icons.Outlined.SkipNext, "Следующая глава")
                    }
                }
                Text(
                    "Глава ${dragValue.roundToInt() + 1} из $chapterCount · прочитано ${(progress * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                MenuAction(Icons.AutoMirrored.Outlined.FormatListBulleted, "Оглавление", onToc)
                MenuAction(Icons.Outlined.Bookmarks, "Закладки", onBookmarks)
                MenuAction(Icons.Outlined.FormatSize, "Текст", onSettings)
            }
        }
    }
}

@Composable
private fun MenuAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(
        Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, label)
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun TocSheet(toc: List<String>, current: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            "Оглавление",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        val list = rememberLazyListState(initialFirstVisibleItemIndex = (current - 3).coerceAtLeast(0))
        LazyColumn(state = list, contentPadding = PaddingValues(bottom = 32.dp)) {
            itemsIndexed(toc) { i, title ->
                val isCurrent = i == current
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onPick(i) }
                        .background(if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface.copy(alpha = 0f))
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${i + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(40.dp),
                    )
                    Text(
                        title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun BookmarksSheet(
    state: ReaderState,
    onPick: (com.davoa.booknook.data.db.BookmarkEntity) -> Unit,
    onDelete: (com.davoa.booknook.data.db.BookmarkEntity) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Text(
            "Закладки",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
        )
        if (state.bookmarks.isEmpty()) {
            Text(
                "Закладок пока нет. Откройте меню во время чтения и нажмите на ленточку вверху.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            )
            Spacer(Modifier.height(32.dp))
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 32.dp)) {
                itemsIndexed(state.bookmarks, key = { _, b -> b.id }) { _, b ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPick(b) }
                            .padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(b.chapterTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (b.snippet.isNotBlank()) {
                                Text(
                                    "«${b.snippet}…»",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(onClick = { onDelete(b) }) { Icon(Icons.Outlined.Delete, "Удалить") }
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 20.dp))
                }
            }
        }
    }
}

@Composable
private fun ErrorView(message: String, settings: ReaderSettings, onRetry: () -> Unit, onBack: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(message, color = settings.theme.text, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Назад")
            }
            Button(onClick = onRetry) {
                Text("Повторить")
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.size(18.dp))
            }
        }
    }
}

/** Hides the system bars while reading and keeps the screen awake if requested. */
@Composable
private fun SystemBars(hidden: Boolean, lightBars: Boolean, keepScreenOn: Boolean) {
    val view = LocalView.current
    val appLight = !com.davoa.booknook.ui.theme.LocalBookPalette.current.isDark
    DisposableEffect(hidden, lightBars) {
        val window = (view.context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = lightBars
            controller.isAppearanceLightNavigationBars = lightBars
            if (hidden) {
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            if (window != null) {
                val c = WindowCompat.getInsetsController(window, view)
                c.show(WindowInsetsCompat.Type.systemBars())
                c.isAppearanceLightStatusBars = appLight
                c.isAppearanceLightNavigationBars = appLight
            }
        }
    }
    DisposableEffect(keepScreenOn) {
        view.keepScreenOn = keepScreenOn
        onDispose { view.keepScreenOn = false }
    }
}
