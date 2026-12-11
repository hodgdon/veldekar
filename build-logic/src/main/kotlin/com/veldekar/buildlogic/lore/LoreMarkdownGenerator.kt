package com.veldekar.buildlogic.lore

import com.veldekar.buildlogic.lore.GuildType.FIGHTER
import com.veldekar.buildlogic.lore.GuildType.MAGIC
import com.veldekar.buildlogic.lore.GuildType.THIEF
import com.veldekar.buildlogic.lore.GuildType.TRADE
import com.veldekar.buildlogic.places.GeoJsonReader
import com.veldekar.buildlogic.places.category
import com.veldekar.buildlogic.places.stringProperty
import kotlinx.serialization.json.Json
import java.io.File
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private data class GuildMapLinks(
    val knownCities: Set<String>,
    val knownCountries: Set<String>,
    val freeCities: Set<String>,
)

/**
 * Generates clean standalone history.md, gods.md, and guilds.md files without Kobweb YAML frontmatter.
 */
fun generatePublicLoreMarkdown(
    historyFile: File,
    godsFile: File,
    guildsFile: File,
    veldekarGeoJsonFile: File,
    outputDir: File,
) {
    outputDir.mkdirs()
    outputDir.listFiles()
        ?.filter { it.isFile && it.extension.equals("md", ignoreCase = true) }
        ?.forEach { it.delete() }

    val json = Json
    val guildMapLinks = parseGuildMapLinks(json, veldekarGeoJsonFile)

    File(outputDir, "history.md").writeText("# History\n\n" + buildHistoryBody(json, historyFile))
    File(outputDir, "gods.md").writeText("# Gods\n\n" + buildGodsBody(json, godsFile))
    File(outputDir, "guilds.md").writeText("# Guilds\n\n" + buildGuildsBody(json, guildsFile, guildMapLinks))
}

private fun buildHistoryBody(json: Json, historyFile: File): String = buildString {
    try {
        val histories = json.decodeFromString<List<HistoryEntry>>(historyFile.readText())
        histories.forEach { history ->
            appendLine("## ${history.title}")
            appendLine()
            appendLine(history.description)
            appendLine()
        }
    } catch (e: Exception) {
        System.err.println("Failed to parse history.json: ${e.message}")
        throw e
    }
}

private fun buildGodsBody(json: Json, godsFile: File): String = buildString {
    try {
        val gods = json.decodeFromString<List<God>>(godsFile.readText())

        appendLine("| Alignment | Name | Title |")
        appendLine("|-----------|------|-------|")

        gods.groupBy { it.alignment }
            .toSortedMap()
            .forEach { (alignment, godsList) ->
                godsList.forEach { god ->
                    appendLine("| ${alignment.displayText()} | ${god.name} | ${god.title} |")
                }
            }
        appendLine()
    } catch (e: Exception) {
        System.err.println("Failed to parse gods.json: ${e.message}")
        throw e
    }
}

private fun buildGuildsBody(
    json: Json,
    guildsFile: File,
    guildMapLinks: GuildMapLinks,
): String = buildString {
    try {
        val guilds = json.decodeFromString<List<Guild>>(guildsFile.readText())
        val guildsByType = guilds.groupBy { it.guildType }

        listOf(MAGIC, FIGHTER, THIEF, TRADE)
            .forEach { guildType ->
                guildsByType[guildType]?.let { typeGuilds ->
                    appendLine("## ${guildType.displayText()} Guilds")
                    appendLine()

                    val hasSpecialty = typeGuilds.any { it.magicType != null }

                    if (hasSpecialty) {
                        val specialtyHeader = when (guildType) {
                            MAGIC -> "Magic Type"
                            THIEF -> "Thief Type"
                            else -> "Type"
                        }
                        appendLine("| $specialtyHeader | Name | Headquarters |")
                        appendLine("|${"-".repeat(specialtyHeader.length + 2)}|------|--------------|")
                        typeGuilds.forEach { guild ->
                            val specialty = guild.magicType?.displayText() ?: ""
                            val hq = formatGuildHeadquarters(
                                guild.headquarters,
                                guildMapLinks.knownCities,
                                guildMapLinks.knownCountries,
                                guildMapLinks.freeCities,
                            )
                            appendLine("| $specialty | ${guild.name} | $hq |")
                        }
                    } else {
                        appendLine("| Name | Headquarters |")
                        appendLine("|------|--------------|")
                        typeGuilds.forEach { guild ->
                            val hq = formatGuildHeadquarters(
                                guild.headquarters,
                                guildMapLinks.knownCities,
                                guildMapLinks.knownCountries,
                                guildMapLinks.freeCities,
                            )
                            appendLine("| ${guild.name} | $hq |")
                        }
                    }
                    appendLine()
                }
            }
    } catch (e: Exception) {
        System.err.println("Failed to parse guilds.json: ${e.message}")
        throw e
    }
}

private fun parseGuildMapLinks(json: Json, veldekarGeoJsonFile: File): GuildMapLinks {
    val collection = GeoJsonReader(json).parseGeoJsonFeatureCollectionText(veldekarGeoJsonFile.readText())

    val knownCities = mutableSetOf<String>()
    val freeCities = mutableSetOf<String>()
    val knownCountries = mutableSetOf<String>()

    for (feature in collection.features) {
        val category = feature.category()
        val name = feature.stringProperty("name")
        if (category != null && name != null) {
            when (category) {
                "country" -> knownCountries.add(name)
                "free_city" -> {
                    knownCities.add(name)
                    freeCities.add(name)
                }
                "capital", "city" -> knownCities.add(name)
            }
        }
    }

    return GuildMapLinks(
        knownCities = knownCities,
        knownCountries = knownCountries,
        freeCities = freeCities,
    )
}

internal fun formatGuildHeadquarters(
    headquarters: String,
    knownCities: Set<String>,
    knownCountries: Set<String>,
    freeCities: Set<String>,
): String {
    if (headquarters.isBlank() || headquarters == "None") {
        return headquarters
    }

    return headquarters.split(",").joinToString(", ") { rawSegment ->
        val segment = rawSegment.trim()
        when {
            segment in freeCities -> "[$segment](/map?country=${encodeUriComponent(segment)})"
            segment in knownCities -> "[$segment](/map?city=${encodeUriComponent(segment)})"
            segment in knownCountries -> "[$segment](/map?country=${encodeUriComponent(segment)})"
            else -> segment
        }
    }
}

private fun encodeUriComponent(value: String): String =
    URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20")
