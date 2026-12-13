@file:OptIn(ExperimentalMaterial3Api::class)

package com.davoa.booknook.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.davoa.booknook.BuildConfig
import com.davoa.booknook.appContainer
import com.davoa.booknook.data.ReaderSettings
import com.davoa.booknook.data.model.Para
import com.davoa.booknook.data.model.Span
import com.davoa.booknook.ui.reader.ReaderSettingsPanel
import com.davoa.booknook.ui.reader.annotated
import com.davoa.booknook.ui.reader.readerStyles
import kotlinx.coroutines.launch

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

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text("Настройки", fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text("Так будет выглядеть страница", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            val styles = remember(settings) { readerStyles(settings) }
            val text = remember { sample.annotated() }
            Text(
                text,
                style = styles.body,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(settings.theme.background)
                    .padding(horizontal = settings.margin.dp, vertical = 18.dp),
            )
            Spacer(Modifier.height(16.dp))

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp),
            ) {
                ReaderSettingsPanel(
                    settings = settings,
                    onChange = { t -> scope.launch { container.settings.update(t) } },
                    modifier = Modifier.padding(16.dp),
                )
            }

            Spacer(Modifier.height(16.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = RoundedCornerShape(16.dp),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("О приложении", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text("BookNook ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Читалка для EPUB и FB2. Свои книги добавляйте файлами — например, купленные на ЛитРес. " +
                            "В каталоге — классика Project Gutenberg (общественное достояние) и веб-новеллы Royal Road, " +
                            "которые авторы публикуют бесплатно.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
