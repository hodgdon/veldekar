package com.veldekar.buildlogic.audit

import kotlinx.serialization.Serializable

@Serializable
enum class OpenGraphAuditMode {
    STATIC,
    LIVE,
}

@Serializable
enum class OpenGraphSeverity {
    ERROR,
    WARNING,
    NOTICE,
}

@Serializable
enum class OpenGraphPageCategory {
    CORE,
    SESSION,
    SPELL,
}

@Serializable
data class OpenGraphIssue(
    val severity: OpenGraphSeverity,
    val code: String,
    val message: String,
)

@Serializable
data class OpenGraphMetadata(
    val pageTitle: String? = null,
    val ogTitle: String? = null,
    val ogDescription: String? = null,
    val ogUrl: String? = null,
    val ogSiteName: String? = null,
    val ogType: String? = null,
    val ogImage: String? = null,
    val ogImageWidth: Int? = null,
    val ogImageHeight: Int? = null,
    val ogImageAlt: String? = null,
    val twitterCard: String? = null,
    val twitterTitle: String? = null,
    val twitterDescription: String? = null,
    val twitterImage: String? = null,
    val twitterImageAlt: String? = null,
    val themeColor: String? = null,
    val twitterPropertyTags: List<String> = emptyList(),
    val headEndByteOffset: Int = -1,
    val htmlSizeBytes: Int = 0,
)

@Serializable
data class HttpTrace(
    val requestedUrl: String,
    val finalUrl: String,
    val finalStatus: Int,
    val redirectChain: List<String> = emptyList(),
    val contentType: String? = null,
    val durationMs: Long = 0,
    val error: String? = null,
)

@Serializable
data class ImageAuditInfo(
    val declaredUrl: String? = null,
    val previewSrc: String? = null,
    val status: Int? = null,
    val contentType: String? = null,
    val sizeBytes: Long? = null,
    val actualWidth: Int? = null,
    val actualHeight: Int? = null,
    val error: String? = null,
)

@Serializable
data class OpenGraphTarget(
    val route: String,
    val canonicalUrl: String,
    val siteUrl: String,
)

@Serializable
data class PageOpenGraphAudit(
    val route: String,
    val canonicalUrl: String,
    val sourceLabel: String,
    val category: OpenGraphPageCategory,
    val metadata: OpenGraphMetadata,
    val httpTrace: HttpTrace? = null,
    val imageAudit: ImageAuditInfo? = null,
    val issues: List<OpenGraphIssue> = emptyList(),
)

@Serializable
data class OpenGraphAuditSummary(
    val totalPages: Int,
    val errorPages: Int,
    val warningPages: Int,
    val noticePages: Int,
    val cleanPages: Int,
    val totalErrors: Int,
    val totalWarnings: Int,
    val totalNotices: Int,
    val byCategory: Map<String, Int>,
    val avgLatencyMs: Long? = null,
)

@Serializable
data class OpenGraphAuditReport(
    val mode: OpenGraphAuditMode,
    val siteUrl: String,
    val generatedAtUtc: String,
    val userAgent: String? = null,
    val summary: OpenGraphAuditSummary,
    val pages: List<PageOpenGraphAudit>,
)
