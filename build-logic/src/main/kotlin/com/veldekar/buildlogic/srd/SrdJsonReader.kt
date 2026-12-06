package com.veldekar.buildlogic.srd

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import java.io.File

object SrdJsonReader {
    private val srdJson = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        prettyPrint = true
    }

    fun loadSpells(file: File, aiFile: File? = null): List<Spell> {
        val baseSpells = file.inputStream().use {
            srdJson.decodeFromStream<List<Spell>>(it)
        }
        if (aiFile == null || !aiFile.exists()) return baseSpells

        val aiEntries = aiFile.inputStream().use {
            srdJson.decodeFromStream<List<SpellAiEntry>>(it)
        }
        val aiMap = aiEntries.associateBy { it.index }

        return baseSpells.map { spell ->
            val aiEntry = aiMap[spell.index]
            if (aiEntry != null) {
                val useAiImage = spell.image.isNullOrBlank() && !aiEntry.image.isNullOrBlank()
                spell.copy(
                    image = spell.image?.takeIf { it.isNotBlank() } ?: aiEntry.image,
                    isAiImage = useAiImage
                )
            } else {
                spell
            }
        }
    }

    fun loadSrdSpells(file: File): Map<String, SrdSpell> = file.inputStream().use {
        srdJson.decodeFromStream<List<SrdSpell>>(it)
    }.associateBy { it.index }

    fun loadAbilityScores(file: File): Map<String, AbilityScore> = file.inputStream().use {
        srdJson.decodeFromStream<List<AbilityScore>>(it)
    }.associateBy { it.index }
}
