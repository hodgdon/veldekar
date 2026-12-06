package com.veldekar.buildlogic.convention

import com.varabyte.kobweb.gradle.application.tasks.KobwebCacheAppFrontendDataTask
import com.varabyte.kobweb.project.frontend.AppFrontendData
import kotlinx.serialization.json.Json
import org.gradle.api.DefaultTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.getByName
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.register
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import java.io.File

@CacheableTask
abstract class GenerateSiteIndexFilesTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val appDataFile: RegularFileProperty

    @get:Input
    abstract val siteUrl: Property<String>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    init {
        group = "veldekar"
        description = "Generates sitemap.xml and llms.txt as public resources"
    }

    @TaskAction
    fun execute() {
        val targetDir = outputDir.get().dir("public").asFile
        targetDir.mkdirs()

        val baseUrl = siteUrl.get().trimEnd('/')
        val appData = Json.decodeFromString<AppFrontendData>(appDataFile.get().asFile.readText())
        val staticRoutes = appData.frontendData.pages
            .asSequence()
            .map { it.route }
            .filterNot { it.contains('{') || it.contains('}') }
            .sorted()
            .toList()

        generateSitemap(targetDir, baseUrl, staticRoutes)
        generateLlmsTxt(targetDir, baseUrl)
    }

    private fun generateSitemap(targetDir: File, baseUrl: String, routes: List<String>) {
        val sitemapFile = File(targetDir, "sitemap.xml")
        val content = buildString {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">""")
            for (route in routes) {
                val loc = if (route == "/") baseUrl else "$baseUrl$route"
                appendLine("  <url>")
                appendLine("    <loc>$loc</loc>")
                appendLine("  </url>")
            }
            appendLine("</urlset>")
        }
        sitemapFile.writeText(content)
        logger.lifecycle("Generated sitemap.xml with ${routes.size} URLs at ${sitemapFile.absolutePath}")
    }

    private fun generateLlmsTxt(targetDir: File, baseUrl: String) {
        val srdSpellsUrl =
            "https://raw.githubusercontent.com/5e-bits/5e-srd-api/main/packages/5e-database/src/2014/en/5e-SRD-Spells.json"
        val srdDbUrl =
            "https://github.com/5e-bits/5e-srd-api/tree/main/packages/5e-database/src/2014/en"
        val llmsFile = File(targetDir, "llms.txt")
        val content = buildString {
            appendLine("# Veldekar")
            appendLine("> Session logs, world lore, and interactive world map for the Veldekar D&D campaign.")
            appendLine()
            appendLine(
                "Veldekar is a Dungeons & Dragons 5th Edition campaign that primarily uses the " +
                    "2014 (5e) ruleset rather than the 2024 rules revision."
            )
            appendLine()
            appendLine("## Core Pages")
            appendLine("- [Home]($baseUrl/): Overview and latest campaign logs")
            appendLine("- [World Map]($baseUrl/map): Interactive hand-drawn regional and world map of Veldekar")
            appendLine("- [History]($baseUrl/history.md): Story of the First, Second, and Third Ages of Veldekar")
            appendLine("- [Gods]($baseUrl/gods.md): The Pantheon of Gods worshipped across Veldekar")
            appendLine("- [Guilds]($baseUrl/guilds.md): Magic, Fighter, Thief, and Trade Guilds of Veldekar")
            appendLine("- [Places]($baseUrl/places.md): Kingdoms, capitals, notable cities, and regional lore")
            appendLine("- [Spells]($baseUrl/spells): Spell reference, spellcasters, and campaign anecdotes")
            appendLine("- [Full Chronicle]($baseUrl/log.md): Complete chronological archive of game sessions")
            appendLine()
            appendLine("## Rules & External References")
            appendLine(
                "- [D&D 5e (2014) SRD Spells JSON]($srdSpellsUrl): " +
                    "2014 5e System Reference Document spell definitions used by the campaign"
            )
            appendLine(
                "- [D&D 5e (2014) SRD Database]($srdDbUrl): " +
                    "Full 2014 5e System Reference Document JSON dataset (5e-bits/5e-srd-api)"
            )
        }
        llmsFile.writeText(content)
        logger.lifecycle("Generated llms.txt at ${llmsFile.absolutePath}")
    }
}

class SiteIndexingPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val siteUrlProp = project.objects.property(String::class.java).convention("https://veldekar.com")
        val outputDirProp = project.objects.directoryProperty().convention(
            project.layout.buildDirectory.dir("generated/siteIndexFiles/resources")
        )

        val generateTask = project.tasks.register<GenerateSiteIndexFilesTask>("generateSiteIndexFiles") {
            appDataFile.set(
                project.tasks
                    .named<KobwebCacheAppFrontendDataTask>("kobwebCacheAppFrontendData")
                    .flatMap { it.appDataFile }
            )
            siteUrl.set(siteUrlProp)
            outputDir.set(outputDirProp)
        }

        project.afterEvaluate {
            val kotlinExtension = project.extensions.getByName<KotlinMultiplatformExtension>("kotlin")
            val jsMainSourceSet = kotlinExtension.sourceSets.findByName("jsMain")
            jsMainSourceSet?.resources?.srcDir(generateTask.flatMap { it.outputDir })
        }
    }
}
