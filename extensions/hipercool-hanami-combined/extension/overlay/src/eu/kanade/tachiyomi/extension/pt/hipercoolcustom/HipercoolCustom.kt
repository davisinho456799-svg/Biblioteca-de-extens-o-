package eu.kanade.tachiyomi.extension.pt.hipercoolcustom

import android.util.Log
import eu.kanade.tachiyomi.multisrc.hiper.Hiper
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import keiyoushi.annotation.Source
import keiyoushi.source.SMangaUpdate
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.math.BigDecimal
import java.text.Normalizer
import java.util.Locale

private const val HANAMI_MANGA_PREFIX = "hanami://"
private const val HANAMI_CHAPTER_PREFIX = "hanami://"
private const val COMBINED_MEMO_KEY = "hipercool_hanami_sources"
private const val SOURCE_TAG = "HipercoolHanami"

@Source
abstract class HipercoolCustom : Hiper() {
    private val hipercoolSource by lazy { HipercoolBackendAdapter() }
    private val hanamiSource by lazy { HanamiBackend() }

    override fun Headers.Builder.configureHeaders(): Headers.Builder = this
        .set("x-flux-node", "G2ZsDdWhUwdU82Vw")

    override suspend fun getPopularManga(page: Int): MangasPage = fetchMergedPage(
        { hipercoolSource.getPopularManga(page) },
        { hanamiSource.getPopularManga(page) },
    )

    override suspend fun getLatestUpdates(page: Int): MangasPage = fetchMergedPage(
        { hipercoolSource.getLatestUpdates(page) },
        { hanamiSource.getLatestUpdates(page) },
    )

    override suspend fun getSearchMangaList(page: Int, query: String, filters: FilterList): MangasPage = fetchMergedPage(
        { hipercoolSource.getSearchMangaList(page, query, filters) },
        { hanamiSource.getSearchMangaList(page, query, FilterList()) },
    )

    override suspend fun getMangaByUrl(url: HttpUrl): SManga? {
        val isHanami = url.host.equals(hanamiSource.baseUrl.toHttpUrl().host, ignoreCase = true)
        val selected = if (isHanami) {
            hanamiSource.findMangaByUrl(url)
        } else {
            hipercoolSource.findMangaByUrl(url)
        } ?: return null

        return if (isHanami) {
            combineManga(findMatchingHipercool(selected.title), selected)
        } else {
            combineManga(selected, findMatchingHanami(selected.title))
        }
    }

    override fun getMangaUrl(manga: SManga): String {
        val refs = sourceRefs(manga)
        return refs.hipercool?.let(hipercoolSource::getMangaUrl)
            ?: refs.hanami?.let(hanamiSource::getMangaUrl)
            ?: super.getMangaUrl(manga)
    }

    override fun getChapterUrl(chapter: SChapter): String = if (chapter.url.startsWith(HANAMI_CHAPTER_PREFIX)) {
        hanamiSource.getChapterUrl(copyChapter(chapter, chapter.url.removePrefix(HANAMI_CHAPTER_PREFIX)))
    } else {
        hipercoolSource.getChapterUrl(chapter)
    }

    override suspend fun getPageList(chapter: SChapter): List<Page> = if (chapter.url.startsWith(HANAMI_CHAPTER_PREFIX)) {
        hanamiSource.getPageList(copyChapter(chapter, chapter.url.removePrefix(HANAMI_CHAPTER_PREFIX)))
    } else {
        hipercoolSource.getPageList(chapter)
    }

    override suspend fun fetchMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate {
        val refs = resolveSourceRefs(manga)
        if (refs.hipercool == null && refs.hanami == null) return SMangaUpdate(manga, chapters)

        return SMangaUpdate(
            manga = {
                if (!fetchDetails) {
                    manga
                } else {
                    val hipercoolDetails = refs.hipercool?.let { current ->
                        runCatching {
                            hipercoolSource.fetchMangaUpdate(current, emptyList(), true, false).manga()
                        }.onFailure { Log.w(SOURCE_TAG, "Hipercool details refresh failed", it) }
                            .getOrNull() ?: current
                    }
                    val hanamiDetails = refs.hanami?.let { current ->
                        runCatching {
                            hanamiSource.fetchMangaUpdate(current, emptyList(), true, false).manga()
                        }.onFailure { Log.w(SOURCE_TAG, "Hanami Heaven details refresh failed", it) }
                            .getOrNull() ?: current
                    }
                    combineManga(hipercoolDetails, hanamiDetails)
                }
            },
            chapters = {
                if (fetchChapters) fetchMergedChapters(refs) else chapters
            },
        )
    }

    private suspend fun fetchMergedPage(
        hipercoolFetch: suspend () -> MangasPage,
        hanamiFetch: suspend () -> MangasPage,
    ): MangasPage {
        val (hipercoolResult, hanamiResult) = coroutineScope {
            val hipercool = async { runCatching { hipercoolFetch() } }
            val hanami = async { runCatching { hanamiFetch() } }
            hipercool.await() to hanami.await()
        }
        hipercoolResult.exceptionOrNull()?.let { Log.w(SOURCE_TAG, "Hipercool listing failed", it) }
        hanamiResult.exceptionOrNull()?.let { Log.w(SOURCE_TAG, "Hanami Heaven listing failed", it) }
        val hipercoolPage = hipercoolResult.getOrNull()
        val hanamiPage = hanamiResult.getOrNull()
        if (hipercoolPage == null && hanamiPage == null) {
            throw IllegalStateException("Hipercool e Hanami Heaven estão indisponíveis.", hipercoolResult.exceptionOrNull())
        }

        return MangasPage(
            mergeMangaLists(hipercoolPage?.mangas.orEmpty(), hanamiPage?.mangas.orEmpty()),
            hipercoolPage?.hasNextPage == true || hanamiPage?.hasNextPage == true,
        )
    }

    private fun mergeMangaLists(hipercool: List<SManga>, hanami: List<SManga>): List<SManga> {
        val merged = hipercool.map { combineManga(it, null) }.toMutableList()
        for (hanamiManga in hanami) {
            val identity = normalizeSeriesTitle(hanamiManga.title)
            val matchingIndex = if (identity.isBlank()) -1 else merged.indexOfFirst { candidate ->
                val refs = sourceRefs(candidate)
                refs.hipercool != null && refs.hanami == null &&
                    normalizeSeriesTitle(candidate.title) == identity
            }
            if (matchingIndex >= 0) {
                val hipercoolManga = sourceRefs(merged[matchingIndex]).hipercool
                merged[matchingIndex] = combineManga(hipercoolManga, hanamiManga)
            } else {
                merged += combineManga(null, hanamiManga)
            }
        }
        return merged
    }

    private suspend fun resolveSourceRefs(manga: SManga): SourceMangaRefs {
        var hipercool = sourceRefs(manga).hipercool
        var hanami = sourceRefs(manga).hanami
        if (hipercool == null && hanami == null) hipercool = copyManga(manga)

        if (hipercool != null && hanami == null) {
            hanami = findMatchingHanami(hipercool.title)
        } else if (hanami != null && hipercool == null) {
            hipercool = findMatchingHipercool(hanami.title)
        }
        return SourceMangaRefs(hipercool, hanami)
    }

    private suspend fun findMatchingHanami(title: String): SManga? {
        val identity = normalizeSeriesTitle(title)
        if (identity.isBlank()) return null
        return runCatching {
            hanamiSource.getSearchMangaList(1, title, FilterList()).mangas
                .firstOrNull { normalizeSeriesTitle(it.title) == identity }
        }.onFailure { Log.w(SOURCE_TAG, "Hanami Heaven title lookup failed", it) }
            .getOrNull()
    }

    private suspend fun findMatchingHipercool(title: String): SManga? {
        val identity = normalizeSeriesTitle(title)
        if (identity.isBlank()) return null
        return runCatching {
            hipercoolSource.getSearchMangaList(1, title, FilterList()).mangas
                .firstOrNull { normalizeSeriesTitle(it.title) == identity }
        }.onFailure { Log.w(SOURCE_TAG, "Hipercool title lookup failed", it) }
            .getOrNull()
    }

    private suspend fun fetchMergedChapters(refs: SourceMangaRefs): List<SChapter> {
        val (hipercoolResult, hanamiResult) = coroutineScope {
            val hipercool = refs.hipercool?.let { manga ->
                async {
                    runCatching {
                        hipercoolSource.fetchMangaUpdate(manga, emptyList(), false, true).chapters()
                    }
                }
            }
            val hanami = refs.hanami?.let { manga ->
                async {
                    runCatching {
                        hanamiSource.fetchMangaUpdate(manga, emptyList(), false, true).chapters()
                    }
                }
            }
            hipercool?.await() to hanami?.await()
        }

        hipercoolResult?.exceptionOrNull()?.let { Log.w(SOURCE_TAG, "Hipercool chapter list failed", it) }
        hanamiResult?.exceptionOrNull()?.let { Log.w(SOURCE_TAG, "Hanami Heaven chapter list failed", it) }
        val results = listOfNotNull(hipercoolResult, hanamiResult)
        if (results.isNotEmpty() && results.all { it.isFailure }) {
            throw IllegalStateException("Não foi possível carregar capítulos de nenhuma das fontes.", results.first().exceptionOrNull())
        }
        return mergeChapterLists(
            hipercoolResult?.getOrNull().orEmpty(),
            hanamiResult?.getOrNull().orEmpty(),
        )
    }

    private fun combineManga(hipercool: SManga?, hanami: SManga?): SManga {
        val primary = hipercool ?: hanami ?: error("A manga precisa existir em pelo menos uma fonte")
        val combined = SManga.create().apply {
            url = hipercool?.url ?: HANAMI_MANGA_PREFIX + requireNotNull(hanami).url
            title = hipercool?.title?.takeIf(String::isNotBlank)
                ?: hanami?.title.orEmpty()
            author = hipercool?.author?.takeIf(String::isNotBlank)
                ?: hanami?.author
            artist = hipercool?.artist?.takeIf(String::isNotBlank)
                ?: hanami?.artist
            description = listOfNotNull(
                hipercool?.description?.takeIf(String::isNotBlank),
                hanami?.description?.takeIf(String::isNotBlank),
            ).distinct().joinToString("\n\n")
            genre = listOfNotNull(hipercool?.genre, hanami?.genre)
                .flatMap { it.split(",", ";").map(String::trim) }
                .filter(String::isNotBlank)
                .distinct()
                .joinToString(", ")
            thumbnail_url = hipercool?.thumbnail_url?.takeIf(String::isNotBlank)
                ?: hanami?.thumbnail_url
            val preferredStatus = hipercool?.status ?: 0
            status = if (preferredStatus != 0) preferredStatus else hanami?.status ?: 0
            initialized = hipercool?.initialized == true || hanami?.initialized == true
            memo = buildJsonObject {
                put(COMBINED_MEMO_KEY, buildJsonObject {
                    hipercool?.let {
                        put("hipercoolUrl", it.url)
                        put("hipercoolMemo", it.memo)
                    }
                    hanami?.let {
                        put("hanamiUrl", it.url)
                        put("hanamiMemo", it.memo)
                    }
                })
            }
        }
        if (combined.title.isBlank()) combined.title = primary.title
        return combined
    }

    private fun sourceRefs(manga: SManga): SourceMangaRefs {
        val stored = manga.memo[COMBINED_MEMO_KEY] as? JsonObject
        if (stored == null) {
            return if (manga.url.startsWith(HANAMI_MANGA_PREFIX)) {
                SourceMangaRefs(null, copyManga(manga, manga.url.removePrefix(HANAMI_MANGA_PREFIX)))
            } else {
                SourceMangaRefs(copyManga(manga), null)
            }
        }
        return SourceMangaRefs(
            readStoredSourceManga(manga, stored, "hipercool"),
            readStoredSourceManga(manga, stored, "hanami"),
        )
    }

    private fun readStoredSourceManga(manga: SManga, stored: JsonObject, source: String): SManga? {
        val url = (stored[source + "Url"] as? JsonPrimitive)?.content ?: return null
        val memo = stored[source + "Memo"] as? JsonObject ?: JsonObject(emptyMap())
        return copyManga(manga, url, memo)
    }
}

private data class SourceMangaRefs(
    val hipercool: SManga?,
    val hanami: SManga?,
)


internal fun normalizeSeriesTitle(title: String): String = Normalizer
    .normalize(title.trim(), Normalizer.Form.NFD)
    .replace(Regex("\\p{Mn}+"), "")
    .lowercase(Locale.ROOT)
    .filter(Char::isLetterOrDigit)

internal fun mergeChapterLists(hipercool: List<SChapter>, hanami: List<SChapter>): List<SChapter> {
    val unique = linkedMapOf<String, SChapter>()
    hipercool.forEach { chapter ->
        unique.putIfAbsent(chapterIdentity(chapter), copyChapter(chapter))
    }
    hanami.forEach { chapter ->
        unique.putIfAbsent(
            chapterIdentity(chapter),
            copyChapter(chapter, HANAMI_CHAPTER_PREFIX + chapter.url),
        )
    }
    return unique.values.sortedWith(
        compareByDescending<SChapter> { it.chapter_number.takeIf { number -> number > 0f } ?: -1f }
            .thenBy { it.name.lowercase(Locale.ROOT) },
    )
}

private fun chapterIdentity(chapter: SChapter): String {
    val number = chapter.chapter_number
    return if (number > 0f && number.isFinite()) {
        "number:" + BigDecimal.valueOf(number.toDouble()).stripTrailingZeros().toPlainString()
    } else {
        "title:" + normalizeSeriesTitle(chapter.name)
    }
}

private fun copyManga(
    source: SManga,
    url: String = source.url,
    memo: JsonObject = source.memo,
): SManga = SManga.create().apply {
    this.url = url
    title = source.title
    author = source.author
    artist = source.artist
    description = source.description
    genre = source.genre
    status = source.status
    thumbnail_url = source.thumbnail_url
    initialized = source.initialized
    this.memo = memo
}

private fun copyChapter(source: SChapter, url: String = source.url): SChapter = SChapter.create().apply {
    this.url = url
    name = source.name
    chapter_number = source.chapter_number
    date_upload = source.date_upload
    scanlator = source.scanlator
    memo = source.memo
}
