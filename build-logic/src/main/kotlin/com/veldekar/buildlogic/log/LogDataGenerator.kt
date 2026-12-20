package com.veldekar.buildlogic.log

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import com.veldekar.buildlogic.generatedFileSpecBuilder
import com.veldekar.buildlogic.image.ImageDimension
import com.veldekar.buildlogic.image.smallImagePath
import com.veldekar.buildlogic.markdown.MarkdownAstConverter
import kotlinx.datetime.number
import java.io.File

class LogDataGenerator {
    private val markdownUtil = MarkdownUtil()

    private val sessionDataClass = ClassName("com.veldekar.model", "SessionData")
    private val sessionDayDataClass = ClassName("com.veldekar.model", "SessionDayData")
    private val sessionMediaDataClass = ClassName("com.veldekar.model", "SessionMediaData")
    private val sessionImageLinkClass = ClassName("com.veldekar.model", "SessionImageLink")
    private val imageSizeClass = ClassName("com.veldekar.model", "ImageSize")
    private val richBlockClass = ClassName("com.veldekar.model", "RichBlock")
    private val localDateClass = ClassName("kotlinx.datetime", "LocalDate")
    private val listClass = ClassName("kotlin.collections", "List")
    private val arrayClass = ClassName("kotlin", "Array")
    private val listOfMember = MemberName("kotlin.collections", "listOf")
    private val arrayOfMember = MemberName("kotlin", "arrayOf")
    private val arrayOfNullsMember = MemberName("kotlin", "arrayOfNulls")

    private val pageClass = ClassName("com.varabyte.kobweb.core", "Page")
    private val composableClass = ClassName("androidx.compose.runtime", "Composable")
    private val pageContextClass = ClassName("com.varabyte.kobweb.core", "PageContext")
    private val sessionDetailPageMember = MemberName("com.veldekar.components.log", "SessionDetailPage")
    private val richContentDecoderClass = ClassName("com.veldekar.model", "RichContentDecoder")

    fun generate(
        jsonLog: JsonLog,
        imagesMetadata: List<JsonImage>,
        outputDir: File,
        imageDimensions: Map<String, ImageDimension> = emptyMap(),
    ) {
        val sortedSessions = jsonLog.sessions.sortedWith(
            compareBy<JsonLog.DndSession> { session -> session.date }
                .thenBy { session -> session.days.firstOrNull()?.date }
        )

        generateLogDataFileSpec(sortedSessions, imagesMetadata, imageDimensions).writeTo(outputDir)
        generateSessionRoutesFileSpec(sortedSessions).writeTo(outputDir)
    }

    internal fun generateLogDataFileSpec(
        sortedSessions: List<JsonLog.DndSession>,
        imagesMetadata: List<JsonImage>,
        imageDimensions: Map<String, ImageDimension>,
    ): FileSpec {
        validateSessions(sortedSessions, imageDimensions)

        val rawDayBodies = mutableListOf<String>()
        val sessionsBuilder = CodeBlock.builder()
            .add("%M(\n", listOfMember)
            .indent()

        sortedSessions.forEachIndexed { index, session ->
            appendSessionEntry(sessionsBuilder, session, imagesMetadata, imageDimensions, rawDayBodies)
            if (index < sortedSessions.size - 1) {
                sessionsBuilder.add(",")
            }
            sessionsBuilder.add("\n")
        }
        sessionsBuilder.unindent().add(")")

        val rawBodiesBlock = CodeBlock.builder()
            .add("%M(\n", arrayOfMember)
            .indent()
            .apply {
                rawDayBodies.forEachIndexed { idx, bodyJson ->
                    add("%S", bodyJson)
                    if (idx < rawDayBodies.size - 1) add(",")
                    add("\n")
                }
            }
            .unindent()
            .add(")")
            .build()

        val sessionsProp = PropertySpec.builder("sessions", listClass.parameterizedBy(sessionDataClass))
            .initializer(sessionsBuilder.build())
            .build()

        val rawBodiesType = arrayClass.parameterizedBy(ClassName("kotlin", "String"))
        val rawBodiesProp = PropertySpec.builder("rawDayBodies", rawBodiesType, KModifier.PRIVATE)
            .initializer(rawBodiesBlock)
            .build()

        val decodedCacheType = arrayClass.parameterizedBy(
            listClass.parameterizedBy(richBlockClass).copy(nullable = true)
        )
        val decodedCacheProp = PropertySpec.builder("decodedDayBodies", decodedCacheType, KModifier.PRIVATE)
            .initializer("%M(rawDayBodies.size)", arrayOfNullsMember)
            .build()

        val dayBlocksFun = FunSpec.builder("dayBlocks")
            .addParameter("dayIndex", Int::class)
            .returns(listClass.parameterizedBy(richBlockClass))
            .addCode(
                CodeBlock.builder()
                    .addStatement("val cached = decodedDayBodies[dayIndex]")
                    .addStatement("if (cached != null) return cached")
                    .addStatement("val decoded = %T.decodeBlocks(rawDayBodies[dayIndex])", richContentDecoderClass)
                    .addStatement("decodedDayBodies[dayIndex] = decoded")
                    .addStatement("return decoded")
                    .build()
            )
            .build()

        return generatedFileSpecBuilder(
            packageName = "com.veldekar.data",
            fileName = "LogData",
            fileComment = "Generated by LogDataGenerator. Do not edit manually.",
        )
            .addType(
                TypeSpec.objectBuilder("LogData")
                    .addProperty(sessionsProp)
                    .addProperty(rawBodiesProp)
                    .addProperty(decodedCacheProp)
                    .addFunction(dayBlocksFun)
                    .build()
            )
            .build()
    }

    private fun validateSessions(
        sessions: List<JsonLog.DndSession>,
        imageDimensions: Map<String, ImageDimension>,
    ) {
        val missingMetadata = sessions.mapNotNull { session ->
            val missingFields = buildList {
                if (session.ogTitle.isNullOrBlank()) add("ogTitle/title")
                if (session.ogDescription.isNullOrBlank()) add("ogDescription/description")
                if (session.ogImage.isNullOrBlank()) add("ogImage/image")
            }
            if (missingFields.isEmpty()) {
                null
            } else {
                "  - ${session.date}: missing ${missingFields.joinToString(", ")}"
            }
        }
        check(missingMetadata.isEmpty()) {
            "Every session must provide non-blank title, description, and image across log.json and log-ai.json:\n" +
                missingMetadata.joinToString("\n")
        }

        if (imageDimensions.isNotEmpty()) {
            val dimensionErrors = sessions.flatMap { session ->
                val ogImage = requireNotNull(session.ogImage)
                val ogDim = resolveDimension(ogImage, imageDimensions)
                val cardImagePath = smallImagePath(ogImage)
                val cardDim = resolveDimension(cardImagePath, imageDimensions)
                buildList {
                    if (ogDim == null) {
                        add(
                            "  - ${session.date}: $ogImage missing measured dimensions " +
                                "(expected ${STANDARD_OG_WIDTH}x$STANDARD_OG_HEIGHT)"
                        )
                    } else if (ogDim.width != STANDARD_OG_WIDTH || ogDim.height != STANDARD_OG_HEIGHT) {
                        add(
                            "  - ${session.date}: $ogImage is ${ogDim.width}x${ogDim.height} " +
                                "(expected ${STANDARD_OG_WIDTH}x$STANDARD_OG_HEIGHT)"
                        )
                    }
                    if (cardDim != null && (cardDim.width != STANDARD_CARD_WIDTH || cardDim.height != STANDARD_CARD_HEIGHT)) {
                        add(
                            "  - ${session.date}: $cardImagePath is ${cardDim.width}x${cardDim.height} " +
                                "(expected ${STANDARD_CARD_WIDTH}x$STANDARD_CARD_HEIGHT)"
                        )
                    }
                }
            }
            check(dimensionErrors.isEmpty()) {
                "Every session ogImage must be ${STANDARD_OG_WIDTH}x$STANDARD_OG_HEIGHT " +
                    "(and its thumbnail ${STANDARD_CARD_WIDTH}x$STANDARD_CARD_HEIGHT):\n" +
                    dimensionErrors.joinToString("\n")
            }
        }
    }

    private fun appendSessionEntry(
        builder: CodeBlock.Builder,
        session: JsonLog.DndSession,
        imagesMetadata: List<JsonImage>,
        imageDimensions: Map<String, ImageDimension>,
        rawDayBodies: MutableList<String>,
    ) {
        val title = requireNotNull(session.ogTitle)
        val description = requireNotNull(session.ogDescription)
        val ogImage = requireNotNull(session.ogImage)
        val ogImageMetadata = findImageMetadata(ogImage, imagesMetadata)
        val customOgImageAlt = ogImageMetadata?.description

        builder.add("%T(\n", sessionDataClass)
        builder.indent()
        builder.add(
            "date = %T(%L, %L, %L),\n",
            localDateClass,
            session.date.year,
            session.date.month.number,
            session.date.day,
        )
        builder.add("title = %S,\n", title)
        builder.add("description = %S,\n", description)
        builder.add("ogImage = %S,\n", ogImage)
        if (session.days.isNotEmpty()) {
            appendDays(builder, session.days, imageDimensions, rawDayBodies)
        }
        if (session.isAiImage) {
            builder.add("isAiImage = true,\n")
        }
        if (session.isAiText) {
            builder.add("isAiText = true,\n")
        }
        session.aiHint?.let { aiHint ->
            builder.add("aiHint = %S,\n", aiHint)
        }
        if (customOgImageAlt != null) {
            builder.add("customOgImageAlt = %S,\n", customOgImageAlt)
        }
        if (session.images.isNotEmpty()) {
            appendMedia(builder, session.images, imagesMetadata, imageDimensions)
        }
        if (session.additionalImages.isNotEmpty()) {
            builder.add("additionalImages = %M(\n", listOfMember)
            builder.indent()
            session.additionalImages.forEachIndexed { imgIdx, labeledImage ->
                builder.add(
                    "%T(label = %S, url = %S)",
                    sessionImageLinkClass,
                    labeledImage.label,
                    labeledImage.image,
                )
                if (imgIdx < session.additionalImages.size - 1) builder.add(",")
                builder.add("\n")
            }
            builder.unindent()
            builder.add("),\n")
        }

        builder.unindent()
        builder.add(")")
    }

    private fun appendDays(
        builder: CodeBlock.Builder,
        days: List<JsonLog.DndSession.Day>,
        imageDimensions: Map<String, ImageDimension>,
        rawDayBodies: MutableList<String>,
    ) {
        builder.add("days = %M(\n", listOfMember)
        builder.indent()
        days.forEachIndexed { dayIdx, day ->
            val bodyIndex = rawDayBodies.size
            val escapedMarkdown = markdownUtil.escapeAngleBracketsExceptTags(day.text.trimEnd())
            rawDayBodies += MarkdownAstConverter.convertToJson(escapedMarkdown)

            val cardSrc = day.cardImage?.src
            val cardDim = cardSrc?.let { src -> resolveDimension(src, imageDimensions) }
            builder.add("%T(\n", sessionDayDataClass)
            builder.indent()
            builder.add("dateLabel = %S,\n", day.date.toString())
            builder.add("dayIndex = %L,\n", bodyIndex)
            if (cardSrc != null) {
                builder.add("cardImageSrc = %S,\n", cardSrc)
                if (cardDim != null) {
                    builder.add("cardImageSize = %T(%L, %L),\n", imageSizeClass, cardDim.width, cardDim.height)
                }
            }
            builder.unindent()
            builder.add(")")
            if (dayIdx < days.size - 1) builder.add(",")
            builder.add("\n")
        }
        builder.unindent()
        builder.add("),\n")
    }

    private fun appendMedia(
        builder: CodeBlock.Builder,
        images: List<JsonLog.DndSession.Image>,
        imagesMetadata: List<JsonImage>,
        imageDimensions: Map<String, ImageDimension>,
    ) {
        builder.add("media = %M(\n", listOfMember)
        builder.indent()
        images.forEachIndexed { idx, media ->
            val metadata = media.image?.let { img -> findImageMetadata(img, imagesMetadata) }
            val dimensions = media.image?.let { img -> resolveDimension(img, imageDimensions) }
            builder.add("%T(\n", sessionMediaDataClass)
            builder.indent()
            media.image?.let { builder.add("image = %S,\n", it) }
            media.linkImage?.let { builder.add("linkImage = %S,\n", it) }
            dimensions?.let { dim ->
                builder.add("size = %T(%L, %L),\n", imageSizeClass, dim.width, dim.height)
            }
            metadata?.description?.let { builder.add("description = %S,\n", it) }
            if (metadata?.invertForDarkMode == true) {
                builder.add("invertForDarkMode = true,\n")
            }
            metadata?.ocrText?.let { builder.add("ocrText = %S,\n", it) }
            media.video?.let { builder.add("video = %S,\n", it) }
            builder.unindent()
            builder.add(")")
            if (idx < images.size - 1) builder.add(",")
            builder.add("\n")
        }
        builder.unindent()
        builder.add("),\n")
    }

    internal fun generateSessionRoutesFileSpec(sortedSessions: List<JsonLog.DndSession>): FileSpec {
        val fileBuilder = generatedFileSpecBuilder(
            packageName = "com.veldekar.pages.log",
            fileName = "SessionRoutes",
            fileComment = "Generated by LogDataGenerator. Do not edit manually.",
        )

        sortedSessions.forEachIndexed { index, session ->
            val funcName = session.route().replaceFirstChar { ch -> ch.uppercase() }
            val func = FunSpec.builder(funcName)
                .addAnnotation(
                    AnnotationSpec.builder(pageClass)
                        .addMember("routeOverride = %S", session.routePath())
                        .build()
                )
                .addAnnotation(composableClass)
                .addParameter("ctx", pageContextClass)
                .addStatement("%M(ctx, %L)", sessionDetailPageMember, index)
                .build()
            fileBuilder.addFunction(func)
        }

        return fileBuilder.build()
    }

    private fun findImageMetadata(path: String, imagesMetadata: List<JsonImage>): JsonImage? =
        imagesMetadata.find { meta -> meta.image == path || path in meta.altImages }

    private fun resolveDimension(path: String, imageDimensions: Map<String, ImageDimension>): ImageDimension? =
        imageDimensions[path] ?: imageDimensions["site/src/jsMain/resources/public/$path"]

    companion object {
        private const val STANDARD_OG_WIDTH = 1200
        private const val STANDARD_OG_HEIGHT = 630
        private const val STANDARD_CARD_WIDTH = 520
        private const val STANDARD_CARD_HEIGHT = 273
    }
}
