pluginManagement {
    // Register convention plugins before project plugin resolution (same as upstream RikkaHub).
    includeBuild("build-logic")

    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven("https://jitpack.io")
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

rootProject.name = "lingxi"
include(":app")
include(":common")
include(":ai")
include(":material3")
include(":search")
include(":highlight")
include(":speech")
include(":workspace")
include(":document")
