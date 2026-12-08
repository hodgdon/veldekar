package com.veldekar.buildlogic.audit

import kotlinx.serialization.json.Json
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.kotlin.dsl.register
import java.io.File

abstract class AnalyzeSiteReachabilityTask : DefaultTask() {
    @get:InputDirectory
    @get:Optional
    abstract val exportDir: DirectoryProperty

    @get:InputFile
    @get:Optional
    abstract val keepRulesFile: RegularFileProperty

    @get:InputDirectory
    @get:Optional
    abstract val publicResourcesDir: DirectoryProperty

    @get:InputDirectory
    @get:Optional
    abstract val generatedRootDir: DirectoryProperty

    @get:InputDirectory
    @get:Optional
    abstract val jsonSourceDir: DirectoryProperty

    @get:Input
    abstract val repoRootPath: Property<String>

    @get:Input
    abstract val failOnUnreachable: Property<Boolean>

    @get:OutputFile
    abstract val summaryReportFile: RegularFileProperty

    @get:OutputFile
    abstract val fullReportFile: RegularFileProperty

    init {
        group = "veldekar"
        description = "Analyzes reachability of all files in site/.kobweb/site and emits structured reports"
    }

    @TaskAction
    fun execute() {
        val exportDirFile = exportDir.orNull?.asFile
        if (exportDirFile == null || !exportDirFile.isDirectory) {
            val expected = exportDirFile?.absolutePath ?: "site/.kobweb/site"
            throw GradleException(
                "Export directory not found at $expected. Run `(cd site && kobweb export --layout static)` first."
            )
        }

        val json = Json {
            prettyPrint = true
            encodeDefaults = true
        }

        val configFile = keepRulesFile.orNull?.asFile?.takeIf { file -> file.isFile }
        val config = if (configFile != null) {
            json.decodeFromString(SiteKeepConfig.serializer(), configFile.readText())
        } else {
            SiteKeepConfig()
        }

        val provenanceResolver = ProvenanceResolver(
            repoRoot = File(repoRootPath.get()),
            publicResourcesDir = publicResourcesDir.orNull?.asFile ?: File(exportDirFile, "__missing_public__"),
            generatedRootDir = generatedRootDir.orNull?.asFile,
            jsonSourceDir = jsonSourceDir.orNull?.asFile,
        )

        val analyzer = ReachabilityAnalyzer()
        val report = analyzer.analyze(exportDirFile, config, provenanceResolver)
        val summaryReport = analyzer.toSummaryReport(report)

        val summaryOut = summaryReportFile.get().asFile
        summaryOut.parentFile?.mkdirs()
        summaryOut.writeText(json.encodeToString(SiteReachabilitySummaryReport.serializer(), summaryReport))

        val fullOut = fullReportFile.get().asFile
        fullOut.parentFile?.mkdirs()
        fullOut.writeText(json.encodeToString(SiteReachabilityReport.serializer(), report))

        logSummary(report, summaryOut, fullOut)

        if (failOnUnreachable.get() && report.unreachable.isNotEmpty()) {
            val unreachableBytes = WhyKeepFormatter.formatBytes(report.unreachable.sumOf { entry -> entry.sizeBytes })
            throw GradleException(
                "Found ${report.unreachable.size} unreachable files ($unreachableBytes). Inspect ${summaryOut.absolutePath}."
            )
        }
    }

    private fun logSummary(report: SiteReachabilityReport, summaryOut: File, fullOut: File) {
        val s = report.summary
        logger.lifecycle("=== Site Reachability Audit (${s.totalFiles} files, ${WhyKeepFormatter.formatBytes(s.totalBytes)}) ===")
        s.byStatus.forEach { (status, bucket) ->
            logger.lifecycle("  $status: ${bucket.fileCount} files (${WhyKeepFormatter.formatBytes(bucket.totalBytes)})")
        }
        if (report.unreachable.isNotEmpty()) {
            logger.lifecycle("Top unreachable files:")
            report.unreachable.take(TOP_UNREACHABLE_COUNT).forEach { entry ->
                val prov = entry.provenance.sourcePath ?: entry.provenance.kind.name
                logger.lifecycle("  - ${entry.path} (${WhyKeepFormatter.formatBytes(entry.sizeBytes)}) [$prov]")
            }
        }
        val opp = report.optimizationOpportunities
        if (opp.sourceMaps.isNotEmpty()) {
            val bytes = opp.sourceMaps.sumOf { entry -> entry.sizeBytes }
            logger.lifecycle("Source maps: ${opp.sourceMaps.size} file(s) (${WhyKeepFormatter.formatBytes(bytes)})")
        }
        if (opp.doubleSmallThumbnails.isNotEmpty()) {
            logger.lifecycle("Double-small thumbnails: ${opp.doubleSmallThumbnails.map { entry -> entry.path }}")
        }
        if (report.keepRuleDiagnostics.staleRules.isNotEmpty()) {
            logger.warn("Stale keep rules: ${report.keepRuleDiagnostics.staleRules.map { rule -> rule.pattern }}")
        }
        if (report.keepRuleDiagnostics.redundantRules.isNotEmpty()) {
            logger.warn("Redundant keep rules: ${report.keepRuleDiagnostics.redundantRules.map { rule -> rule.pattern }}")
        }
        logger.lifecycle("Reports written: ${summaryOut.absolutePath} and ${fullOut.absolutePath}")
    }

    companion object {
        private const val TOP_UNREACHABLE_COUNT = 10
    }
}

abstract class WhyKeepTask : DefaultTask() {
    @get:InputFile
    abstract val fullReportFile: RegularFileProperty

    @get:Input
    @get:Optional
    abstract val target: Property<String>

    init {
        group = "veldekar"
        description = "Explains why a file in site/.kobweb/site is kept or marked unreachable (R8-style)"
        outputs.upToDateWhen { false }
    }

    @TaskAction
    fun execute() {
        val targetQuery = target.orNull?.trim().orEmpty()
        if (targetQuery.isEmpty()) {
            throw GradleException(
                "Missing -Ptarget=<path|glob|substring>. " +
                    "Example: ./gradlew :site:whyKeep -Ptarget=images/remaining-shards-small.webp"
            )
        }
        val json = Json { ignoreUnknownKeys = true }
        val report = json.decodeFromString(SiteReachabilityReport.serializer(), fullReportFile.get().asFile.readText())
        logger.lifecycle(WhyKeepFormatter().formatWhyKeep(report, targetQuery))
    }
}

class SiteAuditPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val analyzeTask = project.tasks.register<AnalyzeSiteReachabilityTask>("analyzeSiteReachability") {
            exportDir.convention(project.layout.projectDirectory.dir(".kobweb/site"))
            keepRulesFile.convention(project.layout.projectDirectory.file("src/json/site-keep-rules.json"))
            publicResourcesDir.convention(project.layout.projectDirectory.dir("src/jsMain/resources/public"))
            generatedRootDir.convention(project.layout.buildDirectory.dir("generated"))
            jsonSourceDir.convention(project.layout.projectDirectory.dir("src/json"))
            repoRootPath.convention(project.rootProject.layout.projectDirectory.asFile.absolutePath)
            failOnUnreachable.convention(
                project.providers.gradleProperty("failOnUnreachable")
                    .map { value -> value.equals("true", ignoreCase = true) }
                    .orElse(false)
            )
            summaryReportFile.convention(project.layout.buildDirectory.file("reports/site-audit/summary.json"))
            fullReportFile.convention(project.layout.buildDirectory.file("reports/site-audit/reachability.json"))
        }

        project.tasks.register<WhyKeepTask>("whyKeep") {
            dependsOn(analyzeTask)
            fullReportFile.set(analyzeTask.flatMap { task -> task.fullReportFile })
            target.set(project.providers.gradleProperty("target"))
        }

        val siteUrlProvider = project.providers.gradleProperty("siteUrl")
            .orElse("https://veldekar.com")
        val failOnErrorsProvider = project.providers.gradleProperty("failOnErrors")
            .map { value -> value.equals("true", ignoreCase = true) }
            .orElse(false)

        project.tasks.register<AuditOpenGraphStaticTask>("auditOpenGraph") {
            exportDir.convention(project.layout.projectDirectory.dir(".kobweb/site"))
            siteUrl.convention(siteUrlProvider)
            failOnErrors.convention(failOnErrorsProvider)
            reportJsonFile.convention(project.layout.buildDirectory.file("reports/opengraph/static/report.json"))
            galleryHtmlFile.convention(project.layout.buildDirectory.file("reports/opengraph/static/index.html"))
        }

        project.tasks.register<AuditOpenGraphLiveTask>("auditOpenGraphLive") {
            siteUrl.convention(siteUrlProvider)
            maxPages.convention(
                project.providers.gradleProperty("maxPages").map { value -> value.toInt() }
            )
            concurrency.convention(
                project.providers.gradleProperty("concurrency")
                    .map { value -> value.toInt() }
                    .orElse(OpenGraphAuditor.DEFAULT_CONCURRENCY)
            )
            failOnErrors.convention(failOnErrorsProvider)
            reportJsonFile.convention(project.layout.buildDirectory.file("reports/opengraph/live/report.json"))
            galleryHtmlFile.convention(project.layout.buildDirectory.file("reports/opengraph/live/index.html"))
        }
    }
}
