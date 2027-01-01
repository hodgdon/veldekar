pluginManagement {
    repositories {
        gradlePluginPortal()
    }
    includeBuild("build-logic")
}

dependencyResolutionManagement {
    @Suppress("UnstableApiUsage")
    repositories {
        exclusiveContent {
            forRepository { google() }
            filter { includeGroupAndSubgroups("androidx") }
        }
        mavenCentral()
    }
}

rootProject.name = "veldekar"

include(":site", ":e2e")
