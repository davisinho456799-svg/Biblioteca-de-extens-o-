package eu.kanade.tachiyomi.extension.pt.hipercoolcustom

import eu.kanade.tachiyomi.source.model.SManga
import okhttp3.HttpUrl

internal class HipercoolBackendAdapter : HipercoolBackend() {
    override val name: String = "Hipercool"
    override val baseUrl: String = "__HIPER_BASE_URL__"
    override val lang: String = "pt-BR"
    override val id: Long = __HIPER_SOURCE_ID__L

    suspend fun findMangaByUrl(url: HttpUrl): SManga? = super.getMangaByUrl(url)
}
