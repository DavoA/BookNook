@file:OptIn(ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class)

package com.davoa.booknook.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.davoa.booknook.ui.theme.BookColors
import com.davoa.booknook.ui.theme.BookPalette
import com.davoa.booknook.ui.theme.LocalBookPalette
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// ================================================================== shared element plumbing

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

// ================================================================== motion

/** Fades, lifts and scales an item in, staggered by [index]. */
fun Modifier.appear(index: Int, key: Any = Unit): Modifier = composed {
    val progress = remember(key) { Animatable(0f) }
    LaunchedEffect(key) {
        delay((index % 12) * 55L)
        progress.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow))
    }
    graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * 30.dp.toPx()
        val s = 0.94f + 0.06f * p
        scaleX = s
        scaleY = s
    }
}

/** Click with a springy "squish" instead of a ripple; optional long press with haptics. */
fun Modifier.bouncyClick(
    onLongClick: (() -> Unit)? = null,
    pressedScale: Float = 0.94f,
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

fun Modifier.shimmer(): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
        label = "shimmerX",
    )
    val p = LocalBookPalette.current
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = if (p.isDark) p.gold.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.55f)
    drawBehind {
        val w = size.width
        drawRect(base)
        drawRect(
            Brush.linearGradient(
                colors = listOf(Color.Transparent, highlight, Color.Transparent),
                start = Offset(w * x - w, 0f),
                end = Offset(w * x, size.height),
            )
        )
    }
}

// ================================================================== parchment

/**
 * Aged parchment (or dark leather in the dark theme): gradient, water stains,
 * paper fibres, specks and burnt edges. Fully procedural, cached per size.
 */
fun Modifier.parchment(
    top: Color,
    bottom: Color,
    stain: Color,
    fiber: Color,
    edge: Color,
    dark: Boolean,
    seed: Int = 11,
    edgeBurn: Boolean = true,
): Modifier = drawWithCache {
    val rnd = Random(seed)
    val minDim = size.minDimension.coerceAtLeast(1f)
    val stains = List(12) {
        Triple(
            Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height),
            minDim * (0.12f + rnd.nextFloat() * 0.35f),
            (if (dark) 0.04f else 0.05f) + rnd.nextFloat() * (if (dark) 0.05f else 0.09f),
        )
    }
    val fiberLen = 3.dp.toPx()
    val fibers = List((size.width * size.height / 2600f).toInt().coerceIn(80, 900)) {
        val a = (rnd.nextFloat() - 0.5f) * 0.9f
        val l = fiberLen * (1f + rnd.nextFloat() * 4f)
        val o = Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height)
        Triple(o, Offset(o.x + cos(a) * l, o.y + sin(a) * l), rnd.nextFloat())
    }
    val specks = List((size.width * size.height / 1800f).toInt().coerceIn(80, 1400)) {
        Triple(Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height), rnd.nextFloat() * 1.3f + 0.3f, rnd.nextFloat())
    }
    val base = Brush.verticalGradient(listOf(top, bottom))
    val vignette = Brush.radialGradient(
        0.0f to Color.Transparent,
        0.55f to Color.Transparent,
        1.0f to edge.copy(alpha = if (dark) 0.75f else 0.38f),
        center = Offset(size.width / 2f, size.height * 0.45f),
        radius = size.maxDimension * 0.78f,
    )
    val edgeW = 14.dp.toPx()
    val sideBrushL = Brush.horizontalGradient(listOf(edge.copy(alpha = if (dark) 0.35f else 0.22f), Color.Transparent), 0f, edgeW)
    val sideBrushR = Brush.horizontalGradient(listOf(Color.Transparent, edge.copy(alpha = if (dark) 0.35f else 0.22f)), size.width - edgeW, size.width)
    onDrawBehind {
        drawRect(base)
        stains.forEach { (c, r, a) ->
            drawCircle(Brush.radialGradient(listOf(stain.copy(alpha = a), Color.Transparent), c, r), r, c)
        }
        fibers.forEach { (s, e, a) ->
            drawLine(fiber.copy(alpha = (if (dark) 0.025f else 0.04f) + a * 0.045f), s, e, strokeWidth = 0.8f)
        }
        specks.forEach { (o, r, a) ->
            drawCircle(fiber.copy(alpha = (if (dark) 0.03f else 0.05f) + a * 0.07f), r, o)
        }
        if (edgeBurn) {
            drawRect(vignette)
            drawRect(sideBrushL, size = Size(edgeW, size.height))
            drawRect(sideBrushR, topLeft = Offset(size.width - edgeW, 0f), size = Size(edgeW, size.height))
        }
    }
}

fun Modifier.paperBackground(): Modifier = composed {
    val p = LocalBookPalette.current
    parchment(p.paperTop, p.paperBottom, p.stain, p.fiber, p.edge, p.isDark, seed = 7)
}

// ================================================================== book-binding details

/** Dashed "saddle stitch" just inside the edge, like a leather binding. */
fun Modifier.stitched(color: Color, corner: Dp = 18.dp, inset: Dp = 6.dp): Modifier = drawWithContent {
    drawContent()
    val i = inset.toPx()
    val stroke = Stroke(
        width = 1.3.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 3.5.dp.toPx())),
    )
    val r = (corner.toPx() - i).coerceAtLeast(2f)
    drawRoundRect(
        color = color,
        topLeft = Offset(i, i),
        size = Size(size.width - 2 * i, size.height - 2 * i),
        cornerRadius = CornerRadius(r, r),
        style = stroke,
    )
}

/** Gilded corner brackets with little rivets, like metal corner-pieces on old tomes. */
fun Modifier.ornateCorners(color: Color, inset: Dp = 9.dp, length: Dp = 20.dp): Modifier = drawWithContent {
    drawContent()
    val i = inset.toPx()
    val l = length.toPx()
    val w = 1.5.dp.toPx()
    val d = 4.dp.toPx()
    fun corner(x: Float, y: Float, dx: Float, dy: Float) {
        drawLine(color, Offset(x, y), Offset(x + dx * l, y), w)
        drawLine(color, Offset(x, y), Offset(x, y + dy * l), w)
        drawLine(color.copy(alpha = 0.55f), Offset(x + dx * d, y + dy * d), Offset(x + dx * l * 0.6f, y + dy * d), w * 0.7f)
        drawLine(color.copy(alpha = 0.55f), Offset(x + dx * d, y + dy * d), Offset(x + dx * d, y + dy * l * 0.6f), w * 0.7f)
        drawCircle(color, 2.2.dp.toPx(), Offset(x + dx * l, y))
        drawCircle(color, 2.2.dp.toPx(), Offset(x, y + dy * l))
    }
    corner(i, i, 1f, 1f)
    corner(size.width - i, i, -1f, 1f)
    corner(i, size.height - i, 1f, -1f)
    corner(size.width - i, size.height - i, -1f, -1f)
}

/**
 * The standard "page of the book" surface: parchment with gilded corners in light mode,
 * stitched dark leather in dark mode.
 */
fun Modifier.bookCard(shape: Shape, corner: Dp = 18.dp, elevation: Dp = 10.dp): Modifier = composed {
    val p = LocalBookPalette.current
    val base = this
        .shadow(elevation, shape, ambientColor = Color.Black, spotColor = Color.Black)
        .background(p.card, shape)
    if (p.isDark) {
        base
            .background(Brush.verticalGradient(listOf(p.leather, p.card)), shape)
            .parchmentClip(shape, p)
            .stitched(p.gold.copy(alpha = 0.55f), corner)
    } else {
        base
            .parchmentClip(shape, p)
            .ornateCorners(p.gold.copy(alpha = 0.85f))
    }
}

private fun Modifier.parchmentClip(shape: Shape, p: BookPalette): Modifier =
    this
        .clip(shape)
        .parchment(
            top = if (p.isDark) p.leather else p.card,
            bottom = if (p.isDark) p.card else p.paperTop,
            stain = p.stain,
            fiber = p.fiber,
            edge = p.edge,
            dark = p.isDark,
            seed = 23,
            edgeBurn = false,
        )

// ================================================================== lettering

/**
 * Manuscript-style title: an enlarged red (rubric) initial followed by ink, or gold leaf in dark mode.
 */
@Composable
fun IlluminatedTitle(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineLarge,
    textAlign: TextAlign? = null,
) {
    val p = LocalBookPalette.current
    val annotated = remember(text, p, style) {
        buildAnnotatedString {
            if (text.isNotEmpty()) {
                withStyle(SpanStyle(color = p.rubric, fontSize = style.fontSize * 1.28f)) { append(text.take(1)) }
                if (p.isDark) {
                    withStyle(SpanStyle(brush = p.goldBrush)) { append(text.drop(1)) }
                } else {
                    withStyle(SpanStyle(color = p.ink)) { append(text.drop(1)) }
                }
            }
        }
    }
    Text(annotated, style = style, modifier = modifier, textAlign = textAlign)
}

/** Text painted with the metallic gold-leaf gradient. */
@Composable
fun GoldText(text: String, style: TextStyle, modifier: Modifier = Modifier, textAlign: TextAlign? = null) {
    val p = LocalBookPalette.current
    Text(text, style = style.copy(brush = p.goldBrush), modifier = modifier, textAlign = textAlign)
}

/** ——— ❦ ——— */
@Composable
fun Ornament(modifier: Modifier = Modifier, width: Dp = 70.dp) {
    val p = LocalBookPalette.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .width(width)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, p.gold)))
        )
        GoldText("  ❦  ", MaterialTheme.typography.titleMedium)
        Box(
            Modifier
                .width(width)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(p.gold, Color.Transparent)))
        )
    }
}

// ================================================================== the scroll

/** A wooden roller with gilded finials and the rolled-up paper around it. */
@Composable
private fun ScrollRoller(modifier: Modifier = Modifier) {
    val p = LocalBookPalette.current
    Box(
        modifier
            .fillMaxWidth()
            .height(22.dp)
            .drawWithCache {
                val h = size.height
                val knobR = h * 0.42f
                val rodH = h * 0.38f
                val paperInset = knobR * 2.2f
                val rodBrush = Brush.verticalGradient(
                    listOf(BookColors.WoodDark, BookColors.WoodLight, BookColors.WoodMid, BookColors.WoodDark),
                    (h - rodH) / 2f, (h + rodH) / 2f,
                )
                val paperBrush = Brush.verticalGradient(
                    listOf(p.edge.copy(alpha = 0.9f).compositeOver(p.paperBottom), p.card, p.paperTop, p.paperBottom, p.edge.copy(alpha = 0.6f).compositeOver(p.paperBottom)),
                )
                val knobBrush = Brush.radialGradient(listOf(p.goldLight, p.gold, p.goldDark))
                onDrawBehind {
                    // rod
                    drawRoundRect(rodBrush, topLeft = Offset(knobR, (h - rodH) / 2f), size = Size(size.width - 2 * knobR, rodH), cornerRadius = CornerRadius(rodH / 2f))
                    // rolled paper
                    drawRoundRect(paperBrush, topLeft = Offset(paperInset, 0f), size = Size(size.width - 2 * paperInset, h), cornerRadius = CornerRadius(h / 2.5f))
                    drawLine(Color.Black.copy(alpha = 0.18f), Offset(paperInset, h * 0.72f), Offset(size.width - paperInset, h * 0.72f), 1f)
                    // finials
                    drawCircle(knobBrush, knobR, Offset(knobR, h / 2f))
                    drawCircle(knobBrush, knobR, Offset(size.width - knobR, h / 2f))
                    drawCircle(Color.White.copy(alpha = 0.35f), knobR * 0.3f, Offset(knobR * 0.75f, h * 0.38f))
                    drawCircle(Color.White.copy(alpha = 0.35f), knobR * 0.3f, Offset(size.width - knobR * 1.25f, h * 0.38f))
                }
            }
    )
}

private fun Color.compositeOver(bg: Color): Color = Color(
    red * alpha + bg.red * (1 - alpha),
    green * alpha + bg.green * (1 - alpha),
    blue * alpha + bg.blue * (1 - alpha),
    1f,
)

/** A parchment scroll that unrolls when it first appears. */
@Composable
fun ScrollPanel(
    modifier: Modifier = Modifier,
    delayMs: Long = 150,
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalBookPalette.current
    val unroll = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(delayMs)
        unroll.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
    }
    Column(modifier) {
        ScrollRoller()
        Box(
            Modifier
                .padding(horizontal = 16.dp)
                .clipToBounds()
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val h = (placeable.height * unroll.value).roundToInt()
                    layout(placeable.width, h) { placeable.place(0, 0) }
                }
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .parchment(
                        top = if (p.isDark) Color(0xFFD9C49A) else p.card,
                        bottom = if (p.isDark) Color(0xFFC4A874) else p.paperBottom,
                        stain = Color(0xFF8A5A22),
                        fiber = Color(0xFF6A4A22),
                        edge = Color(0xFF4A2A0E),
                        dark = false,
                        seed = 31,
                    )
                    .drawWithContent {
                        drawContent()
                        // curvature shading on the sides
                        val w = 10.dp.toPx()
                        drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.18f), Color.Transparent), 0f, w), size = Size(w, size.height))
                        drawRect(
                            Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.18f)), size.width - w, size.width),
                            topLeft = Offset(size.width - w, 0f),
                            size = Size(w, size.height),
                        )
                    }
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                content = content,
            )
        }
        ScrollRoller()
    }
}

/** Ink colour to use on top of a [ScrollPanel] (scrolls are always light parchment). */
val ScrollInk = Color(0xFF2A1B0E)
val ScrollInkSoft = Color(0xFF5E4628)
val ScrollRubric = Color(0xFF8B2316)

// ================================================================== wooden shelf

/** A wooden plank with grain lines, a lit top edge and a cast shadow. */
@Composable
fun ShelfPlank(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(28.dp)
            .drawWithCache {
                val plankH = 16.dp.toPx()
                val topEdge = 3.dp.toPx()
                val rnd = Random(3)
                val grain = List(12) { Triple(rnd.nextFloat(), rnd.nextFloat() * 0.5f + 0.2f, rnd.nextFloat() * 0.6f + 0.2f) }
                val wood = Brush.verticalGradient(listOf(BookColors.WoodMid, BookColors.WoodDark), 0f, plankH)
                val shadow = Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent), plankH, size.height)
                onDrawBehind {
                    drawRect(wood, size = size.copy(height = plankH))
                    grain.forEach { (y, a, len) ->
                        val yy = topEdge + y * (plankH - topEdge)
                        val start = (1f - len) * size.width * y
                        drawLine(
                            Color.Black.copy(alpha = 0.14f * a + 0.05f),
                            Offset(start, yy),
                            Offset(start + len * size.width, yy + 1.5f),
                            strokeWidth = 1.2f,
                        )
                    }
                    drawRect(BookColors.WoodLight, size = size.copy(height = topEdge))
                    drawRect(Color.White.copy(alpha = 0.2f), size = size.copy(height = 1.dp.toPx()))
                    drawRect(shadow, topLeft = Offset(0f, plankH), size = size.copy(height = size.height - plankH))
                }
            }
    )
}
