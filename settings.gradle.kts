@file:Suppress("UnstableApiUsage")

pluginManagement {
  repositories {
    google()
    mavenCentral()
    gradlePluginPortal()
  }
}

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
  repositories {
    google()
    mavenCentral()
    mavenLocal { content { includeGroup("com.github.raghavsatyadev.AppKit") } }
    maven(url = "https://jitpack.io")
    maven(url = "https://central.maven.org/maven2/")
  }
  versionCatalogs { create("appkit") { from("com.github.raghavsatyadev.AppKit:catalog:0.2.13") } }
}

rootProject.buildFileName = "project.gradle.kts"

rootProject.name = "BulkYoutubeSearch"

include(":app", ":support", ":baselineprofile")
