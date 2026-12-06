package com.veldekar.buildlogic.srd

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.Duration

@CacheableTask
abstract class DownloadSrdDataTask : DefaultTask() {
    @get:Input
    abstract val srdVersion: Property<String>

    @get:Input
    abstract val baseUrl: Property<String>

    @get:OutputFile
    abstract val spellsJson: RegularFileProperty

    @get:OutputFile
    abstract val abilityScoresJson: RegularFileProperty

    init {
        baseUrl.convention(DEFAULT_BASE_URL)
    }

    @TaskAction
    fun download() {
        val version = srdVersion.get().trim()
        val resolvedBaseUrl = baseUrl.get().trimEnd('/')
        val downloader = SrdDataDownloader()
        downloader.downloadAll(
            baseUrl = resolvedBaseUrl,
            version = version,
            spellsDestination = spellsJson.get().asFile,
            abilityScoresDestination = abilityScoresJson.get().asFile,
        )
        logger.lifecycle(
            "Downloaded 5e-database v$version SRD JSON files to ${spellsJson.get().asFile.parentFile.absolutePath}"
        )
    }

    companion object {
        const val DEFAULT_BASE_URL: String = "https://raw.githubusercontent.com/5e-bits/5e-srd-api"
        const val SPELLS_FILENAME: String = "5e-SRD-Spells.json"
        const val ABILITY_SCORES_FILENAME: String = "5e-SRD-Ability-Scores.json"
        private const val DATA_SUBPATH: String = "packages/5e-database/src/2014/en"

        fun fileUrl(baseUrl: String, version: String, filename: String): String {
            val normalizedBase = baseUrl.trimEnd('/')
            return "$normalizedBase/5e-database-v$version/$DATA_SUBPATH/$filename"
        }
    }
}

class SrdDataDownloader(
    private val httpClient: HttpClient = HttpClient.newBuilder()
        .followRedirects(HttpClient.Redirect.NORMAL)
        .connectTimeout(Duration.ofSeconds(CONNECT_TIMEOUT_SECONDS))
        .build()
) {
    fun downloadAll(
        baseUrl: String,
        version: String,
        spellsDestination: File,
        abilityScoresDestination: File,
    ) {
        if (version.isBlank()) {
            throw GradleException(
                "srd-database version is blank. Pin `srd-database` in gradle/libs.versions.toml."
            )
        }
        downloadFile(
            url = DownloadSrdDataTask.fileUrl(baseUrl, version, DownloadSrdDataTask.SPELLS_FILENAME),
            destination = spellsDestination,
        )
        downloadFile(
            url = DownloadSrdDataTask.fileUrl(baseUrl, version, DownloadSrdDataTask.ABILITY_SCORES_FILENAME),
            destination = abilityScoresDestination,
        )
    }

    fun downloadFile(url: String, destination: File) {
        val body = fetchBytes(url)
        writeAtomically(destination, body)
    }

    private fun fetchBytes(url: String): ByteArray {
        val request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .timeout(Duration.ofSeconds(REQUEST_TIMEOUT_SECONDS))
            .header("User-Agent", "veldekar-gradle-build")
            .GET()
            .build()

        val response = try {
            httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray())
        } catch (e: Exception) {
            throw GradleException("Failed to download SRD data from $url: ${e.message}", e)
        }

        val body = response.body()
        if (response.statusCode() != HTTP_OK || body.isEmpty()) {
            val detail = if (response.statusCode() != HTTP_OK) {
                "HTTP ${response.statusCode()}"
            } else {
                "empty response body"
            }
            throw GradleException("Failed to download SRD data from $url ($detail)")
        }
        return body
    }

    private fun writeAtomically(destination: File, bytes: ByteArray) {
        destination.parentFile?.mkdirs()
        val tempFile = File(destination.parentFile, "${destination.name}.tmp")
        try {
            tempFile.writeBytes(bytes)
            Files.move(
                tempFile.toPath(),
                destination.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
            )
        } catch (e: Exception) {
            tempFile.delete()
            throw GradleException("Failed to write SRD data to ${destination.absolutePath}: ${e.message}", e)
        }
    }

    companion object {
        private const val HTTP_OK: Int = 200
        private const val CONNECT_TIMEOUT_SECONDS: Long = 15L
        private const val REQUEST_TIMEOUT_SECONDS: Long = 30L
    }
}
