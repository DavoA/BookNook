package com.davoa.booknook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.davoa.booknook.data.AppTheme
import com.davoa.booknook.ui.BookNookRoot
import com.davoa.booknook.ui.theme.BookNookTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = (application as BookNookApp).container.settings
        setContent {
            val s by settings.flow.collectAsStateWithLifecycle(initialValue = null)
            BookNookTheme(theme = s?.appTheme ?: AppTheme.SYSTEM) {
                BookNookRoot()
            }
        }
    }
}
