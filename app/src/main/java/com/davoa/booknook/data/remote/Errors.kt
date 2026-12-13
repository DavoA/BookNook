package com.davoa.booknook.data.remote

import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/** Server answered with an HTTP error code. */
class HttpStatusException(val code: Int) : IOException("HTTP $code")

/** Human-readable Russian message for a network / parsing error. */
fun Throwable.friendly(): String = when (this) {
    is UnknownHostException -> "Нет подключения к интернету"
    is SocketTimeoutException, is ConnectException ->
        "Сайт не отвечает. Возможно, он недоступен из вашей сети — попробуйте позже или через VPN"
    is SSLException -> "Не удалось установить защищённое соединение"
    is HttpStatusException -> when (code) {
        403, 429, 503 -> "Сайт временно ограничил доступ. Попробуйте чуть позже"
        404 -> "Страница не найдена"
        in 500..599 -> "Сайт сейчас не работает (ошибка $code)"
        else -> "Ошибка сервера ($code)"
    }
    else -> message?.takeIf { it.isNotBlank() && !it.contains("://") } ?: "Что-то пошло не так"
}
