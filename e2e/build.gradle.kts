import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
}

group = "com.veldekar.e2e"

tasks.withType<JavaCompile>().configureEach {
    options.release = 21
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_21
    }
}

dependencies {
    testImplementation(kotlin("test-junit5"))
    testImplementation(libs.playwright)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

val siteDirProp = providers.gradleProperty("siteDir")
val resolvedSiteDir = siteDirProp.map { rootProject.layout.projectDirectory.dir(it) }
    .orElse(rootProject.layout.projectDirectory.dir("site/build/dist/js/productionExecutable"))

tasks.test {
    useJUnitPlatform()
    if (!siteDirProp.isPresent) {
        dependsOn(":site:jsBrowserDistribution")
    }
    inputs.dir(resolvedSiteDir)
    systemProperty("veldekar.e2e.siteDir", resolvedSiteDir.get().asFile.absolutePath)
    environment("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1")
    testLogging {
        events(TestLogEvent.PASSED, TestLogEvent.SKIPPED, TestLogEvent.FAILED)
        showStandardStreams = true
        exceptionFormat = TestExceptionFormat.FULL
    }
}
