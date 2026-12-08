package com.veldekar.buildlogic.places

import com.veldekar.buildlogic.withTempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class LeafletConfigGeneratorTest {
    @Test
    fun generatesLeafletConfigWithVersionedPaths() {
        withTempDir("leaflet-config-test") { outputDir ->
            LeafletConfigGenerator().generate("2.0.0-beta.5", outputDir)
            val generatedFile = File(outputDir, "com/veldekar/data/LeafletConfig.kt")
            assertTrue(generatedFile.exists(), "Expected LeafletConfig.kt to be generated")

            val content = generatedFile.readText()
            assertTrue(content.contains("object LeafletConfig"))
            assertTrue(content.contains("""const val VERSION: String = "2.0.0-beta.5""""))
            assertTrue(content.contains("""const val CSS_PATH: String = "/leaflet/leaflet.css?v=2.0.0-beta.5""""))
            assertTrue(content.contains("""const val JS_PATH: String = "/leaflet/leaflet-global.js?v=2.0.0-beta.5""""))
        }
    }
}
