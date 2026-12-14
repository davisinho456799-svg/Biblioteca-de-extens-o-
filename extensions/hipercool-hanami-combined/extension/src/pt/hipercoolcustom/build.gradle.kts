import io.github.keiyoushi.gradle.api.ContentWarning

plugins {
    alias(kei.plugins.extension)
}

keiyoushi {
    name = "Hipercool + Hanami Heaven"
    versionCode = 5
    contentWarning = ContentWarning.NSFW
    libVersion = "1.6"
    theme = "hiper"

    source {
        name = "Hipercool + Hanami Heaven"
        lang = "pt-BR"
        baseUrl {
            custom("https://lerhentais.com")
        }
        id = 8732146057193845021L
    }
}

dependencies {
    implementation(project(":lib-multisrc:madara"))
}
