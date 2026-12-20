package com.veldekar.buildlogic.places

import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class LeafletConfigGeneratorTest {
    @Test
    fun generatesLeafletConfigWithVersionedPaths(@TempDir outputDir: File) {
        LeafletConfigGenerator().generate("2.0.0-beta.5", outputDir)
        val generatedFile = File(outputDir, "com/veldekar/data/LeafletConfig.kt")
        assertTrue(generatedFile.exists(), "Expected LeafletConfig.kt to be generated")

        val content = generatedFile.readText()
        assertTrue(content.contains("""@file:Suppress("RedundantVisibilityModifier")"""))
        assertTrue(content.contains("object LeafletConfig"))
        assertTrue(content.contains("""const val CSS_PATH: String = "/leaflet/leaflet.css?v=2.0.0-beta.5""""))
        assertTrue(content.contains("""const val JS_PATH: String = "/leaflet/leaflet-global.js?v=2.0.0-beta.5""""))
    }
}
