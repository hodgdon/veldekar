package com.veldekar.buildlogic.audit

import java.io.File

class ProvenanceResolver(
    private val repoRoot: File,
    private val publicResourcesDir: File,
    generatedRootDir: File?,
    jsonSourceDir: File?,
) {
    private val generatedIndex: Map<String, Pair<String, String>> = buildGeneratedIndex(generatedRootDir)
    private val jsonContents: Map<String, String> = loadJsonContents(jsonSourceDir)

    fun resolveProvenance(relPath: String): FileProvenance {
        val publicFile = File(publicResourcesDir, relPath)
        if (publicFile.isFile) {
            return FileProvenance(
                kind = ProvenanceKind.SOURCE_PUBLIC,
                sourcePath = toRepoRelative(publicFile),
            )
        }
        val generated = generatedIndex[relPath]
        if (generated != null) {
            return FileProvenance(
                kind = ProvenanceKind.GENERATED_RESOURCE,
                sourcePath = generated.second,
                generator = generated.first,
            )
        }
        if (relPath.endsWith(".html") || relPath in EXPORT_ARTIFACTS) {
            return FileProvenance(
                kind = ProvenanceKind.EXPORT_ARTIFACT,
                sourcePath = null,
                generator = "kobwebExport",
            )
        }
        return FileProvenance(kind = ProvenanceKind.UNKNOWN)
    }

    fun findSourceJsonReferences(relPath: String): List<String> {
        val quotedPath = "\"$relPath\""
        val quotedLeadingSlash = "\"/$relPath\""
        return jsonContents.entries
            .filter { entry -> entry.value.contains(quotedPath) || entry.value.contains(quotedLeadingSlash) }
            .map { entry -> entry.key }
            .sorted()
    }

    private fun buildGeneratedIndex(generatedRootDir: File?): Map<String, Pair<String, String>> {
        if (generatedRootDir == null || !generatedRootDir.isDirectory) {
            return emptyMap()
        }
        val map = linkedMapOf<String, Pair<String, String>>()
        val generatorDirs = generatedRootDir.listFiles()?.filter { dir -> dir.isDirectory }.orEmpty()
        for (genDir in generatorDirs.sortedBy { dir -> dir.name }) {
            val publicSubdir = File(genDir, "resources/public")
            if (publicSubdir.isDirectory) {
                publicSubdir.walkTopDown()
                    .filter { file -> file.isFile && file.name != ".DS_Store" }
                    .forEach { file ->
                        val rel = file.relativeTo(publicSubdir).invariantSeparatorsPath
                        map.putIfAbsent(rel, genDir.name to toRepoRelative(file))
                    }
            }
        }
        return map
    }

    private fun loadJsonContents(jsonSourceDir: File?): Map<String, String> {
        if (jsonSourceDir == null || !jsonSourceDir.isDirectory) {
            return emptyMap()
        }
        val files = jsonSourceDir.listFiles().orEmpty()
            .filter { file ->
                file.isFile &&
                    (file.extension == "json" || file.extension == "geojson") &&
                    file.name != "site-keep-rules.json" &&
                    !file.name.endsWith(".schema.json")
            }
            .sortedBy { file -> file.name }
        return files.associate { file -> toRepoRelative(file) to file.readText() }
    }

    private fun toRepoRelative(file: File): String =
        runCatching { file.canonicalFile.relativeTo(repoRoot.canonicalFile).invariantSeparatorsPath }
            .getOrDefault(file.invariantSeparatorsPath)

    companion object {
        private val EXPORT_ARTIFACTS = setOf(
            "veldekar.js",
            "veldekar.js.map",
            ".nojekyll",
        )
    }
}
