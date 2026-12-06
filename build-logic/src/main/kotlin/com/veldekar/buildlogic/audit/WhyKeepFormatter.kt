package com.veldekar.buildlogic.audit

import java.util.Locale

class WhyKeepFormatter {

    fun formatWhyKeep(
        report: SiteReachabilityReport,
        targetQuery: String,
        maxMatches: Int = DEFAULT_MAX_MATCHES,
    ): String {
        val matches = findMatches(report.files, targetQuery.trim())
        if (matches.isEmpty()) {
            return "No exported file matched '$targetQuery' in ${report.exportDir} (${report.files.size} files)."
        }

        val displayed = matches.take(maxMatches)
        val sb = StringBuilder()
        displayed.forEachIndexed { index, entry ->
            if (index > 0) sb.appendLine()
            appendEntryExplanation(sb, entry)
        }
        if (matches.size > maxMatches) {
            sb.appendLine()
            sb.appendLine("... and ${matches.size - maxMatches} more matching files (narrow -Ptarget to inspect specific paths).")
        }
        return sb.toString().trimEnd()
    }

    private fun findMatches(files: Map<String, AuditedFileEntry>, query: String): List<AuditedFileEntry> {
        val normalizedQuery = query.removePrefix("/")
        val exact = files[normalizedQuery]
        if (exact != null) {
            return listOf(exact)
        }
        if (normalizedQuery.contains('*') || normalizedQuery.contains('?')) {
            return files.values.filter { entry -> SitePathResolver.globMatches(normalizedQuery, entry.path) }
        }
        val lower = normalizedQuery.lowercase(Locale.ROOT)
        return files.values.filter { entry -> entry.path.lowercase(Locale.ROOT).contains(lower) }
    }

    private fun appendEntryExplanation(sb: StringBuilder, entry: AuditedFileEntry) {
        sb.appendLine("${entry.path} (${formatBytes(entry.sizeBytes)}) — ${entry.status}")
        val provDetail = when (entry.provenance.kind) {
            ProvenanceKind.SOURCE_PUBLIC -> entry.provenance.sourcePath ?: entry.path
            ProvenanceKind.GENERATED_RESOURCE -> "${entry.provenance.generator}: ${entry.provenance.sourcePath}"
            ProvenanceKind.EXPORT_ARTIFACT -> entry.provenance.generator ?: "kobwebExport"
            ProvenanceKind.UNKNOWN -> "unknown"
        }
        sb.appendLine("  provenance: ${entry.provenance.kind} ($provDetail)")

        when {
            entry.status == ReachabilityStatus.ENTRY_POINT -> sb.appendLine("  is an entry point")
            entry.shortestChain.isNotEmpty() -> {
                sb.appendLine("  is kept by:")
                entry.shortestChain.forEachIndexed { idx, step ->
                    val indent = "    " + "  ".repeat(idx)
                    sb.appendLine("$indent${step.from} --[${step.edgeKind}]--> ${step.to} (${step.evidence})")
                }
            }
            else -> sb.appendLine("  NOT KEPT by any entry point or keep rule")
        }

        if (entry.keepRuleReason != null) {
            sb.appendLine("  keepRuleReason: ${entry.keepRuleReason}")
        }
        if (entry.tags.isNotEmpty()) {
            sb.appendLine("  tags: ${entry.tags.joinToString(", ")}")
        }
        if (entry.sampleReferrers.isNotEmpty()) {
            val grouped = entry.sampleReferrers.groupBy { ref -> ref.edgeKind }
            val referrerSummary = grouped.entries.joinToString("; ") { (kind, refs) ->
                val sampleFroms = refs.map { ref -> ref.from }.distinct().take(MAX_REFERRERS_SHOWN).joinToString(", ")
                "$kind from [$sampleFroms]"
            }
            sb.appendLine("  directReferrers (${entry.directReferrersCount}): $referrerSummary")
        }
        if (entry.discoveryReferences.isNotEmpty()) {
            sb.appendLine("  discoveryReferences: ${entry.discoveryReferences.joinToString(", ")}")
        }
        if (entry.sourceJsonReferences.isNotEmpty()) {
            sb.appendLine("  sourceJsonReferences: ${entry.sourceJsonReferences.joinToString(", ")}")
        }
    }

    companion object {
        private const val DEFAULT_MAX_MATCHES = 20
        private const val MAX_REFERRERS_SHOWN = 3
        private const val BYTES_PER_KB = 1024.0
        private const val BYTES_PER_MB = 1024.0 * 1024.0

        fun formatBytes(bytes: Long): String = when {
            bytes >= BYTES_PER_MB -> String.format(Locale.ROOT, "%.2f MB", bytes / BYTES_PER_MB)
            bytes >= BYTES_PER_KB -> String.format(Locale.ROOT, "%.1f KB", bytes / BYTES_PER_KB)
            else -> "$bytes B"
        }
    }
}
