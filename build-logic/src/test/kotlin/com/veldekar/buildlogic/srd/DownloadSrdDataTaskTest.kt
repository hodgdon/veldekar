package com.veldekar.buildlogic.srd

import com.sun.net.httpserver.HttpServer
import org.gradle.api.GradleException
import java.io.File
import java.net.InetSocketAddress
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DownloadSrdDataTaskTest {

    @Test
    fun `fileUrl formats monorepo tag and 2014 en path`() {
        val url = DownloadSrdDataTask.fileUrl(
            baseUrl = "https://raw.githubusercontent.com/5e-bits/5e-srd-api/",
            version = "7.9.1",
            filename = DownloadSrdDataTask.SPELLS_FILENAME,
        )
        assertEquals(
            "https://raw.githubusercontent.com/5e-bits/5e-srd-api/5e-database-v7.9.1/packages/5e-database/src/2014/en/5e-SRD-Spells.json",
            url,
        )
    }

    @Test
    fun `downloadAll fetches both SRD JSON files from pinned tag`() {
        val spellsPayload = """[{"index":"fireball","name":"Fireball"}]"""
        val abilitiesPayload = """[{"index":"str","name":"STR","full_name":"Strength"}]"""
        val requestedPaths = mutableListOf<String>()

        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            requestedPaths.add(exchange.requestURI.path)
            val body = when (exchange.requestURI.path) {
                "/5e-database-v7.9.1/packages/5e-database/src/2014/en/5e-SRD-Spells.json" -> spellsPayload
                "/5e-database-v7.9.1/packages/5e-database/src/2014/en/5e-SRD-Ability-Scores.json" -> abilitiesPayload
                else -> null
            }
            if (body != null) {
                val bytes = body.toByteArray()
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            } else {
                exchange.sendResponseHeaders(404, -1)
            }
        }
        server.start()

        val tempDir = Files.createTempDirectory("srd-download-test").toFile()
        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}"
            val spellsDest = File(tempDir, "5e-SRD-Spells.json")
            val abilitiesDest = File(tempDir, "5e-SRD-Ability-Scores.json")

            SrdDataDownloader().downloadAll(
                baseUrl = baseUrl,
                version = "7.9.1",
                spellsDestination = spellsDest,
                abilityScoresDestination = abilitiesDest,
            )

            assertEquals(spellsPayload, spellsDest.readText())
            assertEquals(abilitiesPayload, abilitiesDest.readText())
            assertEquals(
                listOf(
                    "/5e-database-v7.9.1/packages/5e-database/src/2014/en/5e-SRD-Spells.json",
                    "/5e-database-v7.9.1/packages/5e-database/src/2014/en/5e-SRD-Ability-Scores.json",
                ),
                requestedPaths,
            )
        } finally {
            server.stop(0)
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `downloadAll fails clearly on 404 without leaving partial files`() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            exchange.sendResponseHeaders(404, -1)
        }
        server.start()

        val tempDir = Files.createTempDirectory("srd-download-404-test").toFile()
        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}"
            val spellsDest = File(tempDir, "5e-SRD-Spells.json")
            val abilitiesDest = File(tempDir, "5e-SRD-Ability-Scores.json")

            val error = assertFailsWith<GradleException> {
                SrdDataDownloader().downloadAll(
                    baseUrl = baseUrl,
                    version = "99.0.0",
                    spellsDestination = spellsDest,
                    abilityScoresDestination = abilitiesDest,
                )
            }

            assertTrue(error.message.orEmpty().contains("HTTP 404"))
            assertFalse(spellsDest.exists())
            assertFalse(File(tempDir, "5e-SRD-Spells.json.tmp").exists())
        } finally {
            server.stop(0)
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `downloadAll rejects blank version`() {
        val tempDir = Files.createTempDirectory("srd-download-blank-test").toFile()
        try {
            assertFailsWith<GradleException> {
                SrdDataDownloader().downloadAll(
                    baseUrl = "http://127.0.0.1:1",
                    version = "   ",
                    spellsDestination = File(tempDir, "spells.json"),
                    abilityScoresDestination = File(tempDir, "abilities.json"),
                )
            }
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
