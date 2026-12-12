package com.veldekar.buildlogic.log

import kotlinx.serialization.json.Json
import org.intellij.lang.annotations.Language

class LogJsonReader(
    private val json: Json = Json
) {
    fun parseLogText(@Language("JSON") text: String, @Language("JSON") aiText: String? = null): JsonLog {
        val baseLog: JsonLog = json.decodeFromString(text)
        if (aiText.isNullOrBlank()) return baseLog

        val aiEntries: List<JsonLogAiEntry> = json.decodeFromString(aiText)
        val aiMap = aiEntries.associateBy { it.date }

        val mergedSessions = baseLog.sessions.map { session ->
            val aiEntry = aiMap[session.date]
            if (aiEntry != null) {
                session.copy(
                    ogTitle = session.ogTitle ?: aiEntry.title,
                    ogDescription = session.ogDescription ?: aiEntry.description,
                    ogImage = session.ogImage ?: aiEntry.image,
                    isAiText = (session.ogTitle.isNullOrBlank() && !aiEntry.title.isNullOrBlank()) ||
                        (session.ogDescription.isNullOrBlank() && !aiEntry.description.isNullOrBlank()),
                    isAiImage = session.ogImage.isNullOrBlank() && !aiEntry.image.isNullOrBlank(),
                    aiHint = session.aiHint ?: aiEntry.aiHint
                )
            } else {
                session
            }
        }
        return JsonLog(mergedSessions)
    }

    fun parseBookmarks(@Language("JSON") text: String): List<JsonBookmarkCategory> {
        return json.decodeFromString(text)
    }

    fun parseImages(@Language("JSON") text: String): List<JsonImage> {
        return json.decodeFromString(text)
    }
}
