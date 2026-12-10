@file:Suppress("MaxLineLength", "LargeClass")

package com.veldekar.buildlogic.srd

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import com.veldekar.buildlogic.image.ImageDimension
import com.veldekar.buildlogic.image.smallImagePath

object SrdComposableGenerator {
    private val MODIFIER = ClassName("com.varabyte.kobweb.compose.ui", "Modifier")
    private val COMPOSABLE = ClassName("androidx.compose.runtime", "Composable")
    private val ROW = ClassName("com.varabyte.kobweb.compose.foundation.layout", "Row")
    private val COLUMN = ClassName("com.varabyte.kobweb.compose.foundation.layout", "Column")
    private val SPAN_TEXT = ClassName("com.varabyte.kobweb.silk.components.text", "SpanText")
    private val CSS_REM = MemberName("org.jetbrains.compose.web.css", "cssRem")
    private val GAP = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "gap")
    private val FONT_SIZE = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "fontSize")
    private val FILL_MAX_WIDTH = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "fillMaxWidth")
    private val PADDING = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "padding")
    private val TO_ATTRS = MemberName("com.varabyte.kobweb.compose.ui", "toAttrs")
    private val PAGE = ClassName("com.varabyte.kobweb.core", "Page")
    private val REMEMBER_PAGE_CONTEXT = ClassName("com.varabyte.kobweb.core", "rememberPageContext")
    private val PAGE_LAYOUT = ClassName("com.veldekar.components.layouts", "PageLayout")
    private val PAGE_LAYOUT_DATA = ClassName("com.veldekar.components.layouts", "PageLayoutData")
    private val DATA_ADD = MemberName("com.varabyte.kobweb.core.data", "add")
    private val HEADLINE_TEXT_STYLE = ClassName("com.veldekar", "HeadlineTextStyle")
    private val ALIGNMENT = ClassName("com.varabyte.kobweb.compose.ui", "Alignment")
    private val ARRANGEMENT = ClassName("com.varabyte.kobweb.compose.foundation.layout", "Arrangement")
    private val BUTTON = ClassName("com.varabyte.kobweb.silk.components.forms", "Button")
    private val LINK = ClassName("com.varabyte.kobweb.silk.components.navigation", "Link")
    private val UNDECORATED_LINK_VARIANT = MemberName("com.varabyte.kobweb.silk.components.navigation", "UndecoratedLinkVariant")
    private val UNCOLORED_LINK_VARIANT = MemberName("com.varabyte.kobweb.silk.components.navigation", "UncoloredLinkVariant")
    private val CLOSE_ICON = ClassName("com.varabyte.kobweb.silk.components.icons", "CloseIcon")
    private val TO_MODIFIER = MemberName("com.varabyte.kobweb.silk.style", "toModifier")
    private val H1 = ClassName("org.jetbrains.compose.web.dom", "H1")
    private val ARIA_HIDDEN = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "ariaHidden")
    private val ARIA_LABEL = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "ariaLabel")
    private val DISPOSABLE_EFFECT = MemberName("androidx.compose.runtime", "DisposableEffect")
    private val DOCUMENT = MemberName("kotlinx.browser", "document")
    private val BREAKPOINT = ClassName("com.varabyte.kobweb.silk.style.breakpoint", "Breakpoint")
    private val DISPLAY_IF_AT_LEAST = MemberName("com.varabyte.kobweb.silk.style.breakpoint", "displayIfAtLeast")
    private val SPELL_DETAIL_PAGE_CONTAINER_STYLE = MemberName("com.veldekar.components.srd", "SpellDetailPageContainerStyle")
    private val SPELL_DETAIL_CLOSE_LINK_STYLE = MemberName("com.veldekar.components.srd", "SpellDetailCloseLinkStyle")
    private val IMAGE_CONTEXT_MENU = MemberName("com.veldekar.components.widgets", "ImageContextMenu")
    private val IMAGE_CONTEXT_MENU_STATE = ClassName("com.veldekar.components.widgets", "ImageContextMenuState")
    private val IMAGE_MENU_ITEM = ClassName("com.veldekar.components.widgets", "ImageMenuItem")

    fun generateSharedComponentsSpec(): FileSpec {
        val file = FileSpec.builder("com.veldekar.components.srd", "SrdComponents").indent("    ")

        file.addType(
            TypeSpec.enumBuilder("SpellComponent")
                .primaryConstructor(
                    FunSpec.constructorBuilder()
                        .addParameter("initial", String::class)
                        .addParameter("definition", String::class)
                        .build()
                )
                .addProperty(PropertySpec.builder("initial", String::class).initializer("initial").build())
                .addProperty(PropertySpec.builder("definition", String::class).initializer("definition").build())
                .apply {
                    SpellComponent.entries.forEach { entry ->
                        addEnumConstant(
                            entry.name,
                            TypeSpec.anonymousClassBuilder()
                                .addSuperclassConstructorParameter("%S", entry.initial)
                                .addSuperclassConstructorParameter("%S", entry.definition)
                                .build()
                        )
                    }
                }
                .build()
        )

        return file.build()
    }

    fun createSpellMetadataSpec(srdSpell: SrdSpell, abilityScoresMap: Map<String, AbilityScore>): FileSpec {
        val camelName = srdSpell.index.toCamelCase()
        val className = "${camelName}Metadata"
        val componentsCode = srdSpell.components.joinToString(", ") { "SpellComponent.${it.name}" }

        val damageEntries = srdSpell.damage ?: emptyList()
        val (damageBaseText, scalingMapCode) = if (damageEntries.size == 1) {
            val singleDamage = damageEntries.first()
            val damageMap = singleDamage.damageAtSlotLevel ?: singleDamage.damageAtCharacterLevel
            val damageType = singleDamage.damageType?.name ?: ""
            val sortedEntries = damageMap?.entries?.sortedBy { it.key.toIntOrNull() ?: 0 } ?: emptyList()
            val baseEntry = sortedEntries.firstOrNull()
            val baseText = baseEntry?.let { if (damageType.isNotEmpty()) "$damageType ${it.value.format()}" else it.value.format() }
            val scalingCode = if (sortedEntries.size > 1) {
                sortedEntries.joinToString(", ", prefix = "mapOf(", postfix = ")") {
                    "\"${it.key}\" to \"${it.value.format()}\""
                }
            } else "null"
            baseText to scalingCode
        } else if (damageEntries.size > 1) {
            val allLevels = damageEntries
                .flatMap { (it.damageAtSlotLevel ?: it.damageAtCharacterLevel ?: emptyMap()).keys }
                .distinct()
                .sortedBy { it.toIntOrNull() ?: 0 }
            val baseLevel = allLevels.firstOrNull()
            val baseText = baseLevel?.let { lvl ->
                damageEntries.mapNotNull { entry ->
                    val roll = (entry.damageAtSlotLevel ?: entry.damageAtCharacterLevel)?.get(lvl)?.format()
                    val type = entry.damageType?.name
                    when {
                        roll.isNullOrEmpty() -> null
                        !type.isNullOrEmpty() -> "$type $roll"
                        else -> roll
                    }
                }.filter { it.isNotEmpty() }.joinToString(" + ").takeIf { it.isNotEmpty() }
            }
            val scalingCode = if (allLevels.size > 1) {
                allLevels.joinToString(", ", prefix = "mapOf(", postfix = ")") { lvl ->
                    val combinedRoll = damageEntries.mapNotNull { (it.damageAtSlotLevel ?: it.damageAtCharacterLevel)?.get(lvl)?.format() }
                        .filter { it.isNotEmpty() }
                        .joinToString(" + ") { roll -> if (roll.contains(" OR ")) "($roll)" else roll }
                    "\"$lvl\" to \"$combinedRoll\""
                }
            } else "null"
            baseText to scalingCode
        } else if (srdSpell.healAtSlotLevel != null) {
            val sortedEntries = srdSpell.healAtSlotLevel.entries.sortedBy { it.key.toIntOrNull() ?: 0 }
            val baseEntry = sortedEntries.firstOrNull()
            val baseText = baseEntry?.value?.format()
            val scalingCode = if (sortedEntries.size > 1) {
                sortedEntries.joinToString(", ", prefix = "mapOf(", postfix = ")") {
                    "\"${it.key}\" to \"${it.value.format()}\""
                }
            } else "null"
            baseText to scalingCode
        } else {
            null to "null"
        }
        val damageLabel = if (damageEntries.isEmpty() && srdSpell.healAtSlotLevel != null) "Healing" else "Damage"

        val savingThrow = srdSpell.dc?.dcType?.let { type ->
            val score = abilityScoresMap[type.index]
            score?.name ?: type.name
        }
        val dcSuccessRaw = srdSpell.dc?.dcSuccess?.name?.lowercase() ?: ""
        val dcSuccess = if (dcSuccessRaw != "") dcSuccessRaw.replaceFirstChar { it.uppercase() } else ""
        val dcText = savingThrow?.let { if (dcSuccess != "") "$it ($dcSuccess)" else it }

        val aoeTypeRaw = srdSpell.areaOfEffect?.type?.lowercase() ?: ""
        val aoeSize = srdSpell.areaOfEffect?.size?.toString() ?: ""
        val aoeText = if (aoeTypeRaw != "" && aoeSize != "") "$aoeSize-ft ${aoeTypeRaw.replaceFirstChar { it.uppercase() }}" else null

        val file = FileSpec.builder("com.veldekar.components.srd.spells", className).indent("    ")
            .addImport("com.veldekar.components.srd", "SpellMetadata", "SpellComponent")

        file.addFunction(
            FunSpec.builder(className)
                .addAnnotation(COMPOSABLE)
                .addCode(
                    CodeBlock.builder()
                        .add("SpellMetadata(\n")
                        .indent()
                        .add("spellIndex = %S,\n", srdSpell.index)
                        .add("castingTime = %S,\n", srdSpell.castingTime)
                        .add("range = %S,\n", srdSpell.range)
                        .add("components = listOf($componentsCode),\n")
                        .add("material = %S,\n", srdSpell.material)
                        .add("duration = %S,\n", srdSpell.duration)
                        .add("damageBase = %S,\n", damageBaseText)
                        .add("damageScaling = %L,\n", scalingMapCode)
                        .add("savingThrow = %S,\n", dcText)
                        .add("aoe = %S,\n", aoeText)
                        .apply {
                            if (damageLabel != "Damage") {
                                add("concentration = %L,\n", srdSpell.concentration)
                                add("damageLabel = %S\n", damageLabel)
                            } else {
                                add("concentration = %L\n", srdSpell.concentration)
                            }
                        }
                        .unindent()
                        .add(")\n")
                        .build()
                )
                .build()
        )

        return file.build()
    }

    fun createSpellPageSpec(spell: Spell, srdSpell: SrdSpell, imageDimensions: Map<String, ImageDimension> = emptyMap()): FileSpec {
        val camelName = srdSpell.index.toCamelCase()
        val className = "${camelName}Page"
        val markdownComposableName = "${camelName}Description"
        val metadataComposableName = "${camelName}Metadata"
        val routeOverride = "/spell-${srdSpell.index}"

        val file = FileSpec.builder("com.veldekar.pages.spells", className).indent("    ")
            .addImport("com.veldekar.components.srd", "SpellCardContent")
            .addImport("com.veldekar.components.srd.spells", markdownComposableName, metadataComposableName)
            .addImport("com.varabyte.kobweb.silk.style", "toModifier")

        val displayImage = spell.image?.let(::smallImagePath)
        val dimensions = if (spell.image != null && displayImage != null) {
            imageDimensions[displayImage]
                ?: imageDimensions["site/src/jsMain/resources/public/$displayImage"]
                ?: imageDimensions[spell.image]
                ?: imageDimensions["site/src/jsMain/resources/public/${spell.image}"]
                ?: error("Image dimensions not found for ${spell.image}. Ensure the image exists in the directories configured for srd.")
        } else null

        val socialImage = spell.ogImage ?: spell.image
        val ogDimensions = if (socialImage != null) {
            imageDimensions[socialImage]
                ?: imageDimensions["site/src/jsMain/resources/public/$socialImage"]
                ?: error("Image dimensions not found for $socialImage. Ensure the image exists in the directories configured for srd.")
        } else null

        file.addFunction(
            FunSpec.builder("init${className}")
                .addAnnotation(ClassName("com.varabyte.kobweb.core.init", "InitRoute"))
                .addParameter("ctx", ClassName("com.varabyte.kobweb.core.init", "InitRouteContext"))
                .addCode(
                    CodeBlock.builder()
                        .add("ctx.data.%M(%T(\n", DATA_ADD, PAGE_LAYOUT_DATA)
                        .indent()
                        .add("title = %S,\n", srdSpell.name)
                        .add("ogTitle = %S,\n", srdSpell.name)
                        .add("ogDescription = %S,\n", spell.veldekar)
                        .apply {
                            if (socialImage != null) {
                                add("ogImage = %S,\n", socialImage)
                                if (ogDimensions != null) {
                                    add("ogImageWidth = %L,\n", ogDimensions.width)
                                    add("ogImageHeight = %L,\n", ogDimensions.height)
                                }
                                add("ogImageAlt = %S,\n", "Illustration of the spell ${srdSpell.name}")
                            }
                        }
                        .add("includeSrdAttribution = true,\n")
                        .add("isModal = true,\n")
                        .add("showModalCard = false\n")
                        .unindent()
                        .add("))\n")
                        .build()
                )
                .build()
        )

        val ordinalLevel = when (srdSpell.level) {
            0 -> "cantrip"
            1 -> "1st-level"
            2 -> "2nd-level"
            3 -> "3rd-level"
            else -> "${srdSpell.level}th-level"
        }
        val subtitle = if (srdSpell.level == 0) "${srdSpell.school?.name ?: ""} cantrip" else "$ordinalLevel ${srdSpell.school?.name ?: ""}"

        file.addFunction(
            FunSpec.builder(className)
                .addAnnotation(AnnotationSpec.builder(PAGE).addMember("routeOverride = %S", routeOverride).build())
                .addAnnotation(COMPOSABLE)
                .addCode(
                    CodeBlock.builder()
                        .addStatement("val ctx = %T()", REMEMBER_PAGE_CONTEXT)
                        .beginControlFlow("%T(ctx)", PAGE_LAYOUT)
                        .beginControlFlow("%T(%M.%M())", COLUMN, SPELL_DETAIL_PAGE_CONTAINER_STYLE, TO_MODIFIER)
                        .add("SpellCardContent(\n")
                        .indent()
                        .add("name = %S,\n", srdSpell.name)
                        .add("subtitle = %S,\n", subtitle)
                        .add("veldekar = %S,\n", spell.veldekar)
                        .add("image = %S,\n", displayImage ?: "")
                        .apply {
                            if (!spell.image.isNullOrEmpty()) {
                                add("fullImage = %S,\n", spell.image)
                            }
                            if (dimensions != null) {
                                add("imageWidth = %L,\n", dimensions.width)
                                add("imageHeight = %L,\n", dimensions.height)
                            }
                            if (spell.isAiImage) {
                                add("isAiImage = true,\n")
                            }
                        }
                        .beginControlFlow("headerExtra =")
                        .beginControlFlow(
                            "%T(path = %S, variant = %M.then(%M), modifier = %M.%M().%M(%S))",
                            LINK,
                            "/spells#${srdSpell.index}",
                            UNDECORATED_LINK_VARIANT,
                            UNCOLORED_LINK_VARIANT,
                            SPELL_DETAIL_CLOSE_LINK_STYLE,
                            TO_MODIFIER,
                            ARIA_LABEL,
                            "Close and return to spells list",
                        )
                        .addStatement("%T(%T.%M(1.5.%M).%M(true))", CLOSE_ICON, MODIFIER, FONT_SIZE, CSS_REM, ARIA_HIDDEN)
                        .endControlFlow()
                        .endControlFlow()
                        .add(",\n")
                        .add("metadata = { %L() },\n", metadataComposableName)
                        .add("content = { %L() }\n", markdownComposableName)
                        .unindent()
                        .add(")\n")
                        .endControlFlow()
                        .endControlFlow()
                        .build()
                )
                .build()
        )

        return file.build()
    }

    fun createSpellsListPageSpec(spells: List<Spell>, srdSpellsMap: Map<String, SrdSpell>, imageDimensions: Map<String, ImageDimension> = emptyMap()): FileSpec {
        val file = FileSpec.builder("com.veldekar.pages", "SpellsPage").indent("    ")
            .addImport("androidx.compose.runtime", "getValue", "mutableStateOf", "remember", "setValue")
            .addImport("com.varabyte.kobweb.silk.style", "toModifier")
            .addImport("com.veldekar.components.srd", "SpellItem")

        val allIndicesCode = spells.joinToString(", ", prefix = "setOf(", postfix = ")") { "\"${it.index}\"" }

        var spellImageIndex = 0
        val spellsCode = spells.mapNotNull { spell ->
            val srdSpell = srdSpellsMap[spell.index] ?: return@mapNotNull null
            val camelName = srdSpell.index.toCamelCase()
            val markdownComposableName = "${camelName}Description"
            val metadataComposableName = "${camelName}Metadata"
            file.addImport("com.veldekar.components.srd.spells", markdownComposableName, metadataComposableName)

            val displayImage = spell.image?.let(::smallImagePath)
            val dimensions = if (spell.image != null && displayImage != null) {
                imageDimensions[displayImage]
                    ?: imageDimensions["site/src/jsMain/resources/public/$displayImage"]
                    ?: imageDimensions[spell.image]
                    ?: imageDimensions["site/src/jsMain/resources/public/${spell.image}"]
            } else null

            val ordinalLevel = when (srdSpell.level) {
                0 -> "cantrip"
                1 -> "1st-level"
                2 -> "2nd-level"
                3 -> "3rd-level"
                else -> "${srdSpell.level}th-level"
            }
            val subtitle = if (srdSpell.level == 0) "${srdSpell.school?.name ?: ""} cantrip" else "$ordinalLevel ${srdSpell.school?.name ?: ""}"

            CodeBlock.builder()
                .add("SpellItem(\n")
                .indent()
                .add("name = %S,\n", srdSpell.name)
                .add("subtitle = %S,\n", subtitle)
                .add("veldekar = %S,\n", spell.veldekar)
                .add("image = %S,\n", displayImage ?: "")
                .apply {
                    if (dimensions != null) {
                        add("imageWidth = %L,\n", dimensions.width)
                        add("imageHeight = %L,\n", dimensions.height)
                    }
                    if (spell.isAiImage) {
                        add("isAiImage = true,\n")
                    }
                    if (!displayImage.isNullOrEmpty()) {
                        if (spellImageIndex < 3) {
                            add("eagerImage = true,\n")
                        }
                        if (spellImageIndex == 0) {
                            add("highPriorityImage = true,\n")
                        }
                        spellImageIndex++
                    }
                    if (!spell.image.isNullOrEmpty()) {
                        add(
                            "onImageContextMenu = { x, y, trigger -> contextMenuState = %T(x, y, listOf(%T(label = %S, url = %S)), trigger) },\n",
                            IMAGE_CONTEXT_MENU_STATE,
                            IMAGE_MENU_ITEM,
                            "Full Sized Image",
                            spell.image,
                        )
                    }
                }
                .add("index = %S,\n", spell.index)
                .add("expanded = expandedSpells.contains(%S),\n", spell.index)
                .beginControlFlow("onToggle =")
                .beginControlFlow("if (expandedSpells.contains(%S))", spell.index)
                .addStatement("expandedSpells = expandedSpells.filter { it != %S }.toSet()", spell.index)
                .nextControlFlow("else")
                .addStatement("expandedSpells = expandedSpells + %S", spell.index)
                .endControlFlow()
                .endControlFlow()
                .add(",\n")
                .add("metadata = { %L() }\n", metadataComposableName)
                .unindent()
                .beginControlFlow(") {")
                .addStatement("%L()", markdownComposableName)
                .endControlFlow()
                .build()
        }

        file.addFunction(
            FunSpec.builder("initSpellsPage")
                .addAnnotation(ClassName("com.varabyte.kobweb.core.init", "InitRoute"))
                .addParameter("ctx", ClassName("com.varabyte.kobweb.core.init", "InitRouteContext"))
                .addCode(
                    CodeBlock.builder()
                        .add("ctx.data.%M(%T(\n", DATA_ADD, PAGE_LAYOUT_DATA)
                        .indent()
                        .add("title = %S,\n", "Spells")
                        .add("ogTitle = %S,\n", "Veldekar - Spells")
                        .add("ogDescription = %S,\n", "Spells of Veldekar — custom campaign lore, favorite spells of the heroes, and 5e SRD spell reference.")
                        .add("ogImage = %S,\n", "ai/spells-preview.webp")
                        .add("ogImageWidth = %L,\n", 1200)
                        .add("ogImageHeight = %L,\n", 630)
                        .add("ogImageAlt = %S,\n", "The spellcasters of Veldekar unleashing signature spells side-by-side")
                        .add("includeSrdAttribution = true\n")
                        .unindent()
                        .add("))\n")
                        .build()
                )
                .build()
        )

        file.addFunction(
            FunSpec.builder("SpellsPage")
                .addAnnotation(AnnotationSpec.builder(PAGE).addMember("routeOverride = %S", "spells").build())
                .addAnnotation(COMPOSABLE)
                .addCode(
                    CodeBlock.builder()
                        .addStatement("val ctx = %T()", REMEMBER_PAGE_CONTEXT)
                        .addStatement("val allIndices = $allIndicesCode")
                        .addStatement("var expandedSpells by remember { mutableStateOf(setOf<String>()) }")
                        .addStatement("var contextMenuState by remember { mutableStateOf<%T?>(null) }", IMAGE_CONTEXT_MENU_STATE)
                        .beginControlFlow("%M(ctx.route.fragment)", DISPOSABLE_EFFECT)
                        .addStatement("val fragment = ctx.route.fragment")
                        .beginControlFlow("if (!fragment.isNullOrEmpty())")
                        .addStatement(
                            "%M.getElementById(fragment)?.asDynamic()?.scrollIntoView(js(%S))",
                            DOCUMENT,
                            "({ behavior: 'instant', block: 'start' })",
                        )
                        .endControlFlow()
                        .addStatement("onDispose {}")
                        .endControlFlow()
                        .beginControlFlow("%T(ctx)", PAGE_LAYOUT)
                        .beginControlFlow("%T(%T.%M().%M(topBottom = 2.%M).%M(2.%M))", COLUMN, MODIFIER, FILL_MAX_WIDTH, PADDING, CSS_REM, GAP, CSS_REM)
                        .beginControlFlow("%T(%T.%M(), horizontalArrangement = %T.SpaceBetween, verticalAlignment = %T.CenterVertically)", ROW, MODIFIER, FILL_MAX_WIDTH, ARRANGEMENT, ALIGNMENT)
                        .addStatement("%T(%T.%M().%M()) { %T(\"Spells\") }", H1, HEADLINE_TEXT_STYLE, TO_MODIFIER, TO_ATTRS, SPAN_TEXT)
                        .beginControlFlow(
                            "%T(onClick = { if (expandedSpells.size == allIndices.size) expandedSpells = emptySet() else expandedSpells = allIndices }, modifier = %T.%M(%T.MD))",
                            BUTTON,
                            MODIFIER,
                            DISPLAY_IF_AT_LEAST,
                            BREAKPOINT,
                        )
                        .addStatement("%T(if (expandedSpells.size == allIndices.size) \"Collapse All\" else \"Expand All\")", SPAN_TEXT)
                        .endControlFlow()
                        .endControlFlow()
                        .beginControlFlow("%T(%T.%M().%M(1.%M))", COLUMN, MODIFIER, FILL_MAX_WIDTH, GAP, CSS_REM)
                        .apply {
                            spellsCode.forEach { add(it) }
                        }
                        .endControlFlow()
                        .endControlFlow()
                        .beginControlFlow("contextMenuState?.let { menuState ->")
                        .addStatement("%M(state = menuState, onClose = { contextMenuState = null })", IMAGE_CONTEXT_MENU)
                        .endControlFlow()
                        .endControlFlow()
                        .build()
                )
                .build()
        )

        return file.build()
    }

    private fun String.capitalize() = replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    private fun String.toCamelCase() = split("-").joinToString("") { it.capitalize() }
}
