package com.davoa.booknook.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException

internal suspend fun OkHttpClient.getString(url: String): String = withContext(Dispatchers.IO) {
    newCall(Request.Builder().url(url).build()).execute().use { resp ->
        if (!resp.isSuccessful) throw IOException("Сервер ответил ${resp.code}")
        resp.body?.string() ?: throw IOException("Пустой ответ")
    }
}

internal suspend fun OkHttpClient.download(url: String, target: File) = withContext(Dispatchers.IO) {
    newCall(Request.Builder().url(url).build()).execute().use { resp ->
        if (!resp.isSuccessful) throw IOException("Не удалось скачать (${resp.code})")
        val body = resp.body ?: throw IOException("Пустой ответ")
        target.outputStream().use { out -> body.byteStream().use { it.copyTo(out) } }
    }
}
