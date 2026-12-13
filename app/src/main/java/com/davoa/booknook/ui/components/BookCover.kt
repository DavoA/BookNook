package com.davoa.booknook.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.davoa.booknook.ui.theme.BookColors
import java.io.File
import kotlin.math.abs

/** Coil model for a path that may be a local file or a URL. */
fun imageModel(path: String): Any = if (path.startsWith("http")) path else File(path)

private val CoverShape = RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 5.dp, bottomEnd = 5.dp)

@Composable
fun BookCover(
    title: String,
    author: String,
    coverPath: String?,
    modifier: Modifier = Modifier,
    elevation: Int = 6,
) {
    Box(
        modifier
            .aspectRatio(2f / 3f)
            .shadow(elevation.dp, CoverShape)
            .clip(CoverShape)
    ) {
        GeneratedCover(title, author)
        if (coverPath != null) {
            AsyncImage(
                model = imageModel(coverPath),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // Spine crease for a "real book" look
        Box(
            Modifier
                .fillMaxHeight()
                .width(7.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Black.copy(alpha = 0.28f), Color.White.copy(alpha = 0.14f), Color.Transparent)
                    )
                )
        )
    }
}

/** Leather-bound cover with gold lettering, used when a book has no picture. */
@Composable
private fun GeneratedCover(title: String, author: String) {
    val color = BookColors.coverPalette[abs(title.hashCode()) % BookColors.coverPalette.size]
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(listOf(color.copy(alpha = 0.92f), color, Color.Black.copy(alpha = 0.85f).compositeOn(color)))
            )
    ) {
        val unit = maxWidth.value
        val inset = (unit * 0.07f).dp
        Box(
            Modifier
                .fillMaxSize()
                .padding(inset)
                .border(1.dp, BookColors.Gold.copy(alpha = 0.75f), RoundedCornerShape(2.dp))
                .padding(3.dp)
                .border(0.5.dp, BookColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(1.dp))
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = (unit * 0.06f).dp, vertical = (unit * 0.1f).dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(0.6f))
                Text(
                    text = title,
                    color = BookColors.Gold,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = (unit / 8.5f).coerceIn(7f, 22f).sp,
                    lineHeight = (unit / 7f).coerceIn(8f, 26f).sp,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height((unit * 0.06f).dp))
                Box(
                    Modifier
                        .fillMaxWidth(0.35f)
                        .height(1.dp)
                        .background(BookColors.Gold.copy(alpha = 0.6f))
                )
                Spacer(Modifier.weight(1f))
                if (author.isNotBlank() && unit > 50f) {
                    Text(
                        text = author,
                        color = BookColors.Gold.copy(alpha = 0.85f),
                        fontFamily = FontFamily.Serif,
                        fontSize = (unit / 13f).coerceIn(6f, 14f).sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun Color.compositeOn(background: Color): Color {
    val a = alpha
    return Color(
        red = red * a + background.red * (1 - a),
        green = green * a + background.green * (1 - a),
        blue = blue * a + background.blue * (1 - a),
        alpha = 1f,
    )
}

/** A wooden shelf plank that books stand on. */
@Composable
fun ShelfPlank(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(BookColors.WoodLight)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(11.dp)
                .background(Brush.verticalGradient(listOf(BookColors.WoodMid, BookColors.WoodDark)))
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(8.dp)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.22f), Color.Transparent)))
        )
    }
}
