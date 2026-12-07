package com.veldekar.buildlogic.log

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.buildCodeBlock
import com.veldekar.buildlogic.image.ImageDimension
import kotlinx.datetime.number
import java.io.File

class SessionPageComposableGenerator {
    private val pageClass = ClassName("com.varabyte.kobweb.core", "Page")
    private val composableClass = ClassName("androidx.compose.runtime", "Composable")
    private val pageContextClass = ClassName("com.varabyte.kobweb.core", "PageContext")
    private val localDateClass = ClassName("kotlinx.datetime", "LocalDate")
    private val pageLayoutMember = MemberName("com.veldekar.components.layouts", "PageLayout")
    private val pageLayoutDataClass = ClassName("com.veldekar.components.layouts", "PageLayoutData")
    private val sessionPageLayoutMember = MemberName("com.veldekar.components.layouts", "SessionPageLayout")
    private val allSessionsContentMember = MemberName("com.veldekar.components.layouts", "AllSessionsContent")
    private val localizedSessionDateMember = MemberName("com.veldekar.components.widgets", "LocalizedSessionDate")
    private val sessionDayHeaderMember = MemberName("com.veldekar.components.widgets", "SessionDayHeader")
    private val sessionMediaItemMember = MemberName("com.veldekar.components.widgets", "SessionMediaItem")

    fun generate(
        jsonLog: JsonLog,
        imagesMetadata: List<JsonImage>,
        outputDir: File,
        imageDimensions: Map<String, ImageDimension> = emptyMap()
    ) {
        jsonLog.sessions.forEach { session ->
            val fileSpec = generateSessionFileSpec(session, imagesMetadata, imageDimensions)
            fileSpec.writeTo(outputDir)
        }
        val allFileSpec = generateAllSessionsFileSpec(jsonLog, imagesMetadata, imageDimensions)
        allFileSpec.writeTo(outputDir)
    }

    private fun generateSessionFileSpec(
        session: JsonLog.DndSession,
        imagesMetadata: List<JsonImage>,
        imageDimensions: Map<String, ImageDimension>
    ): FileSpec {
        val fileName = session.markdownFileName().removeSuffix(".md").replaceFirstChar { it.uppercase() }
        val packageName = "com.veldekar.pages.log"

        val func = FunSpec.builder(fileName)
            .addAnnotation(
                AnnotationSpec.builder(pageClass)
                    .addMember("routeOverride = %S", session.routePath())
                    .build()
            )
            .addAnnotation(composableClass)
            .addParameter("ctx", pageContextClass)
            .addCode(
                buildCodeBlock {
                    val title = session.ogTitle ?: session.date.toString()

                    add("%M(\n", sessionPageLayoutMember)
                    indent()
                    add("ctx = ctx,\n")
                    add("title = %S,\n", title)
                    add("ogTitle = %S,\n", title)
                    add(
                        "date = %T(%L, %L, %L),\n",
                        localDateClass,
                        session.date.year,
                        session.date.month.number,
                        session.date.day
                    )

                    session.aiHint?.let { add("aiHint = %S,\n", it) }
                    session.ogDescription?.let { add("ogDescription = %S,\n", it) }
                    session.ogImage?.let { ogImage ->
                        add("ogImage = %S,\n", ogImage)
                        val dimensions = imageDimensions[ogImage]
                            ?: imageDimensions["site/src/jsMain/resources/public/$ogImage"]
                        dimensions?.let {
                            add("ogImageWidth = %L,\n", it.width)
                            add("ogImageHeight = %L,\n", it.height)
                        }
                        val metadata = imagesMetadata.find { it.image == ogImage || ogImage in it.altImages }
                        val ogImageAlt = metadata?.description ?: "Illustration for Veldekar session: $title"
                        add("ogImageAlt = %S,\n", ogImageAlt)
                    }
                    unindent()
                    add(") {\n")
                    indent()
                    addSessionBody(session, imagesMetadata, imageDimensions)
                    unindent()
                    add("}\n")
                }
            )
            .build()

        return FileSpec.builder(packageName, fileName).indent("    ")
            .addFunction(func)
            .build()
    }

    private fun generateAllSessionsFileSpec(
        jsonLog: JsonLog,
        imagesMetadata: List<JsonImage>,
        imageDimensions: Map<String, ImageDimension>
    ): FileSpec {
        val fileName = "Log"
        val packageName = "com.veldekar.pages"
        val sortedSessions = jsonLog.sessions.sortedWith(
            compareBy<JsonLog.DndSession> { it.date }
                .thenBy { it.days.firstOrNull()?.date }
        )

        val func = FunSpec.builder(fileName)
            .addAnnotation(pageClass)
            .addAnnotation(composableClass)
            .addParameter("ctx", pageContextClass)
            .addCode(
                buildCodeBlock {
                    val pageData = CodeBlock.of(
                        "%T(title = %S, ogTitle = %S, ogDescription = %S, ogImage = %S, ogImageWidth = %L, ogImageHeight = %L, ogImageAlt = %S)",
                        pageLayoutDataClass,
                        "Full Chronicle",
                        "Veldekar - Full Chronicle",
                        "Complete chronological log of all D&D campaign sessions in the world of Veldekar.",
                        "ai/log-preview.webp",
                        1200,
                        630,
                        "A campaign chronicle book open on a tavern table with Tuesday Sunblossom counting coins"
                    )
                    add("%M(ctx, %L) {\n", pageLayoutMember, pageData)
                    indent()
                    add("%M(%S) {\n", allSessionsContentMember, "Full Chronicle")
                    indent()
                    sortedSessions.forEachIndexed { index, session ->
                        addSessionBody(session, imagesMetadata, imageDimensions, includeDate = true)
                        if (index < sortedSessions.size - 1) {
                            add("org.jetbrains.compose.web.dom.Hr()\n")
                        }
                    }
                    unindent()
                    add("}\n")
                    unindent()
                    add("}\n")
                }
            )
            .build()

        return FileSpec.builder(packageName, fileName).indent("    ")
            .addFunction(func)
            .build()
    }

    private fun CodeBlock.Builder.addSessionBody(
        session: JsonLog.DndSession,
        imagesMetadata: List<JsonImage>,
        imageDimensions: Map<String, ImageDimension>,
        includeDate: Boolean = false
    ) {
        if (includeDate) {
            add(
                "%M(%T(%L, %L, %L))\n",
                localizedSessionDateMember,
                localDateClass,
                session.date.year,
                session.date.month.number,
                session.date.day
            )
        }

        session.days.forEachIndexed { index, day ->
            val cardSrc = day.cardImage?.src
            val dimensions = cardSrc?.let { src ->
                imageDimensions[src] ?: imageDimensions["site/src/jsMain/resources/public/$src"]
            }

            if (cardSrc != null && dimensions != null) {
                add(
                    "%M(dayId = %S, dateString = %S, cardImageSrc = %S, width = %L, height = %L)\n",
                    sessionDayHeaderMember,
                    day.date.toAnchorId(),
                    day.date.toString(),
                    cardSrc,
                    dimensions.width,
                    dimensions.height
                )
            } else if (cardSrc != null) {
                add(
                    "%M(dayId = %S, dateString = %S, cardImageSrc = %S)\n",
                    sessionDayHeaderMember,
                    day.date.toAnchorId(),
                    day.date.toString(),
                    cardSrc
                )
            } else {
                add(
                    "%M(dayId = %S, dateString = %S)\n",
                    sessionDayHeaderMember,
                    day.date.toAnchorId(),
                    day.date.toString()
                )
            }

            val dayComponent = MemberName("com.veldekar.components.logs", session.dayMarkdownComponentName(index))
            add("%M()\n", dayComponent)
        }

        session.images.forEach { media ->
            val metadata = media.image?.let { img ->
                imagesMetadata.find { it.image == img || img in it.altImages }
            }
            add("%M(\n", sessionMediaItemMember)
            indent()
            media.image?.let { add("image = %S,\n", it) }
            media.linkImage?.let { add("linkImage = %S,\n", it) }
            media.video?.let { add("video = %S,\n", it) }
            if (metadata?.invertForDarkMode == true) {
                add("invertForDarkMode = true,\n")
            }
            metadata?.ocrText?.let { add("ocrText = %S,\n", it) }
            metadata?.description?.let { add("description = %S,\n", it) }

            media.image?.let { ogImage ->
                val dimensions = imageDimensions[ogImage]
                    ?: imageDimensions["site/src/jsMain/resources/public/$ogImage"]
                dimensions?.let { dim ->
                    add("width = %L,\n", dim.width)
                    add("height = %L,\n", dim.height)
                }
            }
            unindent()
            add(")\n")
        }
    }
}
