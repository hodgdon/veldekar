package com.veldekar.buildlogic.audit

import java.io.File

class ReachabilityAnalyzer {

    private class NodeState(
        var status: ReachabilityStatus = ReachabilityStatus.UNREACHABLE,
        var shortestChain: List<KeepChainStep> = emptyList(),
        var keepRuleReason: String? = null,
    )

    private data class BfsConfig(
        val allowedStrengths: Set<EdgeStrength>,
        val targetStatus: ReachabilityStatus,
        val outgoingByStrength: Map<EdgeStrength, Map<String, List<ExtractedReference>>>,
        val states: Map<String, NodeState>,
        val inheritedKeepReason: String? = null,
    )

    fun analyze(
        exportDir: File,
        config: SiteKeepConfig,
        provenanceResolver: ProvenanceResolver? = null,
    ): SiteReachabilityReport {
        val fileSizes = collectFileSizes(exportDir)
        val extraction = ReferenceExtractor().extractAll(exportDir, fileSizes.keys, config.siteUrl)

        val outgoingByStrength = EnumMapBuilder.groupOutgoing(extraction.edges)
        val incomingByTarget = extraction.edges.groupBy { edge -> edge.target }
        val states = fileSizes.keys.associateWith { NodeState() }

        // Pass 1: HTML_DIRECT BFS from entry points
        val entrySeeds = config.entryPoints.filter { entry -> entry in fileSizes }
        entrySeeds.forEach { entry ->
            states.getValue(entry).status = ReachabilityStatus.ENTRY_POINT
        }
        runBfs(
            seeds = entrySeeds,
            config = BfsConfig(
                allowedStrengths = setOf(EdgeStrength.HTML_DIRECT),
                targetStatus = ReachabilityStatus.REACHABLE_HTML,
                outgoingByStrength = outgoingByStrength,
                states = states,
            ),
        )

        // Pass 2: JS_BUNDLE edges from already-reached nodes, then HTML_DIRECT + JS_BUNDLE BFS
        val reachedAfterHtml = states.filterValues { state -> state.status != ReachabilityStatus.UNREACHABLE }.keys.toList()
        runBfs(
            seeds = reachedAfterHtml,
            config = BfsConfig(
                allowedStrengths = setOf(EdgeStrength.JS_BUNDLE, EdgeStrength.HTML_DIRECT),
                targetStatus = ReachabilityStatus.REACHABLE_JS_BUNDLE,
                outgoingByStrength = outgoingByStrength,
                states = states,
            ),
        )

        // Pass 3: Apply keep rules (+ optional followLinks HTML_DIRECT BFS)
        val keepDiagnostics = applyKeepRules(config.keepRules, fileSizes, outgoingByStrength, states)

        // Pass 4: SOURCE_MAP edges from reached/kept nodes
        val reachedBeforeSourceMap = states.filterValues { state -> state.status != ReachabilityStatus.UNREACHABLE }.keys.toList()
        runBfs(
            seeds = reachedBeforeSourceMap,
            config = BfsConfig(
                allowedStrengths = setOf(EdgeStrength.SOURCE_MAP),
                targetStatus = ReachabilityStatus.REACHABLE_SOURCE_MAP,
                outgoingByStrength = outgoingByStrength,
                states = states,
            ),
        )

        // Pass 5: Build entries, tags, and summaries
        val entries = fileSizes.entries.associate { (path, sizeBytes) ->
            val state = states.getValue(path)
            val incoming = incomingByTarget[path].orEmpty()
            val nonDiscoveryIncoming = incoming.filter { edge -> edge.strength != EdgeStrength.DISCOVERY }
            val sortedSamples = incoming
                .sortedWith(compareBy({ edge -> edge.strength.ordinal }, { edge -> edge.from }, { edge -> edge.edgeKind }))
                .take(MAX_SAMPLE_REFERRERS)
                .map { edge ->
                    IncomingReference(from = edge.from, edgeKind = edge.edgeKind, strength = edge.strength, evidence = edge.evidence)
                }
            val discoveryRefs = incoming
                .filter { edge -> edge.strength == EdgeStrength.DISCOVERY }
                .map { edge -> edge.from }
                .distinct()
                .sorted()
            val provenance = provenanceResolver?.resolveProvenance(path) ?: FileProvenance(ProvenanceKind.UNKNOWN)
            val jsonRefs = provenanceResolver?.findSourceJsonReferences(path).orEmpty()
            val tags = computeTags(path, state, incoming)

            path to AuditedFileEntry(
                path = path,
                sizeBytes = sizeBytes,
                status = state.status,
                provenance = provenance,
                shortestChain = state.shortestChain,
                keepRuleReason = state.keepRuleReason,
                directReferrersCount = nonDiscoveryIncoming.size,
                sampleReferrers = sortedSamples,
                discoveryReferences = discoveryRefs,
                sourceJsonReferences = jsonRefs,
                tags = tags,
            )
        }

        val entryList = entries.values.toList()
        val summary = buildSummary(entryList)
        val unreachable = entryList
            .filter { entry -> entry.status == ReachabilityStatus.UNREACHABLE }
            .sortedByDescending { entry -> entry.sizeBytes }
        val opportunities = buildOptimizationOpportunities(entryList)

        return SiteReachabilityReport(
            exportDir = exportDir.invariantSeparatorsPath,
            siteUrl = config.siteUrl,
            summary = summary,
            unreachable = unreachable,
            optimizationOpportunities = opportunities,
            keepRuleDiagnostics = keepDiagnostics,
            danglingReferences = extraction.dangling,
            files = entries,
        )
    }

    fun toSummaryReport(report: SiteReachabilityReport): SiteReachabilitySummaryReport =
        SiteReachabilitySummaryReport(
            exportDir = report.exportDir,
            siteUrl = report.siteUrl,
            summary = report.summary,
            unreachable = report.unreachable,
            optimizationOpportunities = report.optimizationOpportunities,
            keepRuleDiagnostics = report.keepRuleDiagnostics,
            danglingReferences = report.danglingReferences,
        )

    private fun collectFileSizes(exportDir: File): Map<String, Long> {
        if (!exportDir.isDirectory) return emptyMap()
        return exportDir.walkTopDown()
            .filter { file -> file.isFile && file.name != ".DS_Store" }
            .map { file -> file.relativeTo(exportDir).invariantSeparatorsPath to file.length() }
            .sortedBy { pair -> pair.first }
            .toMap(LinkedHashMap())
    }

    private fun runBfs(seeds: List<String>, config: BfsConfig): List<String> {
        val queue = ArrayDeque<String>()
        val newlyVisited = mutableListOf<String>()
        seeds.forEach { seed -> queue.addLast(seed) }

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            val currentState = config.states.getValue(current)
            val outgoingEdges = config.allowedStrengths.flatMap { strength ->
                config.outgoingByStrength[strength]?.get(current).orEmpty()
            }
            for (@Suppress("DestructuringDeclaration") edge in outgoingEdges) {
                val nextState = config.states[edge.target] ?: continue
                if (nextState.status == ReachabilityStatus.UNREACHABLE) {
                    nextState.status = config.targetStatus
                    nextState.shortestChain = currentState.shortestChain + KeepChainStep(
                        from = edge.from,
                        to = edge.target,
                        edgeKind = edge.edgeKind,
                        evidence = edge.evidence,
                    )
                    if (config.inheritedKeepReason != null) {
                        nextState.keepRuleReason = config.inheritedKeepReason
                    }
                    newlyVisited.add(edge.target)
                    queue.addLast(edge.target)
                }
            }
        }
        return newlyVisited
    }

    private fun applyKeepRules(
        keepRules: List<KeepRule>,
        fileSizes: Map<String, Long>,
        outgoingByStrength: Map<EdgeStrength, Map<String, List<ExtractedReference>>>,
        states: Map<String, NodeState>,
    ): KeepRuleDiagnostics {
        val staleRules = mutableListOf<KeepRule>()
        val redundantRules = mutableListOf<KeepRule>()
        val ruleMatches = mutableListOf<KeepRuleMatchSummary>()

        for (rule in keepRules) {
            val matched = fileSizes.keys.filter { path -> SitePathResolver.globMatches(rule.pattern, path) }
            if (matched.isEmpty()) {
                staleRules.add(rule)
                ruleMatches.add(KeepRuleMatchSummary(rule.pattern, rule.category, rule.reason, rule.followLinks, 0, 0, 0L))
                continue
            }

            val allAlreadyReachedFromEntry = matched.all { path ->
                states.getValue(path).status in ENTRY_OR_APP_REACHABLE
            }
            if (allAlreadyReachedFromEntry) {
                redundantRules.add(rule)
            }

            val directKept = mutableListOf<String>()
            for (path in matched) {
                val state = states.getValue(path)
                if (state.status == ReachabilityStatus.UNREACHABLE) {
                    state.status = ReachabilityStatus.KEPT_BY_RULE
                    state.keepRuleReason = rule.reason
                    state.shortestChain = listOf(
                        KeepChainStep(
                            from = "keep-rule:${rule.pattern}",
                            to = path,
                            edgeKind = "keep-rule:${rule.category}",
                            evidence = rule.reason,
                        ),
                    )
                    directKept.add(path)
                }
            }

            val transitivelyKept = if (rule.followLinks && directKept.isNotEmpty()) {
                runBfs(
                    seeds = directKept,
                    config = BfsConfig(
                        allowedStrengths = setOf(EdgeStrength.HTML_DIRECT),
                        targetStatus = ReachabilityStatus.KEPT_BY_RULE,
                        outgoingByStrength = outgoingByStrength,
                        states = states,
                        inheritedKeepReason = rule.reason,
                    ),
                )
            } else {
                emptyList()
            }

            val totalNewlyKept = directKept + transitivelyKept
            val newlyKeptBytes = totalNewlyKept.sumOf { path -> fileSizes.getValue(path) }
            ruleMatches.add(
                KeepRuleMatchSummary(
                    pattern = rule.pattern,
                    category = rule.category,
                    reason = rule.reason,
                    followLinks = rule.followLinks,
                    matchedFiles = matched.size,
                    newlyKeptFiles = totalNewlyKept.size,
                    newlyKeptBytes = newlyKeptBytes,
                ),
            )
        }

        return KeepRuleDiagnostics(
            staleRules = staleRules,
            redundantRules = redundantRules,
            ruleMatches = ruleMatches,
        )
    }

    private fun computeTags(
        path: String,
        state: NodeState,
        incoming: List<ExtractedReference>,
    ): List<String> {
        val tags = mutableListOf<String>()
        val htmlIncoming = incoming.filter { edge -> edge.strength == EdgeStrength.HTML_DIRECT }
        if (
            (state.status == ReachabilityStatus.REACHABLE_HTML || state.status == ReachabilityStatus.REACHABLE_JS_BUNDLE) &&
            htmlIncoming.isNotEmpty() &&
            htmlIncoming.all { edge -> edge.edgeKind == "html:meta-og-image" || edge.edgeKind == "html:meta-twitter-image" }
        ) {
            tags.add("og-image-only")
        }
        if (path.endsWith("-small-small.webp") || path.endsWith("_small_small.webp")) {
            tags.add("double-small-thumbnail")
        }
        if (state.status == ReachabilityStatus.REACHABLE_SOURCE_MAP || path.endsWith(".map")) {
            tags.add("source-map")
        }
        if (state.status == ReachabilityStatus.REACHABLE_JS_BUNDLE && path.endsWith(".html")) {
            tags.add("js-only-html-page")
        }
        if (state.shortestChain.lastOrNull()?.edgeKind == "js:url-template") {
            tags.add("tile-template-match")
        }
        return tags
    }

    private fun buildSummary(entries: List<AuditedFileEntry>): SiteAuditSummary {
        val byStatus = linkedMapOf<String, StatusBucket>()
        for (status in ReachabilityStatus.entries) {
            val matching = entries.filter { entry -> entry.status == status }
            if (matching.isNotEmpty()) {
                byStatus[status.name] = StatusBucket(
                    fileCount = matching.size,
                    totalBytes = matching.sumOf { entry -> entry.sizeBytes },
                )
            }
        }
        val byTopLevelDir = entries
            .groupBy { entry -> entry.path.substringBefore('/', missingDelimiterValue = "(root)") }
            .map { (dir, group) ->
                val unreachableInDir = group.filter { entry -> entry.status == ReachabilityStatus.UNREACHABLE }
                DirectoryBucket(
                    directory = dir,
                    fileCount = group.size,
                    totalBytes = group.sumOf { entry -> entry.sizeBytes },
                    unreachableCount = unreachableInDir.size,
                    unreachableBytes = unreachableInDir.sumOf { entry -> entry.sizeBytes },
                )
            }
            .sortedByDescending { bucket -> bucket.totalBytes }

        return SiteAuditSummary(
            totalFiles = entries.size,
            totalBytes = entries.sumOf { entry -> entry.sizeBytes },
            byStatus = byStatus,
            byTopLevelDir = byTopLevelDir,
        )
    }

    private fun buildOptimizationOpportunities(entries: List<AuditedFileEntry>): OptimizationOpportunities =
        OptimizationOpportunities(
            sourceMaps = entries.filter { entry -> "source-map" in entry.tags }.sortedByDescending { entry -> entry.sizeBytes },
            doubleSmallThumbnails = entries.filter { entry -> "double-small-thumbnail" in entry.tags }.sortedByDescending { entry -> entry.sizeBytes },
            largestOgImageOnly = entries.filter { entry -> "og-image-only" in entry.tags }
                .sortedByDescending { entry -> entry.sizeBytes }
                .take(MAX_OG_IMAGE_ONLY_OPPORTUNITIES),
            jsOnlyHtmlPages = entries.filter { entry -> "js-only-html-page" in entry.tags }.sortedBy { entry -> entry.path },
        )

    private object EnumMapBuilder {
        fun groupOutgoing(edges: List<ExtractedReference>): Map<EdgeStrength, Map<String, List<ExtractedReference>>> =
            edges.groupBy { edge -> edge.strength }
                .mapValues { (_, group) -> group.groupBy { edge -> edge.from } }
    }

    companion object {
        private const val MAX_SAMPLE_REFERRERS = 8
        private const val MAX_OG_IMAGE_ONLY_OPPORTUNITIES = 15
        private val ENTRY_OR_APP_REACHABLE = setOf(
            ReachabilityStatus.ENTRY_POINT,
            ReachabilityStatus.REACHABLE_HTML,
            ReachabilityStatus.REACHABLE_JS_BUNDLE,
        )
    }
}
