package com.davoa.booknook

import android.app.Application
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.room.Room
import com.davoa.booknook.data.BookRepository
import com.davoa.booknook.data.BookStorage
import com.davoa.booknook.data.SettingsRepository
import com.davoa.booknook.data.db.AppDatabase
import com.davoa.booknook.data.remote.GutenbergApi
import com.davoa.booknook.data.remote.RoyalRoadApi
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class BookNookApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        com.davoa.booknook.ui.theme.AppFonts.init(assets)
        container = AppContainer(this)
    }
}

class AppContainer(context: Context) {
    val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("User-Agent", USER_AGENT)
                    .build()
            )
        }
        .build()

    val db: AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, "booknook.db").build()
    val storage = BookStorage(context)
    val settings = SettingsRepository(context)
    val gutenberg = GutenbergApi(http)
    val royalRoad = RoyalRoadApi(http)
    val repository = BookRepository(context, db, storage, http, royalRoad)

    companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"
    }
}

@Composable
fun appContainer(): AppContainer =
    (LocalContext.current.applicationContext as BookNookApp).container
