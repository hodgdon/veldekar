import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
    embeddedKotlin("plugin.serialization")
    alias(libs.plugins.ben.manes)
}

group = "com.veldekar.buildlogic"

tasks.withType<JavaCompile>().configureEach {
    options.release = 21
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_21
        freeCompilerArgs.addAll(
            "-Xjdk-release=21",
            "-opt-in=kotlinx.serialization.ExperimentalSerializationApi",
        )
    }
}

dependencies {
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.kobweb.gradle.application)
    compileOnly(libs.jetbrains.annotations)

    implementation(libs.commonmark)
    implementation(libs.commonmark.ext.autolink)
    implementation(libs.commonmark.ext.gfm.tables)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.datetime)
    implementation(libs.kotlinpoet)
    implementation(libs.twelvemonkeys.imageio.core)
    implementation(libs.twelvemonkeys.imageio.webp)
    implementation(libs.letsplot.kotlin)
    implementation(libs.letsplot.image.export)
    implementation(libs.jsoup)

    testCompileOnly(libs.jetbrains.annotations)
    testImplementation(kotlin("test-junit5"))
    testImplementation(libs.junit.jupiter.params)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}

gradlePlugin {
    plugins {
        register("kmp") {
            id = libs.plugins.veldekar.kmp.get().pluginId
            implementationClass = "com.veldekar.buildlogic.convention.KmpConventionPlugin"
        }
        register("log") {
            id = libs.plugins.veldekar.log.get().pluginId
            implementationClass = "com.veldekar.buildlogic.log.LogPlugin"
        }
        register("lore") {
            id = libs.plugins.veldekar.lore.get().pluginId
            implementationClass = "com.veldekar.buildlogic.lore.LorePlugin"
        }
        register("places") {
            id = libs.plugins.veldekar.places.get().pluginId
            implementationClass = "com.veldekar.buildlogic.places.PlacesPlugin"
        }
        register("srd") {
            id = libs.plugins.veldekar.srd.get().pluginId
            implementationClass = "com.veldekar.buildlogic.srd.SrdPlugin"
        }
        register("svg") {
            id = libs.plugins.veldekar.svg.get().pluginId
            implementationClass = "com.veldekar.buildlogic.image.SvgPlugin"
        }
        register("tile-generation") {
            id = libs.plugins.veldekar.tilegeneration.get().pluginId
            implementationClass = "com.veldekar.buildlogic.tile.TileGenerationPlugin"
        }
        register("html-post-process") {
            id = libs.plugins.veldekar.htmlpostprocess.get().pluginId
            implementationClass = "com.veldekar.buildlogic.convention.HtmlPostProcessPlugin"
        }
        register("siteindexing") {
            id = libs.plugins.veldekar.siteindexing.get().pluginId
            implementationClass = "com.veldekar.buildlogic.convention.SiteIndexingPlugin"
        }
        register("site-audit") {
            id = libs.plugins.veldekar.siteaudit.get().pluginId
            implementationClass = "com.veldekar.buildlogic.audit.SiteAuditPlugin"
        }
    }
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
