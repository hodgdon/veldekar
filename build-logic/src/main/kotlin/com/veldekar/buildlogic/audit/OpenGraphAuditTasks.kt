package com.veldekar.buildlogic.audit

import kotlinx.serialization.json.Json
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import java.io.File

internal fun writeOpenGraphOutputs(
    report: OpenGraphAuditReport,
    reportJsonOut: File,
    galleryHtmlOut: File,
) {
    val json = Json {
        prettyPrint = true
        encodeDefaults = true
    }
    reportJsonOut.parentFile?.mkdirs()
    reportJsonOut.writeText(json.encodeToString(OpenGraphAuditReport.serializer(), report))

    galleryHtmlOut.parentFile?.mkdirs()
    galleryHtmlOut.writeText(DiscordPreviewHtmlRenderer().render(report))
}

internal fun logOpenGraphSummary(
    task: DefaultTask,
    report: OpenGraphAuditReport,
    reportJsonOut: File,
    galleryHtmlOut: File,
) {
    val s = report.summary
    task.logger.lifecycle(
        "=== OpenGraph Audit (${report.mode.name}: ${s.totalPages} pages, ${report.siteUrl}) ==="
    )
    task.logger.lifecycle(
        "  Clean: ${s.cleanPages}, Notices: ${s.noticePages} (${s.totalNotices}), " +
            "Warnings: ${s.warningPages} (${s.totalWarnings}), Errors: ${s.errorPages} (${s.totalErrors})"
    )
    if (s.avgLatencyMs != null) {
        task.logger.lifecycle("  Average fetch latency: ${s.avgLatencyMs} ms")
    }
    report.pages
        .filter { page ->
            page.issues.any { issue ->
                issue.severity == OpenGraphSeverity.ERROR || issue.severity == OpenGraphSeverity.WARNING
            }
        }
        .take(MAX_LOGGED_ISSUE_PAGES)
        .forEach { page ->
            val topCodes = page.issues
                .filter { issue -> issue.severity != OpenGraphSeverity.NOTICE }
                .joinToString(", ") { issue -> "${issue.severity}:${issue.code}" }
            task.logger.lifecycle("  - ${page.route}: $topCodes")
        }
    task.logger.lifecycle("JSON report: ${reportJsonOut.absolutePath}")
    task.logger.lifecycle("Discord Preview Gallery: ${galleryHtmlOut.toURI()}")
}

private const val MAX_LOGGED_ISSUE_PAGES = 15

abstract class AuditOpenGraphStaticTask : DefaultTask() {
    @get:InputDirectory
    @get:Optional
    abstract val exportDir: DirectoryProperty

    @get:Input
    abstract val siteUrl: Property<String>

    @get:Input
    abstract val failOnErrors: Property<Boolean>

    @get:OutputFile
    abstract val reportJsonFile: RegularFileProperty

    @get:OutputFile
    abstract val galleryHtmlFile: RegularFileProperty

    init {
        group = "veldekar"
        description = "Audits OpenGraph/Twitter/Discord tags in site/.kobweb/site and generates a visual preview gallery"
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

        val galleryOut = galleryHtmlFile.get().asFile
        val jsonOut = reportJsonFile.get().asFile
        val report = OpenGraphAuditor().auditStaticExport(
            exportDir = exportDirFile,
            reportDir = galleryOut.parentFile ?: exportDirFile,
            siteUrl = siteUrl.get(),
        )

        writeOpenGraphOutputs(report, jsonOut, galleryOut)
        logOpenGraphSummary(this, report, jsonOut, galleryOut)

        if (failOnErrors.get() && report.summary.totalErrors > 0) {
            throw GradleException(
                "OpenGraph static audit found ${report.summary.totalErrors} error(s) across " +
                    "${report.summary.errorPages} page(s). Inspect ${galleryOut.toURI()}"
            )
        }
    }
}

abstract class AuditOpenGraphLiveTask : DefaultTask() {
    @get:Input
    abstract val siteUrl: Property<String>

    @get:Input
    @get:Optional
    abstract val maxPages: Property<Int>

    @get:Input
    abstract val concurrency: Property<Int>

    @get:Input
    abstract val failOnErrors: Property<Boolean>

    @get:OutputFile
    abstract val reportJsonFile: RegularFileProperty

    @get:OutputFile
    abstract val galleryHtmlFile: RegularFileProperty

    init {
        group = "veldekar"
        description = "Crawls live sitemap.xml as Discordbot/2.0, audits OpenGraph tags/images, and generates a preview gallery"
        outputs.upToDateWhen { false }
    }

    @TaskAction
    fun execute() {
        val galleryOut = galleryHtmlFile.get().asFile
        val jsonOut = reportJsonFile.get().asFile
        val report = OpenGraphAuditor().auditLiveSite(
            siteUrl = siteUrl.get(),
            maxPages = maxPages.orNull,
            concurrency = concurrency.get(),
        )

        writeOpenGraphOutputs(report, jsonOut, galleryOut)
        logOpenGraphSummary(this, report, jsonOut, galleryOut)

        if (failOnErrors.get() && report.summary.totalErrors > 0) {
            throw GradleException(
                "OpenGraph live audit found ${report.summary.totalErrors} error(s) across " +
                    "${report.summary.errorPages} page(s). Inspect ${galleryOut.toURI()}"
            )
        }
    }
}
