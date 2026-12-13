@file:OptIn(ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class)

package com.davoa.booknook.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.davoa.booknook.ui.theme.BookColors
import com.davoa.booknook.ui.theme.LocalBookPalette
import kotlinx.coroutines.delay
import kotlin.random.Random

// ------------------------------------------------------------------ shared element plumbing

val LocalSharedScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalNavAnimScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Shared-element modifier that silently does nothing when no transition scope is available. */
@Composable
fun Modifier.sharedBounds(key: String): Modifier {
    val shared = LocalSharedScope.current ?: return this
    val anim = LocalNavAnimScope.current ?: return this
    return with(shared) {
        this@sharedBounds.sharedElement(
            state = rememberSharedContentState(key),
            animatedVisibilityScope = anim,
        )
    }
}

// ------------------------------------------------------------------ entrance animation

/** Fades, lifts and scales an item in, staggered by [index]. */
fun Modifier.appear(index: Int, key: Any = Unit): Modifier = composed {
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        delay((index % 12) * 45L)
        progress.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow))
    }
    graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * 36.dp.toPx()
        val s = 0.9f + 0.1f * p
        scaleX = s
        scaleY = s
    }
}

// ------------------------------------------------------------------ press feedback

/** Click with a springy "squish" instead of a ripple; optional long press with haptics. */
fun Modifier.bouncyClick(
    onLongClick: (() -> Unit)? = null,
    pressedScale: Float = 0.93f,
    onClick: () -> Unit,
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "press",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }.combinedClickable(
        interactionSource = interaction,
        indication = null,
        onLongClick = onLongClick?.let { lc -> { haptic.performHapticFeedback(HapticFeedbackType.LongPress); lc() } },
        onClick = onClick,
    )
}

// ------------------------------------------------------------------ skeleton shimmer

fun Modifier.shimmer(): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "shimmerX",
    )
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surfaceContainerLowest
    drawBehind {
        val w = size.width
        drawRect(
            Brush.linearGradient(
                colors = listOf(base, highlight, base),
                start = Offset(w * x - w, 0f),
                end = Offset(w * x, size.height),
            )
        )
    }
}

// ------------------------------------------------------------------ paper background

/** Warm paper gradient with fine speckles and a soft vignette. */
fun Modifier.paperBackground(): Modifier = composed {
    val p = LocalBookPalette.current
    drawWithCache {
        val rnd = Random(7)
        val specks = List(700) {
            Triple(Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height), rnd.nextFloat() * 1.6f + 0.4f, rnd.nextFloat())
        }
        val paper = Brush.verticalGradient(listOf(p.paperTop, p.paperBottom))
        val vignette = Brush.radialGradient(
            colors = listOf(Color.Transparent, p.vignette.copy(alpha = if (p.isDark) 0.55f else 0.16f)),
            center = Offset(size.width / 2f, size.height * 0.35f),
            radius = size.maxDimension * 0.85f,
        )
        onDrawBehind {
            drawRect(paper)
            specks.forEach { (o, r, a) -> drawCircle(p.speck.copy(alpha = 0.035f + a * 0.05f), r, o) }
            drawRect(vignette)
        }
    }
}

// ------------------------------------------------------------------ wooden shelf

/** A wooden plank with grain lines, a lit top edge and a cast shadow. */
@Composable
fun ShelfPlank(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(26.dp)
            .drawWithCache {
                val plankH = 15.dp.toPx()
                val topEdge = 3.dp.toPx()
                val rnd = Random(3)
                val grain = List(9) { Triple(rnd.nextFloat(), rnd.nextFloat() * 0.5f + 0.2f, rnd.nextFloat() * 0.6f + 0.2f) }
                val wood = Brush.verticalGradient(listOf(BookColors.WoodMid, BookColors.WoodDark), 0f, plankH)
                val shadow = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent), plankH, size.height)
                onDrawBehind {
                    drawRect(wood, size = size.copy(height = plankH))
                    grain.forEach { (y, a, len) ->
                        val yy = topEdge + y * (plankH - topEdge)
                        val start = (1f - len) * size.width * y
                        drawLine(
                            Color.Black.copy(alpha = 0.12f * a + 0.04f),
                            Offset(start, yy),
                            Offset(start + len * size.width, yy + 1.5f),
                            strokeWidth = 1.2f,
                        )
                    }
                    drawRect(BookColors.WoodLight, size = size.copy(height = topEdge))
                    drawRect(Color.White.copy(alpha = 0.18f), size = size.copy(height = 1.dp.toPx()))
                    drawRect(shadow, topLeft = Offset(0f, plankH), size = size.copy(height = size.height - plankH))
                }
            }
    )
}
