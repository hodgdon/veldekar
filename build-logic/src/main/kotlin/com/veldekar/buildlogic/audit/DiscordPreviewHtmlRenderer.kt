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

        return """
            <!doctype html>
            <html lang="en" data-discord-theme="dark">
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <title>Veldekar Discord &amp; OpenGraph Preview Gallery (${report.mode.name})</title>
              <style>
            $DISCORD_PREVIEW_CSS
              </style>
            </head>
            <body>
              <header class="topbar">
                <div class="header-row">
                  <div class="title-group">
                    <h1>
                      Veldekar Discord &amp; OpenGraph Gallery
                      <span id="mode-badge" class="mode-badge"></span>
                    </h1>
                    <p id="subtitle" class="subtitle"></p>
                  </div>
                  <div id="kpi-strip" class="kpi-strip"></div>
                </div>
                <div class="toolbar">
                  <input id="search" class="search-box" type="search" placeholder="Search route, title, description, image, or issue code...">
                  <div id="cat-pills" class="pill-group"></div>
                  <div id="sev-pills" class="pill-group"></div>
                  <select id="sort-select" class="ctrl-select" aria-label="Sort pages">
                    <option value="route">Sort: Route A-Z</option>
                    <option value="severity">Sort: Errors/Warnings First</option>
                    <option value="sessions-desc">Sort: Sessions Newest First</option>
                    <option value="image-size">Sort: Image Size (Largest)</option>
                  </select>
                  <div class="accent-picker">
                    <label for="accent-preset">Stripe:</label>
                    <select id="accent-preset" class="ctrl-select">
                      <option value="page">Page theme-color</option>
                      <option value="#3C83EF">Veldekar Blue (#3C83EF)</option>
                      <option value="#C5282F">D&amp;D Red (#C5282F)</option>
                      <option value="#FCBA03">Gold (#FCBA03)</option>
                      <option value="none">None</option>
                      <option value="custom">Custom</option>
                    </select>
                    <input id="accent-color-input" type="color" value="#3C83EF" title="Custom embed stripe color">
                  </div>
                  <button id="theme-toggle" class="ctrl-btn" type="button">Discord: Dark</button>
                </div>
              </header>
              <main>
                <div id="results-meta" class="results-meta"></div>
                <div id="grid" class="grid"></div>
              </main>
              <script id="og-audit-data" type="application/json">$safeJson</script>
              <script>
            $DISCORD_PREVIEW_JS
              </script>
            </body>
            </html>
        """.trimIndent()
    }
}
