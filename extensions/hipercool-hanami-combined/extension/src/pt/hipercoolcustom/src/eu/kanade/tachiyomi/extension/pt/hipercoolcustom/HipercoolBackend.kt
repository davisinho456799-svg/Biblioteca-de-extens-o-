package eu.kanade.tachiyomi.extension.pt.hipercoolcustom

import eu.kanade.tachiyomi.multisrc.hiper.Hiper
import okhttp3.Headers

abstract class HipercoolBackend : Hiper() {

    override fun Headers.Builder.configureHeaders(): Headers.Builder = this
        .set("x-flux-node", "G2ZsDdWhUwdU82Vw")
}
