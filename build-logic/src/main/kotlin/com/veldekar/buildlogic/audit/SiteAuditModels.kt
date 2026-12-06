package com.veldekar.buildlogic.audit

import kotlinx.serialization.Serializable

@Serializable
data class SiteKeepConfig(
    val siteUrl: String = "https://veldekar.com",
    val entryPoints: List<String> = listOf("index.html"),
    val keepRules: List<KeepRule> = emptyList(),
)

@Serializable
data class KeepRule(
    val pattern: String,
    val reason: String,
    val category: String = "other",
    val followLinks: Boolean = false,
)

@Serializable
enum class EdgeStrength {
    HTML_DIRECT,
    JS_BUNDLE,
    SOURCE_MAP,
    DISCOVERY,
}

@Serializable
enum class ReachabilityStatus {
    ENTRY_POINT,
    REACHABLE_HTML,
    REACHABLE_JS_BUNDLE,
    KEPT_BY_RULE,
    REACHABLE_SOURCE_MAP,
    UNREACHABLE,
}

@Serializable
enum class ProvenanceKind {
    SOURCE_PUBLIC,
    GENERATED_RESOURCE,
    EXPORT_ARTIFACT,
    UNKNOWN,
}

@Serializable
data class ExtractedReference(
    val from: String,
    val target: String,
    val edgeKind: String,
    val strength: EdgeStrength,
    val evidence: String,
)

@Serializable
data class DanglingReference(
    val from: String,
    val rawReference: String,
    val edgeKind: String,
)

@Serializable
data class FileProvenance(
    val kind: ProvenanceKind,
    val sourcePath: String? = null,
    val generator: String? = null,
)

@Serializable
data class KeepChainStep(
    val from: String,
    val to: String,
    val edgeKind: String,
    val evidence: String,
)

@Serializable
data class IncomingReference(
    val from: String,
    val edgeKind: String,
    val strength: EdgeStrength,
    val evidence: String,
)

@Serializable
data class AuditedFileEntry(
    val path: String,
    val sizeBytes: Long,
    val status: ReachabilityStatus,
    val provenance: FileProvenance,
    val shortestChain: List<KeepChainStep> = emptyList(),
    val keepRuleReason: String? = null,
    val directReferrersCount: Int = 0,
    val sampleReferrers: List<IncomingReference> = emptyList(),
    val discoveryReferences: List<String> = emptyList(),
    val sourceJsonReferences: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
)

@Serializable
data class StatusBucket(
    val fileCount: Int,
    val totalBytes: Long,
)

@Serializable
data class DirectoryBucket(
    val directory: String,
    val fileCount: Int,
    val totalBytes: Long,
    val unreachableCount: Int,
    val unreachableBytes: Long,
)

@Serializable
data class SiteAuditSummary(
    val totalFiles: Int,
    val totalBytes: Long,
    val byStatus: Map<String, StatusBucket>,
    val byTopLevelDir: List<DirectoryBucket>,
)

@Serializable
data class KeepRuleMatchSummary(
    val pattern: String,
    val category: String,
    val reason: String,
    val followLinks: Boolean,
    val matchedFiles: Int,
    val newlyKeptFiles: Int,
    val newlyKeptBytes: Long,
)

@Serializable
data class KeepRuleDiagnostics(
    val staleRules: List<KeepRule>,
    val redundantRules: List<KeepRule>,
    val ruleMatches: List<KeepRuleMatchSummary>,
)

@Serializable
data class OptimizationOpportunities(
    val sourceMaps: List<AuditedFileEntry>,
    val doubleSmallThumbnails: List<AuditedFileEntry>,
    val largestOgImageOnly: List<AuditedFileEntry>,
    val jsOnlyHtmlPages: List<AuditedFileEntry>,
)

@Serializable
data class SiteReachabilitySummaryReport(
    val exportDir: String,
    val siteUrl: String,
    val summary: SiteAuditSummary,
    val unreachable: List<AuditedFileEntry>,
    val optimizationOpportunities: OptimizationOpportunities,
    val keepRuleDiagnostics: KeepRuleDiagnostics,
    val danglingReferences: List<DanglingReference>,
)

@Serializable
data class SiteReachabilityReport(
    val exportDir: String,
    val siteUrl: String,
    val summary: SiteAuditSummary,
    val unreachable: List<AuditedFileEntry>,
    val optimizationOpportunities: OptimizationOpportunities,
    val keepRuleDiagnostics: KeepRuleDiagnostics,
    val danglingReferences: List<DanglingReference>,
    val files: Map<String, AuditedFileEntry>,
)
