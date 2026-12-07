import com.varabyte.kobweb.gradle.application.util.configAsKobwebApplication
import com.varabyte.kobwebx.gradle.markdown.handlers.SilkCalloutBlockquoteHandler
import com.varabyte.kobwebx.gradle.markdown.handlers.SilkCalloutTypes
import kotlinx.html.meta
import kotlinx.html.script
import kotlinx.html.unsafe
import org.jetbrains.kotlin.gradle.tasks.IncrementalSyncTask

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kobweb.application)
    alias(libs.plugins.kobwebx.markdown)
    alias(libs.plugins.veldekar.kmp)
    alias(libs.plugins.veldekar.log)
    alias(libs.plugins.veldekar.lore)
    alias(libs.plugins.veldekar.places)
    alias(libs.plugins.veldekar.srd)
    alias(libs.plugins.veldekar.svg)
    alias(libs.plugins.veldekar.tilegeneration)
    alias(libs.plugins.veldekar.cachebusting)
    alias(libs.plugins.veldekar.siteindexing)
    alias(libs.plugins.veldekar.siteaudit)
    alias(libs.plugins.ben.manes)
    alias(libs.plugins.detekt)
    idea
}

group = "com.veldekar"
version = "1.0.0"

kobweb {
    app {
        index {
            description.set("Veldekar")
            faviconPath.set("favicon.svg")
            head.add {
                meta(name = "color-scheme", content = "light dark")
                meta(name = "theme-color", content = "#3C83EF")
                script {
                    unsafe {
                        // Sync Silk's root color-mode class before first paint so dark-mode
                        // visitors do not see a light flash while deferred veldekar.js loads.
                        raw(
                            "(function(){var d=document.documentElement.classList," +
                                "dark=window.matchMedia('(prefers-color-scheme: dark)').matches;" +
                                "d.remove(dark?'silk-light':'silk-dark');" +
                                "d.add(dark?'silk-dark':'silk-light');})();"
                        )
                    }
                }
            }
        }
    }

    markdown {
        imports.add("com.veldekar.components.widgets.LocalizedSessionDate")
        imports.add("com.veldekar.components.widgets.InvertibleImage")
        handlers.blockquote = SilkCalloutBlockquoteHandler(
            types = SilkCalloutTypes + mapOf("DND" to ".components.widgets.DndCalloutType")
        )
    }
}

kotlin {
    configAsKobwebApplication("veldekar" /*, includeServer = true*/)

    sourceSets {
        jsMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.html.core)
            implementation(libs.kobweb.core)
            implementation(libs.kobweb.silk)
            implementation(libs.kotlinx.datetime)
            // This default template uses built-in SVG icons, but what's available is limited.
            // Uncomment the following if you want access to a large set of font-awesome icons:
            // implementation(libs.silk.icons.fa)
            implementation(libs.kobwebx.markdown)
            implementation(npm("leaflet", libs.versions.leaflet.get()))
        }
    }
}

// Work around KT-56305: Kotlin/JS points both jsDevelopmentExecutableCompileSync and
// jsProductionExecutableCompileSync at build/js/packages/veldekar/kotlin. During kobwebExport
// (which runs dev webpack for Playwright and then prod webpack for the exported bundle),
// overlapping outputs can cause incremental sync to leave dev library modules (e.g.
// kotlinx-atomicfu.js) mixed with prod kotlin-stdlib.js, crashing in production.
// Isolating dev and prod into sibling directories eliminates the shared output directory
// while keeping npmProjectDir (build/js/packages/veldekar) intact and preserving incremental sync.
tasks.withType<IncrementalSyncTask>().configureEach {
    when (name) {
        "jsDevelopmentExecutableCompileSync" -> {
            destinationDirectory.set(
                rootProject.layout.buildDirectory.dir("js/packages/veldekar/kotlin-dev").map { it.asFile }
            )
        }

        "jsProductionExecutableCompileSync" -> {
            destinationDirectory.set(
                rootProject.layout.buildDirectory.dir("js/packages/veldekar/kotlin-prod").map { it.asFile }
            )
        }
    }
}

tasks.matching { it.name == "jsBrowserProductionWebpack" }.configureEach {
    mustRunAfter("jsBrowserDevelopmentWebpack")
}

fun isNonStable(version: String): Boolean {
    val stableKeyword = listOf("RELEASE", "FINAL", "GA").any { version.uppercase().contains(it) }
    val regex = "^[0-9,.v-]+(-r)?$".toRegex()
    val isStable = stableKeyword || regex.matches(version)
    return isStable.not()
}

// https://github.com/ben-manes/gradle-versions-plugin
tasks.withType<com.github.benmanes.gradle.versions.updates.DependencyUpdatesTask> {
    gradleReleaseChannel = "current"
    rejectVersionIf {
        isNonStable(candidate.version)
    }
}

idea {
    module {
        resourceDirs.add(file("src/json"))
    }
}

dependencies {
    detektPlugins("io.gitlab.arturbosch.detekt:detekt-formatting:${libs.versions.detekt.get()}")
}

detekt {
    buildUponDefaultConfig = true
    autoCorrect = true
    allRules = false
    config.setFrom(files("$rootDir/detekt.yml"))
}

tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
    exclude { it.file.absolutePath.contains("/build/") }
    exclude { it.file.absolutePath.contains("/.gradle/") }
}

tasks.register<io.gitlab.arturbosch.detekt.Detekt>("detektAll") {
    description = "Runs a global detekt analysis across all code in the project including build-logic"
    setSource(files(rootDir))
    include("**/*.kt", "**/*.kts")
    exclude("**/build/**", "**/.gradle/**", "**/.idea/**", "**/.gemini/**")
    config.setFrom(files("$rootDir/detekt.yml"))
}
