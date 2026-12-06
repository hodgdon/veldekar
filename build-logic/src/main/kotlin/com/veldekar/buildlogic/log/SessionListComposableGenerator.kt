package com.veldekar.buildlogic.log

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.veldekar.buildlogic.image.ImageDimension
import com.veldekar.buildlogic.image.smallImagePath
import kotlinx.datetime.number
import java.io.File

class SessionListComposableGenerator {
    private val sessionListDataType = ClassName("com.veldekar.components.log", "SessionListData")
    private val sessionImageLinkType = ClassName("com.veldekar.components.log", "SessionImageLink")
    private val localDateClass = ClassName("kotlinx.datetime", "LocalDate")
    private val listOfMember = MemberName("kotlin.collections", "listOf")

    fun generate(
        jsonLog: JsonLog,
        imagesMetadata: List<JsonImage>,
        outputDir: File,
        imageDimensions: Map<String, ImageDimension> = emptyMap()
    ) {
        val fileSpec = generateFileSpec(jsonLog, imagesMetadata, imageDimensions)
        fileSpec.writeTo(outputDir)
    }

    private fun generateFileSpec(
        jsonLog: JsonLog,
        imagesMetadata: List<JsonImage>,
        imageDimensions: Map<String, ImageDimension>
    ): FileSpec {
        val sortedSessions = jsonLog.sessions.sortedWith(
            compareBy<JsonLog.DndSession> { it.date }
                .thenBy { it.days.firstOrNull()?.date }
        )

        val sessionsListBuilder = CodeBlock.builder()
            .add("%M(\n", listOfMember)
            .indent()

        sortedSessions.forEachIndexed { index, session ->
            val ogImageMetadata = session.ogImage?.let { img ->
                imagesMetadata.find { it.image == img || img in it.altImages }
            }
            val description = session.ogDescription ?: ogImageMetadata?.description ?: ""
            val hasContent = !session.ogTitle.isNullOrEmpty() || description.isNotEmpty()
            val type = if (hasContent) sessionListDataType.nestedClass("Full") else sessionListDataType.nestedClass("Simple")

            sessionsListBuilder.add("%T(\n", type)
            sessionsListBuilder.indent()
            sessionsListBuilder.add("path = %S,\n", session.routePath())

            if (hasContent) {
                val cardImageUrl = session.ogImage?.let(::smallImagePath) ?: ""
                sessionsListBuilder.add("title = %S,\n", session.ogTitle ?: "")
                sessionsListBuilder.add("description = %S,\n", description)
                sessionsListBuilder.add("imageUrl = %S,\n", cardImageUrl)
                if (!session.ogImage.isNullOrEmpty()) {
                    sessionsListBuilder.add("fullImageUrl = %S,\n", session.ogImage)
                }
                if (session.additionalImages.isNotEmpty()) {
                    sessionsListBuilder.add("additionalImages = %M(\n", listOfMember)
                    sessionsListBuilder.indent()
                    session.additionalImages.forEachIndexed { imgIdx, labeledImage ->
                        sessionsListBuilder.add(
                            "%T(label = %S, url = %S)",
                            sessionImageLinkType,
                            labeledImage.label,
                            labeledImage.image
                        )
                        if (imgIdx < session.additionalImages.size - 1) {
                            sessionsListBuilder.add(",")
                        }
                        sessionsListBuilder.add("\n")
                    }
                    sessionsListBuilder.unindent()
                    sessionsListBuilder.add("),\n")
                }
                sessionsListBuilder.add("isAiText = %L,\n", session.isAiText)
                sessionsListBuilder.add("isAiImage = %L,\n", session.isAiImage)

                if (session.aiHint != null) {
                    sessionsListBuilder.add("aiHint = %S,\n", session.aiHint)
                }

                if (cardImageUrl.isNotEmpty()) {
                    val originalOgImage = session.ogImage ?: ""
                    val dimensions = imageDimensions[cardImageUrl]
                        ?: imageDimensions["site/src/jsMain/resources/public/$cardImageUrl"]
                        ?: imageDimensions[originalOgImage]
                        ?: imageDimensions["site/src/jsMain/resources/public/$originalOgImage"]
                    dimensions?.let {
                        sessionsListBuilder.add("imageWidth = %L,\n", it.width)
                        sessionsListBuilder.add("imageHeight = %L,\n", it.height)
                    }
                }
            }

            sessionsListBuilder.add(
                "date = %T(%L, %L, %L),\n",
                localDateClass,
                session.date.year,
                session.date.month.number,
                session.date.day
            )

            val veldekarDates = session.days.map { it.date.toAnchorId() }.distinct()
            sessionsListBuilder.add("veldekarDates = %M(", listOfMember)
            veldekarDates.forEachIndexed { i, d ->
                sessionsListBuilder.add("%S", d)
                if (i < veldekarDates.size - 1) sessionsListBuilder.add(", ")
            }
            sessionsListBuilder.add("),\n")

            sessionsListBuilder.unindent()
            sessionsListBuilder.add(")")

            if (index < sortedSessions.size - 1) {
                sessionsListBuilder.add(",")
            }
            sessionsListBuilder.add("\n")
        }

        sessionsListBuilder.unindent()
        sessionsListBuilder.add(")")

        val listType = ClassName("kotlin.collections", "List").parameterizedBy(sessionListDataType)

        val sessionsProperty = PropertySpec.builder("sessions", listType)
            .addKdoc(
                """
                    List of all session data, sorted in chronological order (oldest first).
                    Use .reversed() to get newest first.
                """.trimIndent()
            )
            .initializer(sessionsListBuilder.build())
            .build()

        return FileSpec.builder("com.veldekar.components.log", "SessionListDataGenerated").indent("    ")
            .addProperty(sessionsProperty)
            .build()
    }
}
