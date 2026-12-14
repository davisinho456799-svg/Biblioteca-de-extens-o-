package eu.kanade.tachiyomi.extension.pt.hipercoolcustom

import eu.kanade.tachiyomi.source.model.SManga
import okhttp3.HttpUrl

internal class HanamiBackend : HanamiHeavenBase() {
    override val name: String = "Hanami Heaven"
    override val baseUrl: String = "__HANAMI_BASE_URL__"
    override val lang: String = "pt-BR"
    override val id: Long = __HANAMI_SOURCE_ID__L

    suspend fun findMangaByUrl(url: HttpUrl): SManga? = super.getMangaByUrl(url)
}
