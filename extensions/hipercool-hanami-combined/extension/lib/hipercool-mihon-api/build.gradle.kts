plugins {
    alias(libs.plugins.android.library)
    alias(kei.plugins.android.base)
    alias(kei.plugins.spotless)
}

// Android-aware compilation is required because extensions-lib is an AAR.
// The extension must never package these classes: Mihon supplies them at runtime.
android {
    namespace = "hipercool.mihon.api"
}

dependencies {
    compileOnly(libs.tachiyomi.lib.v16)
}
