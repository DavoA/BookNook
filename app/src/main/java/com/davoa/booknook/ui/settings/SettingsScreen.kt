package com.davoa.booknook.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.davoa.booknook.BuildConfig
import com.davoa.booknook.appContainer
import com.davoa.booknook.data.ReaderSettings
import com.davoa.booknook.data.model.Heading
import com.davoa.booknook.data.model.Para
import com.davoa.booknook.data.model.Span
import com.davoa.booknook.ui.LocalBottomBarSpace
import com.davoa.booknook.ui.components.appear
import com.davoa.booknook.ui.components.IlluminatedTitle
import com.davoa.booknook.ui.components.Ornament
import com.davoa.booknook.ui.components.bookCard
import com.davoa.booknook.ui.reader.readerPaper
import com.davoa.booknook.ui.reader.ReaderSettingsPanel
import com.davoa.booknook.ui.reader.readerText
import com.davoa.booknook.ui.reader.readerStyles
import com.davoa.booknook.ui.theme.LocalBookPalette
import kotlinx.coroutines.launch

private val sampleTitle = Heading("Глава первая", 1)
private val sample = Para(
    listOf(
        Span("Говорят, что ведьмаки не знают ни страха, ни жалости. "),
        Span("Но в эту ночь", i = true),
        Span(" над трактиром стояла такая тишина, что слышно было, как в очаге оседает пепел, а свеча роняет на стол восковые слёзы."),
    )
)

@Composable
fun SettingsScreen() {
    val container = appContainer()
    val settings by container.settings.flow.collectAsStateWithLifecycle(initialValue = ReaderSettings())
    val scope = rememberCoroutineScope()
    val palette = LocalBookPalette.current
    val bottom = LocalBottomBarSpace.current
    val pageBg by animateColorAsState(settings.theme.background, tween(350), label = "previewBg")
    val cardShape = RoundedCornerShape(22.dp)

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = bottom + 16.dp)
    ) {
        IlluminatedTitle("Настройки", Modifier.appear(0))
        Text(
            "Как будет выглядеть страница",
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.appear(1),
        )
        Spacer(Modifier.height(16.dp))

        val styles = remember(settings) { readerStyles(settings) }
        val text = remember(styles) { readerText(sample, styles, true) }
        val titleText = remember(styles) { readerText(sampleTitle, styles, false) }
        Column(
            Modifier
                .fillMaxWidth()
                .appear(2)
                .shadow(10.dp, RoundedCornerShape(6.dp, 16.dp, 16.dp, 6.dp))
                .clip(RoundedCornerShape(6.dp, 16.dp, 16.dp, 6.dp))
                .background(pageBg)
                .then(
                    if (settings.theme.textured) {
                        Modifier.readerPaper(settings.theme)
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = settings.margin.dp, vertical = 22.dp)
        ) {
            Text(titleText, style = styles.heading, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            Text(text, style = styles.body)
        }

        Spacer(Modifier.height(20.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .appear(3)
                .bookCard(cardShape, corner = 22.dp)
                .padding(horizontal = 22.dp, vertical = 24.dp)
        ) {
            ReaderSettingsPanel(
                settings = settings,
                onChange = { t -> scope.launch { container.settings.update(t) } },
            )
        }

        Spacer(Modifier.height(24.dp))
        Column(Modifier.fillMaxWidth().appear(4), horizontalAlignment = Alignment.CenterHorizontally) {
            Ornament()
            Spacer(Modifier.height(10.dp))
            Text("BookNook ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                "Свои книги — файлами EPUB и FB2. В каталоге — классика Project Gutenberg и веб-новеллы Royal Road.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontStyle = FontStyle.Italic,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}
