package com.davoa.booknook.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A piece of book content. Every chapter of every format is converted into a list of blocks. */
@Serializable
sealed interface Block

@Serializable
@SerialName("h")
data class Heading(val text: String, val level: Int = 1) : Block

@Serializable
@SerialName("p")
data class Para(val spans: List<Span>) : Block

/** [path] is either an absolute file path or an http(s) URL. */
@Serializable
@SerialName("img")
data class Img(val path: String) : Block

@Serializable
data class Span(val t: String, val b: Boolean = false, val i: Boolean = false)

@Serializable
data class Chapter(val title: String, val blocks: List<Block>)

/** Table-of-contents entry. [url] is set for online books whose chapters are fetched on demand. */
@Serializable
data class ChapterRef(val title: String, val url: String? = null)

enum class BookSource(val label: String) {
    LOCAL("Файл"),
    GUTENBERG("Project Gutenberg"),
    ROYALROAD("Royal Road"),
}

fun Block.plainText(): String = when (this) {
    is Heading -> text
    is Para -> spans.joinToString("") { it.t }
    is Img -> "Иллюстрация"
}
