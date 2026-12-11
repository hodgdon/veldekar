package com.veldekar.buildlogic.srd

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
import com.veldekar.buildlogic.image.ImageDimension
import com.veldekar.buildlogic.image.smallImagePath
import com.veldekar.buildlogic.markdown.MarkdownAstConverter
import java.io.File

internal data class SpellRenderContext(
    val abilityScoresMap: Map<String, AbilityScore>,
    val imageDimensions: Map<String, ImageDimension>,
)

internal data class ComputedSpellMetadata(
    val subtitle: String,
    val damageBase: String?,
    val damageScaling: List<Pair<String, String>>,
    val damageLabel: String,
    val savingThrow: String?,
    val aoe: String?,
)

object SrdDataGenerator {
    private val spellDataClass = ClassName("com.veldekar.model", "SpellData")
    private val spellComponentClass = ClassName("com.veldekar.model", "SpellComponent")
    private val spellScalingEntryClass = ClassName("com.veldekar.model", "SpellScalingEntry")
    private val richBlockClass = ClassName("com.veldekar.model", "RichBlock")
    private val richContentDecoderClass = ClassName("com.veldekar.model", "RichContentDecoder")
    private val listClass = ClassName("kotlin.collections", "List")
    private val arrayClass = ClassName("kotlin", "Array")
    private val listOfMember = MemberName("kotlin.collections", "listOf")
    private val arrayOfMember = MemberName("kotlin", "arrayOf")
    private val arrayOfNullsMember = MemberName("kotlin", "arrayOfNulls")

    private val pageClass = ClassName("com.varabyte.kobweb.core", "Page")
    private val composableClass = ClassName("androidx.compose.runtime", "Composable")
    private val pageContextClass = ClassName("com.varabyte.kobweb.core", "PageContext")
    private val spellDetailPageMember = MemberName("com.veldekar.pages", "SpellDetailPage")

    fun generate(
        spells: List<Spell>,
        srdSpellsMap: Map<String, SrdSpell>,
        abilityScoresMap: Map<String, AbilityScore>,
        outputDir: File,
        imageDimensions: Map<String, ImageDimension> = emptyMap(),
    ) {
        val validEntries = spells.mapNotNull { spell ->
            val srdSpell = srdSpellsMap[spell.index] ?: return@mapNotNull null
            spell to srdSpell
        }
        createSpellRepositoryFileSpec(validEntries, abilityScoresMap, imageDimensions)
            .writeTo(outputDir)
        createSpellRoutesFileSpec(validEntries).writeTo(outputDir)
    }

    internal fun createSpellRepositoryFileSpec(
        entries: List<Pair<Spell, SrdSpell>>,
        abilityScoresMap: Map<String, AbilityScore>,
        imageDimensions: Map<String, ImageDimension> = emptyMap(),
    ): FileSpec {
        val context = SpellRenderContext(abilityScoresMap, imageDimensions)
        val rawDescriptions = mutableListOf<String>()
        val spellsBuilder = CodeBlock.builder()
            .add("%M(\n", listOfMember)
            .indent()

        entries.forEachIndexed { ordinal, (spell, srdSpell) ->
            val markdown = SrdMarkdownGenerator.generateSpellMarkdown(srdSpell)
            rawDescriptions += MarkdownAstConverter.convertToJson(markdown)
            appendSpellEntry(
                builder = spellsBuilder,
                spell = spell,
                srdSpell = srdSpell,
                ordinal = ordinal,
                context = context,
            )
            if (ordinal < entries.size - 1) spellsBuilder.add(",")
            spellsBuilder.add("\n")
        }
        spellsBuilder.unindent().add(")")

        val rawDescriptionsBlock = CodeBlock.builder()
            .add("%M(\n", arrayOfMember)
            .indent()
            .apply {
                rawDescriptions.forEachIndexed { idx, descJson ->
                    add("%S", descJson)
                    if (idx < rawDescriptions.size - 1) add(",")
                    add("\n")
                }
            }
            .unindent()
            .add(")")
            .build()

        val spellsProp = PropertySpec.builder("spells", listClass.parameterizedBy(spellDataClass))
            .initializer(spellsBuilder.build())
            .build()

        val rawDescType = arrayClass.parameterizedBy(ClassName("kotlin", "String"))
        val rawDescProp = PropertySpec.builder("rawDescriptions", rawDescType, KModifier.PRIVATE)
            .initializer(rawDescriptionsBlock)
            .build()

        val decodedCacheType = arrayClass.parameterizedBy(
            listClass.parameterizedBy(richBlockClass).copy(nullable = true)
        )
        val decodedCacheProp = PropertySpec.builder("decodedDescriptions", decodedCacheType, KModifier.PRIVATE)
            .initializer("%M(rawDescriptions.size)", arrayOfNullsMember)
            .build()

        val descBlocksFun = FunSpec.builder("descriptionBlocks")
            .addParameter("spellOrdinal", Int::class)
            .returns(listClass.parameterizedBy(richBlockClass))
            .addCode(
                CodeBlock.builder()
                    .addStatement("val cached = decodedDescriptions[spellOrdinal]")
                    .addStatement("if (cached != null) return cached")
                    .addStatement("val decoded = %T.decodeBlocks(rawDescriptions[spellOrdinal])", richContentDecoderClass)
                    .addStatement("decodedDescriptions[spellOrdinal] = decoded")
                    .addStatement("return decoded")
                    .build()
            )
            .build()

        return FileSpec.builder("com.veldekar.data", "SpellRepository")
            .indent("    ")
            .addFileComment("Generated by SrdDataGenerator. Do not edit manually.")
            .addType(
                TypeSpec.objectBuilder("SpellRepository")
                    .addProperty(spellsProp)
                    .addProperty(rawDescProp)
                    .addProperty(decodedCacheProp)
                    .addFunction(descBlocksFun)
                    .build()
            )
            .build()
    }

    internal fun createSpellRoutesFileSpec(entries: List<Pair<Spell, SrdSpell>>): FileSpec {
        val fileBuilder = FileSpec.builder("com.veldekar.pages.spells", "SpellRoutes")
            .indent("    ")
            .addFileComment("Generated by SrdDataGenerator. Do not edit manually.")

        entries.forEachIndexed { ordinal, (_, srdSpell) ->
            val funcName = "${srdSpell.index.toCamelCase()}Page"
            val func = FunSpec.builder(funcName)
                .addAnnotation(
                    AnnotationSpec.builder(pageClass)
                        .addMember("routeOverride = %S", "/spell-${srdSpell.index}")
                        .build()
                )
                .addAnnotation(composableClass)
                .addParameter("ctx", pageContextClass)
                .addStatement("%M(ctx, %L)", spellDetailPageMember, ordinal)
                .build()
            fileBuilder.addFunction(func)
        }

        return fileBuilder.build()
    }

    private fun appendSpellEntry(
        builder: CodeBlock.Builder,
        spell: Spell,
        srdSpell: SrdSpell,
        ordinal: Int,
        context: SpellRenderContext,
    ) {
        val meta = computeMetadata(srdSpell, context.abilityScoresMap)
        val displayImage = spell.image?.let(::smallImagePath)
        val dimensions = if (spell.image != null && displayImage != null) {
            resolveDimension(displayImage, context.imageDimensions)
                ?: resolveDimension(spell.image, context.imageDimensions)
                ?: error("Image dimensions not found for ${spell.image}. Ensure the image exists in the directories configured for srd.")
        } else {
            null
        }
        val socialImage = spell.ogImage ?: spell.image
        val ogDimensions = if (socialImage != null) {
            resolveDimension(socialImage, context.imageDimensions)
                ?: error("Image dimensions not found for $socialImage. Ensure the image exists in the directories configured for srd.")
        } else {
            null
        }

        builder.add("%T(\n", spellDataClass)
        builder.indent()
        builder.add("index = %S,\n", srdSpell.index)
        builder.add("name = %S,\n", srdSpell.name)
        builder.add("subtitle = %S,\n", meta.subtitle)
        builder.add("veldekar = %S,\n", spell.veldekar)
        builder.add("spellOrdinal = %L,\n", ordinal)
        if (!displayImage.isNullOrEmpty()) {
            builder.add("image = %S,\n", displayImage)
        }
        if (!spell.image.isNullOrEmpty()) {
            builder.add("fullImage = %S,\n", spell.image)
        }
        dimensions?.let { dim ->
            builder.add("imageWidth = %L,\n", dim.width)
            builder.add("imageHeight = %L,\n", dim.height)
        }
        socialImage?.let { img ->
            builder.add("ogImage = %S,\n", img)
            ogDimensions?.let { dim ->
                builder.add("ogImageWidth = %L,\n", dim.width)
                builder.add("ogImageHeight = %L,\n", dim.height)
            }
        }
        if (spell.isAiImage) {
            builder.add("isAiImage = true,\n")
        }
        builder.add("castingTime = %S,\n", srdSpell.castingTime)
        builder.add("range = %S,\n", srdSpell.range)
        builder.add("components = %M(", listOfMember)
        srdSpell.components.forEachIndexed { idx, comp ->
            if (idx > 0) builder.add(", ")
            builder.add("%T.%L", spellComponentClass, comp.name)
        }
        builder.add("),\n")
        srdSpell.material?.let { material ->
            builder.add("material = %S,\n", material)
        }
        builder.add("duration = %S,\n", srdSpell.duration)
        meta.damageBase?.let { base ->
            builder.add("damageBase = %S,\n", base)
        }
        if (meta.damageScaling.isNotEmpty()) {
            builder.add("damageScaling = %M(", listOfMember)
            meta.damageScaling.forEachIndexed { idx, (level, dice) ->
                if (idx > 0) builder.add(", ")
                builder.add("%T(%S, %S)", spellScalingEntryClass, level, dice)
            }
            builder.add("),\n")
        }
        meta.savingThrow?.let { dc ->
            builder.add("savingThrow = %S,\n", dc)
        }
        meta.aoe?.let { aoe ->
            builder.add("aoe = %S,\n", aoe)
        }
        if (srdSpell.concentration) {
            builder.add("concentration = true,\n")
        }
        if (meta.damageLabel != "Damage") {
            builder.add("damageLabel = %S,\n", meta.damageLabel)
        }
        builder.unindent()
        builder.add(")")
    }

    internal fun computeMetadata(srdSpell: SrdSpell, abilityScoresMap: Map<String, AbilityScore>): ComputedSpellMetadata {
        val ordinalLevel = when (srdSpell.level) {
            0 -> "cantrip"
            1 -> "1st-level"
            2 -> "2nd-level"
            3 -> "3rd-level"
            else -> "${srdSpell.level}th-level"
        }
        val schoolName = srdSpell.school?.name.orEmpty()
        val subtitle = if (srdSpell.level == 0) "$schoolName cantrip" else "$ordinalLevel $schoolName"

        val damageEntries = srdSpell.damage.orEmpty()
        val (damageBase, damageScaling) = computeDamageOrHealing(damageEntries, srdSpell.healAtSlotLevel)
        val damageLabel = if (damageEntries.isEmpty() && srdSpell.healAtSlotLevel != null) "Healing" else "Damage"

        val savingThrowType = srdSpell.dc?.dcType?.let { type ->
            abilityScoresMap[type.index]?.name ?: type.name
        }
        val dcSuccessRaw = srdSpell.dc?.dcSuccess?.name?.lowercase().orEmpty()
        val dcSuccess = dcSuccessRaw.replaceFirstChar { ch -> ch.uppercase() }
        val savingThrow = savingThrowType?.let { typeName ->
            if (dcSuccess.isNotEmpty()) "$typeName ($dcSuccess)" else typeName
        }

        val aoeType = srdSpell.areaOfEffect?.type?.lowercase().orEmpty()
        val aoeSize = srdSpell.areaOfEffect?.size?.toString().orEmpty()
        val aoe = if (aoeType.isNotEmpty() && aoeSize.isNotEmpty()) {
            "$aoeSize-ft ${aoeType.replaceFirstChar { ch -> ch.uppercase() }}"
        } else {
            null
        }

        return ComputedSpellMetadata(
            subtitle = subtitle,
            damageBase = damageBase,
            damageScaling = damageScaling,
            damageLabel = damageLabel,
            savingThrow = savingThrow,
            aoe = aoe,
        )
    }

    private fun computeDamageOrHealing(
        damageEntries: List<SrdDamage>,
        healAtSlotLevel: Map<String, DiceRoll>?,
    ): Pair<String?, List<Pair<String, String>>> {
        if (damageEntries.size == 1) {
            val single = damageEntries.first()
            val map = single.damageAtSlotLevel ?: single.damageAtCharacterLevel
            val type = single.damageType?.name.orEmpty()
            val sorted = map?.entries?.sortedBy { entry -> entry.key.toIntOrNull() ?: 0 }.orEmpty()
            val base = sorted.firstOrNull()?.let { entry ->
                if (type.isNotEmpty()) "$type ${entry.value.format()}" else entry.value.format()
            }
            val scaling = if (sorted.size > 1) sorted.map { entry -> entry.key to entry.value.format() } else emptyList()
            return base to scaling
        }
        if (damageEntries.size > 1) {
            val allLevels = damageEntries
                .flatMap { entry -> (entry.damageAtSlotLevel ?: entry.damageAtCharacterLevel ?: emptyMap()).keys }
                .distinct()
                .sortedBy { lvl -> lvl.toIntOrNull() ?: 0 }
            val base = allLevels.firstOrNull()?.let { lvl ->
                damageEntries.mapNotNull { entry ->
                    val roll = (entry.damageAtSlotLevel ?: entry.damageAtCharacterLevel)?.get(lvl)?.format()
                    val type = entry.damageType?.name
                    when {
                        roll.isNullOrEmpty() -> null
                        !type.isNullOrEmpty() -> "$type $roll"
                        else -> roll
                    }
                }.filter { part -> part.isNotEmpty() }.joinToString(" + ").takeIf { text -> text.isNotEmpty() }
            }
            val scaling = if (allLevels.size > 1) {
                allLevels.map { lvl ->
                    val combined = damageEntries.mapNotNull { entry ->
                        (entry.damageAtSlotLevel ?: entry.damageAtCharacterLevel)?.get(lvl)?.format()
                    }.filter { roll -> roll.isNotEmpty() }
                        .joinToString(" + ") { roll -> if (roll.contains(" OR ")) "($roll)" else roll }
                    lvl to combined
                }
            } else {
                emptyList()
            }
            return base to scaling
        }
        if (healAtSlotLevel != null) {
            val sorted = healAtSlotLevel.entries.sortedBy { entry -> entry.key.toIntOrNull() ?: 0 }
            val base = sorted.firstOrNull()?.value?.format()
            val scaling = if (sorted.size > 1) sorted.map { entry -> entry.key to entry.value.format() } else emptyList()
            return base to scaling
        }
        return null to emptyList()
    }

    private fun resolveDimension(path: String, imageDimensions: Map<String, ImageDimension>): ImageDimension? =
        imageDimensions[path] ?: imageDimensions["site/src/jsMain/resources/public/$path"]

    private fun String.toCamelCase(): String = split("-").joinToString("") { part ->
        part.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase() else ch.toString() }
    }
}
