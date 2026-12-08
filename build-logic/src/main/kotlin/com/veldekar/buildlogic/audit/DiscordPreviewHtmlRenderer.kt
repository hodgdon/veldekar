package com.veldekar.buildlogic.audit

import kotlinx.serialization.json.Json

class DiscordPreviewHtmlRenderer {

    private val json = Json {
        encodeDefaults = true
    }

    fun render(report: OpenGraphAuditReport): String {
        val rawJson = json.encodeToString(OpenGraphAuditReport.serializer(), report)
        val safeJson = rawJson
            .replace("</", "<\\/")
            .replace("\u2028", "\\u2028")
            .replace("\u2029", "\\u2029")

        val template = loadResource("discord-preview.html")
        val css = loadResource("discord-preview.css")
        val js = loadResource("discord-preview.js")

        return template
            .replace("__AUDIT_MODE__", report.mode.name)
            .replace("/*__DISCORD_PREVIEW_CSS__*/", css)
            .replace("__REPORT_JSON__", safeJson)
            .replace("/*__DISCORD_PREVIEW_JS__*/", js)
    }

    private fun loadResource(name: String): String {
        val path = "/com/veldekar/buildlogic/audit/$name"
        val stream = javaClass.getResourceAsStream(path)
            ?: throw IllegalStateException("Missing resource: $path")
        return stream.bufferedReader(Charsets.UTF_8).use { reader -> reader.readText() }
    }
}
