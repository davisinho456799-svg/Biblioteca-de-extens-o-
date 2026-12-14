package eu.kanade.tachiyomi.source.online

import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga

/**
 * Compile-only ABI declarations matching Mihon's source-api:
 * https://github.com/mihonapp/mihon/blob/main/source-api/src/main/kotlin/eu/kanade/tachiyomi/source/online/ResolvableSource.kt
 *
 * These classes must not be bundled into the extension. The Mihon host owns
 * their runtime identity, including the sealed UriType singleton classes.
 */
interface ResolvableSource : Source {
    fun getUriType(uri: String): UriType

    suspend fun getManga(uri: String): SManga?

    suspend fun getChapter(uri: String): SChapter?
}

sealed interface UriType {
    data object Manga : UriType
    data object Chapter : UriType
    data object Unknown : UriType
}
