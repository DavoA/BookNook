package com.davoa.booknook.ui.catalog

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.davoa.booknook.ui.components.BookCover
import com.davoa.booknook.ui.components.appear
import com.davoa.booknook.ui.components.IlluminatedTitle
import com.davoa.booknook.ui.components.Ornament
import com.davoa.booknook.ui.components.ScrollInk
import com.davoa.booknook.ui.components.ScrollInkSoft
import com.davoa.booknook.ui.components.ScrollPanel
import com.davoa.booknook.ui.components.ScrollRubric
import com.davoa.booknook.ui.components.imageModel
import com.davoa.booknook.ui.components.sharedBounds
import com.davoa.booknook.ui.components.shimmer
import com.davoa.booknook.ui.theme.LocalBookPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BookDetailScreen(onBack: () -> Unit, onRead: (String) -> Unit) {
    val vm = catalogViewModel()
    val detail by vm.detail.collectAsStateWithLifecycle()
    val d = detail
    if (d == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val palette = LocalBookPalette.current
    val g = d.gutenberg
    val r = d.rrDetails
    val title = g?.title ?: r?.title?.takeIf { it.isNotBlank() } ?: d.royalRoad?.title.orEmpty()
    val author = g?.author ?: r?.author.orEmpty()
    val cover = g?.cover ?: r?.cover ?: d.royalRoad?.cover
    val description = when {
        g != null -> d.gDetails?.summary.orEmpty()
        else -> r?.description?.takeIf { it.isNotBlank() } ?: d.royalRoad?.description.orEmpty()
    }
    val background = MaterialTheme.colorScheme.background

    Box(Modifier.fillMaxSize()) {
        // Blurred cover backdrop
        if (cover != null) {
            AsyncImage(
                model = imageModel(cover),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp)
                    .blur(48.dp)
                    .graphicsLayer { alpha = 0.6f },
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(440.dp)
                .background(Brush.verticalGradient(listOf(background.copy(alpha = 0.2f), background.copy(alpha = 0.75f), background)))
        )

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                    ),
                ) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Назад") }
            }

            BookCover(
                title,
                author,
                cover,
                Modifier
                    .width(176.dp)
                    .sharedBounds(d.sharedKey),
                elevation = 18,
            )

            Spacer(Modifier.height(24.dp))
            IlluminatedTitle(
                title,
                Modifier
                    .padding(horizontal = 28.dp)
                    .appear(0),
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
            if (author.isNotBlank()) {
                Text(
                    author,
                    style = MaterialTheme.typography.titleMedium,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(horizontal = 28.dp, vertical = 4.dp)
                        .appear(1),
                )
            }

            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .padding(horizontal = 24.dp)
                    .appear(2),
            ) {
                if (g != null) {
                    Pill("Project Gutenberg")
                    d.gDetails?.language?.takeIf { it.isNotBlank() }?.let { Pill(it) }
                    if (g.downloads > 0) Pill("${g.downloads} скачиваний")
                } else {
                    Pill("Royal Road")
                    r?.let { Pill("${it.chapters.size} глав") }
                }
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { vm.addToLibrary(onRead) },
                enabled = !d.adding && (g != null || r != null),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
                    .height(56.dp)
                    .appear(3),
            ) {
                AnimatedContent(
                    targetState = d.adding,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                    label = "addBtn",
                ) { adding ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (adding) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(12.dp))
                            Text(if (g != null) "Скачиваю книгу…" else "Ставлю на полку…", style = MaterialTheme.typography.titleMedium)
                        } else {
                            Icon(Icons.Outlined.AutoStories, null)
                            Spacer(Modifier.width(12.dp))
                            Text("На полку и читать", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }

            AnimatedVisibility(visible = d.error != null, enter = fadeIn() + expandVertically(), exit = fadeOut()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp)) {
                    Text(d.error.orEmpty(), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                    if (r == null && g == null) TextButton(onClick = vm::retryDetail) { Text("Повторить") }
                }
            }

            Spacer(Modifier.height(24.dp))
            Ornament()
            Spacer(Modifier.height(16.dp))

            ScrollPanel(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                delayMs = 350,
            ) {
                Text(
                    "О книге",
                    style = MaterialTheme.typography.titleLarge,
                    color = ScrollRubric,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Spacer(Modifier.height(10.dp))
                when {
                    d.loading && description.isBlank() -> repeat(4) { i ->
                        Box(
                            Modifier
                                .fillMaxWidth(if (i == 3) 0.6f else 1f)
                                .padding(vertical = 5.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(ScrollInk.copy(alpha = 0.12f))
                        )
                    }

                    description.isNotBlank() -> Text(
                        description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ScrollInk,
                        textAlign = TextAlign.Justify,
                    )

                    else -> Text(
                        "Описания нет, но можно просто начать читать.",
                        style = MaterialTheme.typography.bodyLarge,
                        fontStyle = FontStyle.Italic,
                        color = ScrollInkSoft,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
            ) {
                val subjects = d.gDetails?.subjects.orEmpty()
                if (subjects.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        subjects.forEach { Pill(it.substringBefore(" -- ")) }
                    }
                }

                if (r != null && r.chapters.isNotEmpty()) {
                    Spacer(Modifier.height(24.dp))
                    Text("Главы", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(6.dp))
                    r.chapters.take(8).forEachIndexed { i, ch ->
                        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${i + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.gold,
                                modifier = Modifier.width(32.dp),
                            )
                            Text(ch.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                    if (r.chapters.size > 8) {
                        Text(
                            "…и ещё ${r.chapters.size - 8}",
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Pill(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}
