package eu.kanade.tachiyomi.extension.pt.hipercoolcustom

import eu.kanade.tachiyomi.source.model.SManga
import okhttp3.HttpUrl

internal class HipercoolBackendAdapter : HipercoolBackend() {
    override val name: String = "Hipercool"
    override val baseUrl: String = "https://lerhentais.com"
    override val lang: String get() = "pt-BR"
    override val id: Long = 2379514871370953957L

    suspend fun findMangaByUrl(url: HttpUrl): SManga? = super.getMangaByUrl(url)
}
