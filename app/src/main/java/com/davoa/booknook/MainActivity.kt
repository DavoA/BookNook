package com.davoa.booknook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.davoa.booknook.ui.BookNookRoot
import com.davoa.booknook.ui.theme.BookNookTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BookNookTheme {
                BookNookRoot()
            }
        }
    }
}
