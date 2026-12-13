package com.davoa.booknook.ui.catalog

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.davoa.booknook.ui.LocalBottomBarSpace
import com.davoa.booknook.ui.components.BookCover
import com.davoa.booknook.ui.components.CoverShape
import com.davoa.booknook.ui.components.appear
import com.davoa.booknook.ui.components.IlluminatedTitle
import com.davoa.booknook.ui.components.parchment
import com.davoa.booknook.ui.components.stitched
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.davoa.booknook.ui.components.bouncyClick
import com.davoa.booknook.ui.components.sharedBounds
import com.davoa.booknook.ui.components.shimmer
import com.davoa.booknook.ui.theme.LocalBookPalette

/** A unified grid cell for both catalogs. */
private data class CatalogCell(
    val key: String,
    val title: String,
    val author: String,
    val cover: String?,
    val meta: String,
    val open: () -> Unit,
)

private sealed interface ListUi {
    data object Loading : ListUi
    data class Error(val message: String) : ListUi
    data object Empty : ListUi
    data object Content : ListUi
}

@Composable
fun CatalogScreen(onOpenDetail: () -> Unit) {
    val vm = catalogViewModel()
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(16.dp))
            IlluminatedTitle("Каталог", Modifier.appear(0))
            Text(
                "Классика из общественного достояния и веб-новеллы",
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            SegmentedSwitch(
                options = listOf("Классика", "Веб-новеллы"),
                selected = tab,
                onSelect = { tab = it },
            )
        }

        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally(tween(320)) { it / 5 * dir } + fadeIn(tween(320))) togetherWith
                    (slideOutHorizontally(tween(260)) { -it / 5 * dir } + fadeOut(tween(200)))
            },
            label = "catalogTab",
            modifier = Modifier.fillMaxSize(),
        ) { t ->
            if (t == 0) GutenbergTab(vm, onOpenDetail) else RoyalRoadTab(vm, onOpenDetail)
        }
    }
}

@Composable
private fun SegmentedSwitch(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val p = LocalBookPalette.current
    val shape = RoundedCornerShape(24.dp)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(shape)
            .parchment(
                top = Color(0xFF4A2C17),
                bottom = Color(0xFF2A170B),
                stain = Color.Black,
                fiber = Color(0xFFE0B97A),
                edge = Color.Black,
                dark = true,
                seed = 9,
                edgeBurn = false,
            )
            .stitched(p.gold.copy(alpha = 0.55f), corner = 24.dp, inset = 4.dp)
            .padding(6.dp)
    ) {
        val segment = maxWidth / options.size
        val offset by animateDpAsState(
            segment * selected,
            spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            label = "segment",
        )
        Box(
            Modifier
                .offset(x = offset)
                .width(segment)
                .fillMaxHeight()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(p.goldLight, p.gold, p.goldDark)))
        )
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { i, label ->
                val active = i == selected
                val color by animateColorAsState(
                    if (active) Color(0xFF2A1A08) else Color(0xFFE8D5AE).copy(alpha = 0.8f),
                    tween(250),
                    label = "segText",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(remember { MutableInteractionSource() }, null) { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = MaterialTheme.typography.titleMedium, color = color)
                }
            }
        }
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
        shape = RoundedCornerShape(24.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            focusedBorderColor = LocalBookPalette.current.gold,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus(); onSearch() }),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    )
}

@Composable
private fun LoadMoreOnScroll(state: LazyGridState, onLoadMore: () -> Unit) {
    val nearEnd by remember {
        derivedStateOf {
            val info = state.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 4
        }
    }
    LaunchedEffect(nearEnd) { if (nearEnd) onLoadMore() }
}

@Composable
private fun GutenbergTab(vm: CatalogViewModel, onOpenDetail: () -> Unit) {
    val s by vm.gutenberg.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { if (!s.loaded && !s.loading) vm.searchGutenberg() }

    Column(Modifier.fillMaxSize()) {
        SearchField(s.query, "Название или автор", vm::setGutenbergQuery, vm::searchGutenberg)
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("ru" to "Русский", "en" to "English", "" to "Все языки").forEach { (code, label) ->
                FilterChip(
                    selected = s.language == code,
                    onClick = { vm.setLanguage(code) },
                    label = { Text(label) },
                    shape = RoundedCornerShape(16.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    ),
                )
            }
        }
        val ui = when {
            s.items.isNotEmpty() -> ListUi.Content
            s.loading || !s.loaded -> ListUi.Loading
            s.error != null -> ListUi.Error(s.error ?: "")
            else -> ListUi.Empty
        }
        val cells = s.items.map { b ->
            CatalogCell(
                key = "cover-g-${b.id}",
                title = b.title,
                author = b.author,
                cover = b.cover,
                meta = "",
                open = { vm.openGutenberg(b); onOpenDetail() },
            )
        }
        CatalogBody(
            ui = ui,
            cells = cells,
            loadingMore = s.loading && s.items.isNotEmpty(),
            moreError = s.error.takeIf { s.items.isNotEmpty() },
            caption = "Project Gutenberg · книги в общественном достоянии",
            onRetry = vm::searchGutenberg,
            onLoadMore = vm::moreGutenberg,
        )
    }
}

@Composable
private fun RoyalRoadTab(vm: CatalogViewModel, onOpenDetail: () -> Unit) {
    val s by vm.royalRoad.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { if (!s.loaded && !s.loading) vm.searchRoyalRoad() }

    Column(Modifier.fillMaxSize()) {
        SearchField(s.query, "Поиск на Royal Road", vm::setRoyalRoadQuery, vm::searchRoyalRoad)
        val ui = when {
            s.items.isNotEmpty() -> ListUi.Content
            s.loading || !s.loaded -> ListUi.Loading
            s.error != null -> ListUi.Error(s.error ?: "")
            else -> ListUi.Empty
        }
        val cells = s.items.map { item ->
            CatalogCell(
                key = "cover-rr-${item.url}",
                title = item.title,
                author = "",
                cover = item.cover,
                meta = "",
                open = { vm.openRoyalRoad(item); onOpenDetail() },
            )
        }
        CatalogBody(
            ui = ui,
            cells = cells,
            loadingMore = s.loading && s.items.isNotEmpty(),
            moreError = s.error.takeIf { s.items.isNotEmpty() },
            caption = if (s.query.isBlank()) "Лучшие по рейтингу · публикуются авторами бесплатно (англ.)" else "Результаты поиска",
            onRetry = vm::searchRoyalRoad,
            onLoadMore = vm::moreRoyalRoad,
        )
    }
}

@Composable
private fun CatalogBody(
    ui: ListUi,
    cells: List<CatalogCell>,
    loadingMore: Boolean,
    moreError: String?,
    caption: String,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    val bottom = LocalBottomBarSpace.current
    AnimatedContent(
        targetState = ui,
        contentKey = { it::class },
        transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(180)) },
        label = "catalogBody",
        modifier = Modifier.fillMaxSize(),
    ) { state ->
        when (state) {
            ListUi.Loading -> SkeletonGrid(bottom)
            is ListUi.Error -> Message(
                icon = { Icon(Icons.Outlined.CloudOff, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary) },
                title = "Каталог не загрузился",
                text = state.message,
                action = "Повторить",
                onAction = onRetry,
            )

            ListUi.Empty -> Message(
                icon = { Icon(Icons.Outlined.SearchOff, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary) },
                title = "Ничего не нашлось",
                text = "Попробуйте другое название или имя автора",
                action = null,
                onAction = {},
            )

            ListUi.Content -> {
                val grid = rememberLazyGridState()
                LoadMoreOnScroll(grid, onLoadMore)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    state = grid,
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = bottom + 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            caption,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    items(cells, key = { it.key }) { cell ->
                        val index = cells.indexOf(cell)
                        CoverCell(cell, Modifier.appear(index, cell.key))
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                loadingMore -> CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.5.dp)
                                moreError != null -> Text(
                                    "$moreError · нажмите, чтобы повторить",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.labelMedium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.clickable { onLoadMore() },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverCell(cell: CatalogCell, modifier: Modifier = Modifier) {
    Column(modifier.bouncyClick(onClick = cell.open)) {
        BookCover(
            cell.title,
            cell.author,
            cell.cover,
            Modifier
                .fillMaxWidth()
                .sharedBounds(cell.key),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            cell.title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (cell.author.isNotBlank()) {
            Text(
                cell.author,
                style = MaterialTheme.typography.labelSmall,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SkeletonGrid(bottom: androidx.compose.ui.unit.Dp) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = bottom),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        userScrollEnabled = false,
        modifier = Modifier.fillMaxSize(),
    ) {
        items(12) {
            Column {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(2f / 3f)
                        .clip(CoverShape)
                        .shimmer()
                )
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier
                        .fillMaxWidth(0.9f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .shimmer()
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .fillMaxWidth(0.6f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .shimmer()
                )
            }
        }
    }
}

@Composable
fun Message(
    icon: @Composable () -> Unit,
    title: String,
    text: String,
    action: String?,
    onAction: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp)
            .padding(bottom = 120.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.appear(0)) { icon() }
        Spacer(Modifier.height(16.dp))
        IlluminatedTitle(title, Modifier.appear(1), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.appear(2),
        )
        if (action != null) {
            Spacer(Modifier.height(20.dp))
            FilledTonalButton(onClick = onAction, modifier = Modifier.appear(3)) { Text(action) }
        }
    }
}
