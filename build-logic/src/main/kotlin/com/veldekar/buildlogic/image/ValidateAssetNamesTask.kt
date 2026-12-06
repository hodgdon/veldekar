package com.veldekar.buildlogic.image

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.text.Normalizer
import java.util.Locale

data class AssetNameViolation(
    val path: String,
    val reason: String,
    val suggestion: String,
)

private val KEBAB_SEGMENT_REGEX = Regex("^[a-z0-9]+(?:-[a-z0-9]+)*$")
private val KEBAB_FILE_REGEX = Regex("^[a-z0-9]+(?:-[a-z0-9]+)*\\.[a-z0-9]+$")
private val CAMEL_BOUNDARY_REGEX = Regex("([a-z0-9])([A-Z])")
private val ACRONYM_BOUNDARY_REGEX = Regex("([A-Z]+)([A-Z][a-z])")
private val COMBINING_MARKS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")
private val NON_ALNUM_REGEX = Regex("[^a-z0-9]+")
private val PERCENT_TOKEN_REGEX = Regex("(?:^|-)[0-9]+percent(?:-|$)")
private val FORBIDDEN_JARGON_SUFFIXES = listOf(
    "-optimized",
    "-plain",
    "-crop",
    "-resize",
    "-transparent",
)

internal fun suggestKebabCaseName(name: String): String {
    val dotIndex = name.lastIndexOf('.')
    val hasExtension = dotIndex > 0 && dotIndex < name.length - 1
    val rawStem = if (hasExtension) name.substring(0, dotIndex) else name
    val rawExt = if (hasExtension) name.substring(dotIndex + 1) else ""

    val cleanStem = normalizeKebabSegment(rawStem).ifEmpty { "asset" }
    if (!hasExtension) return cleanStem

    val cleanExt = stripDiacritics(rawExt)
        .lowercase(Locale.ROOT)
        .replace(NON_ALNUM_REGEX, "")
    return if (cleanExt.isNotEmpty()) "$cleanStem.$cleanExt" else cleanStem
}

private fun normalizeKebabSegment(raw: String): String {
    val ascii = stripDiacritics(raw)
    val withCamelHyphens = ascii
        .replace(ACRONYM_BOUNDARY_REGEX, "$1-$2")
        .replace(CAMEL_BOUNDARY_REGEX, "$1-$2")
    return withCamelHyphens
        .lowercase(Locale.ROOT)
        .replace(NON_ALNUM_REGEX, "-")
        .trim('-')
}

private fun stripDiacritics(value: String): String {
    val normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
    return normalized.replace(COMBINING_MARKS_REGEX, "")
}

private fun findExportJargonReason(stem: String): String? {
    val matchedSuffix = FORBIDDEN_JARGON_SUFFIXES.firstOrNull { stem.endsWith(it) }
    if (matchedSuffix != null) {
        return "contains forbidden export jargon suffix '$matchedSuffix'"
    }
    if (PERCENT_TOKEN_REGEX.containsMatchIn(stem)) {
        return "contains forbidden percentage/export jargon in filename"
    }
    return null
}

private fun suggestWithoutJargon(fileName: String): String {
    val kebab = suggestKebabCaseName(fileName)
    val dotIndex = kebab.lastIndexOf('.')
    if (dotIndex <= 0) return kebab
    var stem = kebab.substring(0, dotIndex)
    val ext = kebab.substring(dotIndex)
    for (suffix in FORBIDDEN_JARGON_SUFFIXES) {
        if (stem.endsWith(suffix)) {
            stem = stem.removeSuffix(suffix)
        }
    }
    stem = stem.replace(PERCENT_TOKEN_REGEX, "-").trim('-')
    return (stem.ifEmpty { "asset" }) + ext
}

internal fun validateAssetTree(
    rootDir: File,
    displayPrefix: String,
    ignoredRelativePaths: Set<String> = emptySet(),
    forbidExportJargon: Boolean = false,
): List<AssetNameViolation> {
    if (!rootDir.exists() || !rootDir.isDirectory) return emptyList()

    val normalizedIgnored = ignoredRelativePaths.map { it.trim('/') }.toSet()
    val violations = mutableListOf<AssetNameViolation>()

    rootDir.walkTopDown()
        .onEnter { dir ->
            if (dir == rootDir) return@onEnter true
            val relDir = dir.relativeTo(rootDir).invariantSeparatorsPath
            if (relDir in normalizedIgnored) return@onEnter false
            if (!KEBAB_SEGMENT_REGEX.matches(dir.name)) {
                violations.add(
                    AssetNameViolation(
                        path = "$displayPrefix/$relDir/",
                        reason = "directory name must be lowercase ASCII kebab-case",
                        suggestion = normalizeKebabSegment(dir.name).ifEmpty { "dir" },
                    )
                )
            }
            true
        }
        .filter { it.isFile && it.name != ".DS_Store" }
        .sortedBy { it.invariantSeparatorsPath }
        .forEach { file ->
            val relPath = file.relativeTo(rootDir).invariantSeparatorsPath
            if (relPath in normalizedIgnored) return@forEach

            val displayPath = "$displayPrefix/$relPath"
            if (!KEBAB_FILE_REGEX.matches(file.name)) {
                violations.add(
                    AssetNameViolation(
                        path = displayPath,
                        reason = "filename must be lowercase ASCII kebab-case with a lowercase extension",
                        suggestion = suggestKebabCaseName(file.name),
                    )
                )
                return@forEach
            }

            if (forbidExportJargon) {
                val stem = file.name.substringBeforeLast('.')
                val jargonReason = findExportJargonReason(stem)
                if (jargonReason != null) {
                    violations.add(
                        AssetNameViolation(
                            path = displayPath,
                            reason = jargonReason,
                            suggestion = suggestWithoutJargon(file.name),
                        )
                    )
                }
            }
        }

    return violations
}

internal fun validateSvgSourceTree(svgDir: File): List<AssetNameViolation> =
    validateAssetTree(
        rootDir = svgDir,
        displayPrefix = "site/src/svg",
        forbidExportJargon = true,
    )

internal fun validateTilesSourceTree(tilesDir: File): List<AssetNameViolation> =
    validateAssetTree(
        rootDir = tilesDir,
        displayPrefix = "site/src/tiles",
        forbidExportJargon = true,
    )

/**
 * Gradle verification task that fails the build if any published asset under
 * `site/src/jsMain/resources/public`, `site/src/svg/`, `site/src/tiles/`, or
 * source artwork under `images/` violates the lowercase ASCII kebab-case naming convention.
 */
abstract class ValidateAssetNamesTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val publicDir: DirectoryProperty

    @get:InputDirectory
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sourceImagesDir: DirectoryProperty

    @get:InputDirectory
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val svgSourceDir: DirectoryProperty

    @get:InputDirectory
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val tilesSourceDir: DirectoryProperty

    @get:Input
    abstract val ignoredPublicRelativePaths: SetProperty<String>

    init {
        group = "verification"
        description = "Validates that published public assets and source images follow lowercase kebab-case naming conventions."
        ignoredPublicRelativePaths.convention(DEFAULT_IGNORED_PUBLIC_PATHS)
    }

    @TaskAction
    fun validate() {
        val ignored = ignoredPublicRelativePaths.get()
        val violations = mutableListOf<AssetNameViolation>()

        violations.addAll(
            validateAssetTree(
                rootDir = publicDir.get().asFile,
                displayPrefix = "site/src/jsMain/resources/public",
                ignoredRelativePaths = ignored,
                forbidExportJargon = true,
            )
        )

        val sourceDir = sourceImagesDir.orNull?.asFile
        if (sourceDir != null && sourceDir.exists()) {
            violations.addAll(
                validateAssetTree(
                    rootDir = sourceDir,
                    displayPrefix = "images",
                    forbidExportJargon = false,
                )
            )
        }

        val svgDir = svgSourceDir.orNull?.asFile
        if (svgDir != null && svgDir.exists()) {
            violations.addAll(
                validateSvgSourceTree(svgDir)
            )
        }

        val tilesDir = tilesSourceDir.orNull?.asFile
        if (tilesDir != null && tilesDir.exists()) {
            violations.addAll(
                validateTilesSourceTree(tilesDir)
            )
        }

        if (violations.isNotEmpty()) {
            val details = violations.joinToString("\n") { v ->
                "  - ${v.path}: ${v.reason} (suggested: ${v.suggestion})"
            }
            throw IllegalStateException(
                "Asset naming convention check failed (${violations.size} violation(s)):\n" +
                    "$details\n\n" +
                    "Use lowercase ASCII kebab-case (bare name for primary, '-small' for inline smaller variant, " +
                    "'-preview' for 1200x630 social/OG crop). See README.md and AGENTS.md ('Asset Naming Conventions')."
            )
        }

        logger.info("All published public assets and source images follow kebab-case naming conventions.")
    }

    companion object {
        val DEFAULT_IGNORED_PUBLIC_PATHS: Set<String> = setOf(
            "CNAME",
            ".nojekyll",
            "robots.txt",
            "leaflet/Leaflet.CountrySelect.js",
        )
    }
}
