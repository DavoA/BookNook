package com.davoa.booknook.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.davoa.booknook.data.ReadMode
import com.davoa.booknook.data.PageAnim
import com.davoa.booknook.data.ReaderFont
import com.davoa.booknook.data.ReaderSettings
import com.davoa.booknook.data.ReaderTheme
import kotlin.math.roundToInt

@Composable
fun ReaderSettingsPanel(
    settings: ReaderSettings,
    onChange: ((ReaderSettings) -> ReaderSettings) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        Label("Тема страницы")
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ReaderTheme.entries.forEach { t ->
                val swatchScale by androidx.compose.animation.core.animateFloatAsState(
                    if (settings.theme == t) 1.1f else 1f,
                    androidx.compose.animation.core.spring(dampingRatio = 0.45f),
                    label = "swatch",
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .graphicsLayer {
                                scaleX = swatchScale
                                scaleY = swatchScale
                            }
                            .clip(CircleShape)
                            .background(t.background)
                            .border(
                                BorderStroke(
                                    if (settings.theme == t) 3.dp else 1.dp,
                                    if (settings.theme == t) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                ),
                                CircleShape,
                            )
                            .clickable { onChange { it.copy(theme = t) } },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("Аа", color = t.text, fontFamily = settings.font.family, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(t.title, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Label("Режим чтения")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReadMode.entries.forEach { m ->
                FilterChip(selected = settings.mode == m, onClick = { onChange { it.copy(mode = m) } }, label = { Text(m.title) })
            }
        }

        if (settings.mode == ReadMode.PAGE) {
            Spacer(Modifier.height(8.dp))
            Label("Перелистывание")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PageAnim.entries.forEach { a ->
                    FilterChip(selected = settings.pageAnim == a, onClick = { onChange { it.copy(pageAnim = a) } }, label = { Text(a.title) })
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Label("Шрифт")
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ReaderFont.entries.forEach { f ->
                FilterChip(
                    selected = settings.font == f,
                    onClick = { onChange { it.copy(font = f) } },
                    label = { Text(f.title, fontFamily = f.family) },
                )
            }
        }

        SliderRow(
            label = "Размер текста",
            valueText = "${settings.fontSize.roundToInt()}",
            value = settings.fontSize,
            range = 12f..34f,
            steps = 21,
        ) { v -> onChange { it.copy(fontSize = v.roundToInt().toFloat()) } }

        SliderRow(
            label = "Межстрочный интервал",
            valueText = String.format("%.1f", settings.lineHeight),
            value = settings.lineHeight,
            range = 1.1f..2.2f,
            steps = 10,
        ) { v -> onChange { it.copy(lineHeight = (v * 10).roundToInt() / 10f) } }

        SliderRow(
            label = "Поля",
            valueText = "${settings.margin} dp",
            value = settings.margin.toFloat(),
            range = 6f..48f,
            steps = 13,
        ) { v -> onChange { it.copy(margin = v.roundToInt()) } }

        SwitchRow("Выравнивание по ширине", settings.justify) { v -> onChange { it.copy(justify = v) } }
        SwitchRow("Красная строка", settings.indent) { v -> onChange { it.copy(indent = v) } }
        SwitchRow("Не гасить экран", settings.keepScreenOn) { v -> onChange { it.copy(keepScreenOn = v) } }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 6.dp),
    )
}

@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValue: (Float) -> Unit,
) {
    Column(Modifier.padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text(valueText, style = MaterialTheme.typography.labelLarge)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onValue, valueRange = range, steps = steps)
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChecked(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}
