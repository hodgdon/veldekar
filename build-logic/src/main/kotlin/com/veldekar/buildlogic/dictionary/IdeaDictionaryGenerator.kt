package com.veldekar.buildlogic.dictionary

import com.veldekar.buildlogic.calendar.VeldekarDate
import com.veldekar.buildlogic.lore.God
import com.veldekar.buildlogic.lore.Guild
import com.veldekar.buildlogic.places.GeoJsonReader
import com.veldekar.buildlogic.places.stringProperty
import kotlinx.serialization.json.Json
import org.intellij.lang.annotations.Language
import java.io.File
import java.util.Locale

/**
 * Generates an IntelliJ plain-text custom dictionary (`veldekar.dic`) from canonical campaign
 * spellings and lore data while excluding known misspelling tokens.
 */
object IdeaDictionaryGenerator {
    private val NON_WORD_REGEX = Regex("[^\\p{L}'’]+")
    private val POSSESSIVE_SUFFIX_REGEX = Regex("['’][sS]$")
    private val GEO_PROPERTIES = listOf("name", "capital", "leader")
    private val JSON = Json { ignoreUnknownKeys = true }
    private val GEO_JSON_READER = GeoJsonReader(JSON)

    /**
     * Reads campaign spelling and lore files and writes sorted dictionary words to [outputFile].
     */
    fun generate(
        canonicalSpellingsCsvFile: File,
        veldekarGeoJsonFile: File,
        godsJsonFile: File,
        guildsJsonFile: File,
        outputFile: File,
    ) {
        val words = extractWords(
            canonicalSpellingsCsvText = canonicalSpellingsCsvFile.readText(Charsets.UTF_8),
            veldekarGeoJsonText = veldekarGeoJsonFile.readText(Charsets.UTF_8),
            godsJsonText = godsJsonFile.readText(Charsets.UTF_8),
            guildsJsonText = guildsJsonFile.readText(Charsets.UTF_8),
        )
        outputFile.parentFile?.mkdirs()
        val content = if (words.isEmpty()) "" else words.joinToString("\n", postfix = "\n")
        outputFile.writeText(content, Charsets.UTF_8)
    }

    /**
     * Extracts sorted lowercase dictionary words across CSV canonical spellings, GeoJSON places,
     * gods, guilds, and in-world calendar seasons, excluding tokens unique to CSV misspellings.
     */
    fun extractWords(
        canonicalSpellingsCsvText: String,
        @Language("JSON") veldekarGeoJsonText: String,
        @Language("JSON") godsJsonText: String,
        @Language("JSON") guildsJsonText: String,
    ): List<String> {
        val (csvValidTokens, misspellingTokens) = extractCsvTokens(canonicalSpellingsCsvText)
        val forbiddenTokens = misspellingTokens - csvValidTokens

        val geoTokens = extractGeoJsonTokens(veldekarGeoJsonText)
        val godTokens = extractGodTokens(godsJsonText)
        val guildTokens = extractGuildTokens(guildsJsonText)
        val seasonTokens = VeldekarDate.Season.entries
            .flatMap { season -> tokenize(VeldekarDate(season, 1).seasonText()) }
            .toSet()

        return ((csvValidTokens + geoTokens + godTokens + guildTokens + seasonTokens) - forbiddenTokens).sorted()
    }

    private fun extractCsvTokens(csvText: String): Pair<Set<String>, Set<String>> {
        val validTokens = mutableSetOf<String>()
        val misspellingTokens = mutableSetOf<String>()

        csvText.lineSequence()
            .map { line -> line.trimEnd('\r') }
            .filter { line -> line.isNotBlank() }
            .map { line -> parseCsvRow(line) }
            .filter { columns -> columns.firstOrNull()?.trim() != "canonical_spelling" }
            .forEach { columns ->
                columns.getOrNull(0)?.let { canonical ->
                    validTokens.addAll(tokenize(canonical))
                }
                columns.getOrNull(2)?.split('|')?.forEach { misspelling ->
                    misspellingTokens.addAll(tokenize(misspelling))
                }
                columns.getOrNull(3)?.split('|')?.forEach { alias ->
                    validTokens.addAll(tokenize(alias))
                }
            }

        return validTokens to misspellingTokens
    }

    private fun extractGeoJsonTokens(geoJsonText: String): Set<String> {
        val collection = GEO_JSON_READER.parseGeoJsonFeatureCollectionText(geoJsonText)
        val tokens = mutableSetOf<String>()
        for (feature in collection.features) {
            for (key in GEO_PROPERTIES) {
                val value = feature.stringProperty(key)
                if (!value.isNullOrBlank()) {
                    tokens.addAll(tokenize(value))
                }
            }
        }
        return tokens
    }

    private fun extractGodTokens(godsJsonText: String): Set<String> =
        JSON.decodeFromString<List<God>>(godsJsonText)
            .flatMapTo(mutableSetOf()) { god -> tokenize(god.name) }

    private fun extractGuildTokens(guildsJsonText: String): Set<String> =
        JSON.decodeFromString<List<Guild>>(guildsJsonText)
            .flatMapTo(mutableSetOf()) { guild ->
                tokenize(guild.name) + tokenize(guild.headquarters)
            }

    internal fun parseCsvRow(line: String): List<String> {
        val fields = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var index = 0
        while (index < line.length) {
            val ch = line[index]
            if (ch == '"') {
                if (inQuotes && index + 1 < line.length && line[index + 1] == '"') {
                    current.append('"')
                    index += 1
                } else {
                    inQuotes = !inQuotes
                }
            } else if (ch == ',' && !inQuotes) {
                fields.add(current.toString())
                current.setLength(0)
            } else {
                current.append(ch)
            }
            index += 1
        }
        fields.add(current.toString())
        return fields
    }

    internal fun tokenize(text: String): Set<String> {
        val tokens = mutableSetOf<String>()
        NON_WORD_REGEX.split(text).forEach { raw ->
            val trimmed = raw.trim('\'', '’')
            val normalized = trimmed
                .replace(POSSESSIVE_SUFFIX_REGEX, "")
                .replace('’', '\'')
                .lowercase(Locale.ROOT)
            if (normalized.isNotEmpty()) {
                if ('\'' in normalized) {
                    if (normalized.count { ch -> ch.isLetter() } >= 2) {
                        tokens.add(normalized)
                    }
                    normalized.split('\'')
                        .filter { part -> part.length >= 2 }
                        .forEach { part -> tokens.add(part) }
                } else if (normalized.length >= 2) {
                    tokens.add(normalized)
                }
            }
        }
        return tokens
    }
}
