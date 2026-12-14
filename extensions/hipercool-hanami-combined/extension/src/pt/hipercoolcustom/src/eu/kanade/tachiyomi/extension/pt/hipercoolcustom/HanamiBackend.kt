package eu.kanade.tachiyomi.extension.pt.hipercoolcustom

import eu.kanade.tachiyomi.source.model.SManga
import okhttp3.HttpUrl

internal class HanamiBackend : HanamiHeavenBase() {
    override val name: String = "Hanami Heaven"
    override val baseUrl: String = "https://hanamiheaven.org"
    override val lang: String get() = "pt-BR"
    override val id: Long = 987786689720213769L

    suspend fun findMangaByUrl(url: HttpUrl): SManga? = super.getMangaByUrl(url)
}
