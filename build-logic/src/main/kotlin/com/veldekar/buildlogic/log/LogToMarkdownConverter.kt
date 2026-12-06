package com.veldekar.buildlogic.log

import org.jetbrains.annotations.VisibleForTesting

class LogToMarkdownConverter {
    private val markdownUtil = MarkdownUtil()

    fun convert(
        jsonText: String,
        aiJsonText: String? = null
    ): Map<String, String> {
        val jsonLog = LogJsonReader().parseLogText(jsonText, aiJsonText)
        return convert(jsonLog)
    }

    @VisibleForTesting
    internal fun convert(jsonLog: JsonLog): Map<String, String> {
        val dayFiles = jsonLog.sessions.flatMap { session ->
            session.days.mapIndexed { index, day ->
                val filename = session.dayMarkdownFileName(index)
                val body = markdownUtil.escapeAngleBracketsExceptTags(day.text.trimEnd()) + "\n"
                filename to body
            }
        }.toMap()

        return dayFiles
    }

    /**
     * Converts the entire campaign log and image metadata into a single chronological Markdown chronicle.
     */
    fun convertFullChronicle(jsonText: String, imagesJsonText: String): String {
        val jsonReader = LogJsonReader()
        val jsonLog = jsonReader.parseLogText(jsonText)
        val imagesMetadata = jsonReader.parseImages(imagesJsonText)
        return convertFullChronicle(jsonLog, imagesMetadata)
    }

    @VisibleForTesting
    internal fun convertFullChronicle(
        jsonLog: JsonLog,
        imagesMetadata: List<JsonImage> = emptyList()
    ): String {
        val sortedSessions = jsonLog.sessions.sortedWith(
            compareBy<JsonLog.DndSession> { it.date }
                .thenBy { it.days.firstOrNull()?.date }
        )

        return buildString {
            appendLine("# Full Chronicle")

            sortedSessions.forEachIndexed { sessionIndex, session ->
                if (sessionIndex > 0) {
                    appendLine()
                    appendLine("---")
                }
                appendLine()
                appendLine("*Session Date: ${session.date}*")

                session.days.forEach { day ->
                    appendLine()
                    appendLine("## ${day.date}")
                    day.cardImage?.src?.let { src ->
                        val metadata = findImageMetadata(src, imagesMetadata)
                        val altText = metadata?.description ?: day.date.toString()
                        appendLine()
                        appendLine("![$altText](${formatAssetUrl(src)})")
                        metadata?.ocrText?.let { ocrText ->
                            appendLine()
                            appendLine("> **Transcribed Text:** $ocrText")
                        }
                    }
                    val body = day.text.trimEnd()
                    if (body.isNotEmpty()) {
                        appendLine()
                        appendLine(body)
                    }
                }

                session.images.forEach { media ->
                    appendSessionMediaMarkdown(media, imagesMetadata)
                }
            }
        }
    }

    private fun StringBuilder.appendSessionMediaMarkdown(
        media: JsonLog.DndSession.Image,
        imagesMetadata: List<JsonImage>
    ) {
        val mediaImage = media.image
        val mediaVideo = media.video
        if (mediaImage != null) {
            val metadata = findImageMetadata(mediaImage, imagesMetadata)
            val targetImg = media.linkImage ?: mediaImage
            val altText = metadata?.description.orEmpty()
            appendLine()
            appendLine("![$altText](${formatAssetUrl(targetImg)})")
            metadata?.ocrText?.let { ocrText ->
                appendLine()
                appendLine("> **Transcribed Text:** $ocrText")
            }
        } else if (mediaVideo != null) {
            appendLine()
            appendLine("[Video](${formatAssetUrl(mediaVideo)})")
        }
    }

    private fun findImageMetadata(path: String, imagesMetadata: List<JsonImage>): JsonImage? =
        imagesMetadata.find { it.image == path || path in it.altImages }

    private fun formatAssetUrl(path: String): String =
        if (path.startsWith("http://") || path.startsWith("https://") || path.startsWith("/")) {
            path
        } else {
            "/$path"
        }
}
