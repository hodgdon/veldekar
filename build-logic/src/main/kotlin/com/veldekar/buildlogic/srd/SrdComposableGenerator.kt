@file:Suppress("MaxLineLength", "LargeClass")

package com.veldekar.buildlogic.srd

import com.squareup.kotlinpoet.AnnotationSpec
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.LambdaTypeName
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.UNIT
import com.squareup.kotlinpoet.asClassName
import com.squareup.kotlinpoet.asTypeName
import com.veldekar.buildlogic.image.ImageDimension
import com.veldekar.buildlogic.image.smallImagePath

object SrdComposableGenerator {
    private val MODIFIER = ClassName("com.varabyte.kobweb.compose.ui", "Modifier")
    private val COMPOSABLE = ClassName("androidx.compose.runtime", "Composable")
    private val ROW = ClassName("com.varabyte.kobweb.compose.foundation.layout", "Row")
    private val COLUMN = ClassName("com.varabyte.kobweb.compose.foundation.layout", "Column")
    private val SPAN_TEXT = ClassName("com.varabyte.kobweb.silk.components.text", "SpanText")
    private val SURFACE = ClassName("com.varabyte.kobweb.silk.components.layout", "Surface")
    private val SIMPLE_GRID = ClassName("com.varabyte.kobweb.silk.components.layout", "SimpleGrid")
    private val NUM_COLUMNS = MemberName("com.varabyte.kobweb.silk.components.layout", "numColumns")
    private val LINE_STYLE = ClassName("org.jetbrains.compose.web.css", "LineStyle")
    private val PX = MemberName("org.jetbrains.compose.web.css", "px")
    private val PERCENT = MemberName("org.jetbrains.compose.web.css", "percent")
    private val CSS_REM = MemberName("org.jetbrains.compose.web.css", "cssRem")
    private val GAP = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "gap")
    private val FONT_WEIGHT = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "fontWeight")
    private val FONT_SIZE = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "fontSize")
    private val FILL_MAX_WIDTH = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "fillMaxWidth")
    private val PADDING = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "padding")
    private val BACKGROUND_COLOR = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "backgroundColor")
    private val BORDER = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "border")
    private val BORDER_RADIUS = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "borderRadius")
    private val TO_ATTRS = MemberName("com.varabyte.kobweb.compose.ui", "toAttrs")
    private val TO_SITE_PALETTE = MemberName("com.veldekar", "toSitePalette")
    private val MARGIN = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "margin")
    private val FONT_STYLE = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "fontStyle")
    private val PAGE = ClassName("com.varabyte.kobweb.core", "Page")
    private val REMEMBER_PAGE_CONTEXT = ClassName("com.varabyte.kobweb.core", "rememberPageContext")
    private val PAGE_LAYOUT = ClassName("com.veldekar.components.layouts", "PageLayout")
    private val PAGE_LAYOUT_DATA = ClassName("com.veldekar.components.layouts", "PageLayoutData")
    private val DATA_ADD = MemberName("com.varabyte.kobweb.core.data", "add")
    private val FONT_STYLE_ENUM = ClassName("com.varabyte.kobweb.compose.css", "FontStyle")
    private val HEADLINE_TEXT_STYLE = ClassName("com.veldekar", "HeadlineTextStyle")
    private val ALIGNMENT = ClassName("com.varabyte.kobweb.compose.ui", "Alignment")
    private val ARRANGEMENT = ClassName("com.varabyte.kobweb.compose.foundation.layout", "Arrangement")
    private val BUTTON = ClassName("com.varabyte.kobweb.silk.components.forms", "Button")
    private val LAZY_IMG = ClassName("com.veldekar.components.widgets", "LazyImg")
    private val OBJECT_FIT = ClassName("com.varabyte.kobweb.compose.css", "ObjectFit")
    private val CURSOR = ClassName("com.varabyte.kobweb.compose.css", "Cursor")
    private val LINK = ClassName("com.varabyte.kobweb.silk.components.navigation", "Link")
    private val UNDECORATED_LINK_VARIANT = MemberName("com.varabyte.kobweb.silk.components.navigation", "UndecoratedLinkVariant")
    private val UNCOLORED_LINK_VARIANT = MemberName("com.varabyte.kobweb.silk.components.navigation", "UncoloredLinkVariant")
    private val ARROW_UP_ICON = ClassName("com.varabyte.kobweb.silk.components.icons", "ArrowUpIcon")
    private val ARROW_DOWN_ICON = ClassName("com.varabyte.kobweb.silk.components.icons", "ArrowDownIcon")
    private val CLOSE_ICON = ClassName("com.varabyte.kobweb.silk.components.icons", "CloseIcon")
    private val INFO_ICON = ClassName("com.varabyte.kobweb.silk.components.icons", "InfoIcon")
    private val TO_MODIFIER = MemberName("com.varabyte.kobweb.silk.style", "toModifier")
    private val H1 = ClassName("org.jetbrains.compose.web.dom", "H1")
    private val ON_CLICK = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "onClick")
    private val CURSOR_MOD = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "cursor")
    private val OBJECT_FIT_MOD = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "objectFit")
    private val WIDTH = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "width")
    private val HEIGHT = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "height")
    private val AUTO = MemberName("org.jetbrains.compose.web.css.keywords", "auto")
    private val FLEX_GROW = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "flexGrow")
    private val FLEX_SHRINK = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "flexShrink")
    private val ARIA_HIDDEN = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "ariaHidden")
    private val ARIA_LABEL = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "ariaLabel")
    private val ID = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "id")
    private val STYLE_MODIFIER = MemberName("com.varabyte.kobweb.compose.ui", "styleModifier")
    private val REMEMBER = MemberName("androidx.compose.runtime", "remember")
    private val MUTABLE_STATE_OF = MemberName("androidx.compose.runtime", "mutableStateOf")
    private val DISPOSABLE_EFFECT = MemberName("androidx.compose.runtime", "DisposableEffect")
    private val DOCUMENT = MemberName("kotlinx.browser", "document")
    private val CSS_STYLE = MemberName("com.varabyte.kobweb.silk.style", "CssStyle")
    private val CSS_STYLE_CLASS = ClassName("com.varabyte.kobweb.silk.style", "CssStyle")
    private val GENERAL_KIND = ClassName("com.varabyte.kobweb.silk.style", "GeneralKind")
    private val BREAKPOINT_MD = MemberName("com.varabyte.kobweb.silk.style.breakpoint.Breakpoint", "MD")
    private val DISPLAY_MOD = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "display")
    private val DISPLAY_STYLE = ClassName("org.jetbrains.compose.web.css", "DisplayStyle")
    private val FLEX_DIRECTION_MOD = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "flexDirection")
    private val FLEX_DIRECTION = ClassName("org.jetbrains.compose.web.css", "FlexDirection")
    private val ALIGN_ITEMS_MOD = MemberName("com.varabyte.kobweb.compose.ui.modifiers", "alignItems")
    private val ALIGN_ITEMS = ClassName("com.varabyte.kobweb.compose.css", "AlignItems")
    private val DIV = ClassName("org.jetbrains.compose.web.dom", "Div")
    private val SPELL_HEADER_CONTAINER_STYLE = MemberName("com.veldekar.components.srd", "SpellHeaderContainerStyle")
    private val SPELL_IMAGE_STYLE = MemberName("com.veldekar.components.srd", "SpellImageStyle")
    private val SPELL_IMAGE_ELEMENT_STYLE = MemberName("com.veldekar.components.srd", "SpellImageElementStyle")
    private val SPELL_METADATA_CARD_STYLE = MemberName("com.veldekar.components.srd", "SpellMetadataCardStyle")
    private val SPELL_POPUP_CARD_STYLE = MemberName("com.veldekar.components.srd", "SpellPopupCardStyle")
    private val SPELL_ITEM_CARD_STYLE = MemberName("com.veldekar.components.srd", "SpellItemCardStyle")
    private val IMAGE_CONTEXT_MENU = MemberName("com.veldekar.components.widgets", "ImageContextMenu")
    private val IMAGE_CONTEXT_MENU_STATE = ClassName("com.veldekar.components.widgets", "ImageContextMenuState")
    private val IMAGE_MENU_ITEM = ClassName("com.veldekar.components.widgets", "ImageMenuItem")
    private val IMAGE_CONTEXT_MENU_TARGET = MemberName("com.veldekar.components.widgets", "ImageContextMenuTarget")
    private val IMAGE_CONTEXT_MENU_TRIGGER = ClassName("com.veldekar.components.widgets", "ImageContextMenuTrigger")
    private val ON_IMAGE_CONTEXT_MENU_TYPE = LambdaTypeName.get(
        parameters = arrayOf(
            Double::class.asTypeName(),
            Double::class.asTypeName(),
            IMAGE_CONTEXT_MENU_TRIGGER,
        ),
        returnType = UNIT,
    ).copy(nullable = true)

    fun generateSharedComponentsSpec(): FileSpec {
        val file = FileSpec.builder("com.veldekar.components.srd", "SrdComponents").indent("    ")
            .addImport("androidx.compose.runtime", "getValue", "mutableStateOf", "remember", "setValue")
            .addImport("com.veldekar", "toSitePalette", "HeadlineTextStyle")

        val spellComponentType = ClassName("com.veldekar.components.srd", "SpellComponent")
        val componentListType = List::class.asClassName().parameterizedBy(spellComponentType)
        val scalingMapType = Map::class.asClassName().parameterizedBy(String::class.asClassName(), String::class.asClassName()).copy(nullable = true)
        val cssStyleType = CSS_STYLE_CLASS.parameterizedBy(GENERAL_KIND)

        file.addProperty(
            PropertySpec.builder("SpellHeaderContainerStyle", cssStyleType)
                .initializer(
                    CodeBlock.builder()
                        .beginControlFlow("%M", CSS_STYLE)
                        .beginControlFlow("base")
                        .addStatement(
                            "%T.%M().%M(1f).%M(%T.Flex).%M(%T.Column).%M(0.75.%M)",
                            MODIFIER,
                            FILL_MAX_WIDTH,
                            FLEX_GROW,
                            DISPLAY_MOD,
                            DISPLAY_STYLE,
                            FLEX_DIRECTION_MOD,
                            FLEX_DIRECTION,
                            GAP,
                            CSS_REM,
                        )
                        .endControlFlow()
                        .beginControlFlow("%M", BREAKPOINT_MD)
                        .addStatement(
                            "%T.%M(%T.Row).%M(%T.Center).%M(1.%M)",
                            MODIFIER,
                            FLEX_DIRECTION_MOD,
                            FLEX_DIRECTION,
                            ALIGN_ITEMS_MOD,
                            ALIGN_ITEMS,
                            GAP,
                            CSS_REM,
                        )
                        .endControlFlow()
                        .endControlFlow()
                        .build()
                )
                .build()
        )

        file.addProperty(
            PropertySpec.builder("SpellImageStyle", cssStyleType)
                .initializer(
                    CodeBlock.builder()
                        .beginControlFlow("%M", CSS_STYLE)
                        .beginControlFlow("base")
                        .addStatement(
                            "%T.%M().%M(%M).%M(4.%M).%M(%T.Contain)",
                            MODIFIER,
                            FILL_MAX_WIDTH,
                            HEIGHT,
                            AUTO,
                            BORDER_RADIUS,
                            PX,
                            OBJECT_FIT_MOD,
                            OBJECT_FIT,
                        )
                        .endControlFlow()
                        .beginControlFlow("%M", BREAKPOINT_MD)
                        .addStatement(
                            "%T.%M(18.9.%M).%M(10.%M).%M(4.%M).%M(%T.Contain).%M(0f)",
                            MODIFIER,
                            WIDTH,
                            CSS_REM,
                            HEIGHT,
                            CSS_REM,
                            BORDER_RADIUS,
                            PX,
                            OBJECT_FIT_MOD,
                            OBJECT_FIT,
                            FLEX_SHRINK,
                        )
                        .endControlFlow()
                        .endControlFlow()
                        .build()
                )
                .build()
        )

        file.addProperty(
            PropertySpec.builder("SpellImageElementStyle", cssStyleType)
                .initializer(
                    CodeBlock.builder()
                        .beginControlFlow("%M", CSS_STYLE)
                        .beginControlFlow("base")
                        .addStatement(
                            "%T.%M().%M(%M).%M(4.%M).%M(%T.Contain)",
                            MODIFIER,
                            FILL_MAX_WIDTH,
                            HEIGHT,
                            AUTO,
                            BORDER_RADIUS,
                            PX,
                            OBJECT_FIT_MOD,
                            OBJECT_FIT,
                        )
                        .endControlFlow()
                        .beginControlFlow("%M", BREAKPOINT_MD)
                        .addStatement(
                            "%T.%M().%M(100.%M).%M(4.%M).%M(%T.Contain)",
                            MODIFIER,
                            FILL_MAX_WIDTH,
                            HEIGHT,
                            PERCENT,
                            BORDER_RADIUS,
                            PX,
                            OBJECT_FIT_MOD,
                            OBJECT_FIT,
                        )
                        .endControlFlow()
                        .endControlFlow()
                        .build()
                )
                .build()
        )

        file.addProperty(
            PropertySpec.builder("SpellMetadataCardStyle", cssStyleType)
                .initializer(
                    CodeBlock.builder()
                        .beginControlFlow("%M", CSS_STYLE)
                        .beginControlFlow("base")
                        .addStatement("val palette = colorMode.%M()", TO_SITE_PALETTE)
                        .addStatement(
                            "%T.%M().%M(palette.nearBackground).%M(1.%M, %T.Solid, palette.brand.primary).%M(4.%M).%M(1.%M)",
                            MODIFIER,
                            FILL_MAX_WIDTH,
                            BACKGROUND_COLOR,
                            BORDER,
                            PX,
                            LINE_STYLE,
                            BORDER_RADIUS,
                            PX,
                            PADDING,
                            CSS_REM,
                        )
                        .endControlFlow()
                        .endControlFlow()
                        .build()
                )
                .build()
        )

        file.addProperty(
            PropertySpec.builder("SpellPopupCardStyle", cssStyleType)
                .initializer(
                    CodeBlock.builder()
                        .beginControlFlow("%M", CSS_STYLE)
                        .beginControlFlow("base")
                        .addStatement("val palette = colorMode.%M()", TO_SITE_PALETTE)
                        .addStatement(
                            "%T.%M(palette.nearBackground).%M(1.%M, %T.Solid, palette.brand.primary).%M(4.%M).%M(0.75.%M).%M(0.5.%M)",
                            MODIFIER,
                            BACKGROUND_COLOR,
                            BORDER,
                            PX,
                            LINE_STYLE,
                            BORDER_RADIUS,
                            PX,
                            PADDING,
                            CSS_REM,
                            GAP,
                            CSS_REM,
                        )
                        .endControlFlow()
                        .endControlFlow()
                        .build()
                )
                .build()
        )

        file.addProperty(
            PropertySpec.builder("SpellItemCardStyle", cssStyleType)
                .initializer(
                    CodeBlock.builder()
                        .beginControlFlow("%M", CSS_STYLE)
                        .beginControlFlow("base")
                        .beginControlFlow(
                            "%T.%M().%M(colorMode.%M().nearBackground).%M(8.%M).%M(1.%M).%M(1.%M).%M",
                            MODIFIER,
                            FILL_MAX_WIDTH,
                            BACKGROUND_COLOR,
                            TO_SITE_PALETTE,
                            BORDER_RADIUS,
                            PX,
                            PADDING,
                            CSS_REM,
                            GAP,
                            CSS_REM,
                            STYLE_MODIFIER,
                        )
                        .addStatement("property(%S, %S)", "scroll-margin-top", "1rem")
                        .endControlFlow()
                        .endControlFlow()
                        .endControlFlow()
                        .build()
                )
                .build()
        )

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

        file.addFunction(
            FunSpec.builder("LabeledData")
                .addAnnotation(COMPOSABLE)
                .addParameter("label", String::class)
                .addParameter("data", String::class)
                .addParameter(ParameterSpec.builder("modifier", MODIFIER).defaultValue("%T", MODIFIER).build())
                .addCode(
                    CodeBlock.builder()
                        .beginControlFlow("%T(modifier.%M(0.5.%M))", ROW, GAP, CSS_REM)
                        .addStatement("%T(label + \":\", %T.%M(700))", SPAN_TEXT, MODIFIER, FONT_WEIGHT)
                        .addStatement("%T(data)", SPAN_TEXT)
                        .endControlFlow()
                        .build()
                )
                .build()
        )

        file.addFunction(
            FunSpec.builder("SpellMetadata")
                .addAnnotation(COMPOSABLE)
                .addParameter("spellIndex", String::class)
                .addParameter("castingTime", String::class)
                .addParameter("range", String::class)
                .addParameter("components", componentListType)
                .addParameter("material", String::class.asTypeName().copy(nullable = true))
                .addParameter("duration", String::class)
                .addParameter("damageBase", String::class.asTypeName().copy(nullable = true))
                .addParameter("damageScaling", scalingMapType)
                .addParameter("savingThrow", String::class.asTypeName().copy(nullable = true))
                .addParameter("aoe", String::class.asTypeName().copy(nullable = true))
                .addParameter("concentration", Boolean::class)
                .addParameter(ParameterSpec.builder("damageLabel", String::class).defaultValue("%S", "Damage").build())
                .addCode(
                    CodeBlock.builder()
                        .addStatement("var componentsExpanded by %M { %M(false) }", REMEMBER, MUTABLE_STATE_OF)
                        .addStatement("var damageExpanded by %M { %M(false) }", REMEMBER, MUTABLE_STATE_OF)
                        .beginControlFlow(
                            "%T(%M.%M())",
                            SURFACE, SPELL_METADATA_CARD_STYLE, TO_MODIFIER
                        )
                        .beginControlFlow("%T(%M(base = 1, md = 2), %T.%M().%M(0.5.%M))", SIMPLE_GRID, NUM_COLUMNS, MODIFIER, FILL_MAX_WIDTH, GAP, CSS_REM)
                        .addStatement("LabeledData(\"Casting Time\", castingTime)")
                        .addStatement("LabeledData(\"Range\", range)")

                        .beginControlFlow("%T(%T.%M().%M(0.25.%M))", COLUMN, MODIFIER, FILL_MAX_WIDTH, GAP, CSS_REM)
                        .beginControlFlow("%T(%T.%M(0.25.%M), verticalAlignment = %T.CenterVertically)", ROW, MODIFIER, GAP, CSS_REM, ALIGNMENT)
                        .addStatement("%T(\"Components:\", %T.%M(700))", SPAN_TEXT, MODIFIER, FONT_WEIGHT)
                        .addStatement("val compsText = components.joinToString(\", \") { it.initial }")
                        .addStatement("%T(compsText)", SPAN_TEXT)
                        .addStatement("%T(%T.%M(%T.Pointer).%M(0.8.%M).%M { componentsExpanded = !componentsExpanded })", INFO_ICON, MODIFIER, CURSOR_MOD, CURSOR, FONT_SIZE, CSS_REM, ON_CLICK)
                        .endControlFlow()
                        .beginControlFlow("if (componentsExpanded)")
                        .beginControlFlow("%T(%M.%M())", SURFACE, SPELL_POPUP_CARD_STYLE, TO_MODIFIER)
                        .beginControlFlow("%T(%T.%M(0.5.%M))", COLUMN, MODIFIER, GAP, CSS_REM)
                        .beginControlFlow("components.forEach { component ->")
                        .beginControlFlow("%T(%T.%M(0.25.%M))", COLUMN, MODIFIER, GAP, CSS_REM)
                        .beginControlFlow("%T(%T.%M(0.%M), verticalAlignment = %T.CenterVertically)", ROW, MODIFIER, GAP, PX, ALIGNMENT)
                        .addStatement("%T(component.initial, %T.%M(700))", SPAN_TEXT, MODIFIER, FONT_WEIGHT)
                        .addStatement("%T(component.name.lowercase().drop(1))", SPAN_TEXT)
                        .endControlFlow()
                        .addStatement("%T(component.definition, %T.%M(0.8.%M))", SPAN_TEXT, MODIFIER, FONT_SIZE, CSS_REM)
                        .endControlFlow()
                        .endControlFlow()
                        .endControlFlow()
                        .endControlFlow()
                        .endControlFlow()
                        .endControlFlow()

                        .addStatement("material?.let { LabeledData(\"Material\", it) }")
                        .addStatement("LabeledData(\"Duration\", duration)")

                        .beginControlFlow("damageBase?.let { base ->")
                        .beginControlFlow("%T(%T.%M().%M(0.25.%M))", COLUMN, MODIFIER, FILL_MAX_WIDTH, GAP, CSS_REM)
                        .beginControlFlow("%T(%T.%M(0.25.%M), verticalAlignment = %T.CenterVertically)", ROW, MODIFIER, GAP, CSS_REM, ALIGNMENT)
                        .addStatement("LabeledData(damageLabel, base)")
                        .beginControlFlow("damageScaling?.takeIf { it.isNotEmpty() }?.let { scaling ->")
                        .addStatement("%T(%T.%M(%T.Pointer).%M(0.8.%M).%M { damageExpanded = !damageExpanded })", INFO_ICON, MODIFIER, CURSOR_MOD, CURSOR, FONT_SIZE, CSS_REM, ON_CLICK)
                        .endControlFlow()
                        .endControlFlow()
                        .beginControlFlow("if (damageExpanded)")
                        .beginControlFlow("damageScaling?.let { scaling ->")
                        .beginControlFlow("%T(%M.%M())", SURFACE, SPELL_POPUP_CARD_STYLE, TO_MODIFIER)
                        .beginControlFlow("%T(%M(1), %T.%M(0.5.%M))", SIMPLE_GRID, NUM_COLUMNS, MODIFIER, GAP, CSS_REM)
                        .beginControlFlow("scaling.entries.forEach { (level, dice) ->")
                        .beginControlFlow("%T(%T.%M(0.5.%M))", ROW, MODIFIER, GAP, CSS_REM)
                        .addStatement("%T(level + \":\", %T.%M(700))", SPAN_TEXT, MODIFIER, FONT_WEIGHT)
                        .addStatement("%T(dice)", SPAN_TEXT)
                        .endControlFlow()
                        .endControlFlow()
                        .endControlFlow()
                        .endControlFlow()
                        .endControlFlow()
                        .endControlFlow()
                        .endControlFlow()
                        .endControlFlow()

                        .addStatement("savingThrow?.let { LabeledData(\"Saving Throw\", it) }")
                        .addStatement("aoe?.let { LabeledData(\"AOE\", it) }")
                        .addStatement("LabeledData(\"Concentration\", if (concentration) \"Yes\" else \"No\")")
                        .endControlFlow()
                        .endControlFlow()
                        .build()
                )
                .build()
        )

        file.addFunction(
            FunSpec.builder("SpellCardContent")
                .addAnnotation(COMPOSABLE)
                .addParameter("name", String::class)
                .addParameter("subtitle", String::class)
                .addParameter("veldekar", String::class)
                .addParameter("image", String::class)
                .addParameter(ParameterSpec.builder("fullImage", String::class).defaultValue("%S", "").build())
                .addParameter(ParameterSpec.builder("imageWidth", Int::class.asTypeName().copy(nullable = true)).defaultValue("null").build())
                .addParameter(ParameterSpec.builder("imageHeight", Int::class.asTypeName().copy(nullable = true)).defaultValue("null").build())
                .addParameter(ParameterSpec.builder("isAiImage", Boolean::class).defaultValue("false").build())
                .addParameter(ParameterSpec.builder("eagerImage", Boolean::class).defaultValue("true").build())
                .addParameter(ParameterSpec.builder("highPriorityImage", Boolean::class).defaultValue("true").build())
                .addParameter("headerExtra", LambdaTypeName.get(returnType = UNIT).copy(nullable = true, annotations = listOf(AnnotationSpec.builder(COMPOSABLE).build())))
                .addParameter("metadata", LambdaTypeName.get(returnType = UNIT).copy(annotations = listOf(AnnotationSpec.builder(COMPOSABLE).build())))
                .addParameter("content", LambdaTypeName.get(returnType = UNIT).copy(annotations = listOf(AnnotationSpec.builder(COMPOSABLE).build())))
                .addCode(
                    CodeBlock.builder()
                        .addStatement("var contextMenuState by %M { %M<%T?>(null) }", REMEMBER, MUTABLE_STATE_OF, IMAGE_CONTEXT_MENU_STATE)
                        .addStatement(
                            "val onImageContextMenu: ((Double, Double, %T) -> Unit)? = if (fullImage.isNotEmpty()) { { x, y, trigger -> contextMenuState = %T(x, y, listOf(%T(label = %S, url = fullImage)), trigger) } } else null",
                            IMAGE_CONTEXT_MENU_TRIGGER,
                            IMAGE_CONTEXT_MENU_STATE,
                            IMAGE_MENU_ITEM,
                            "Full Sized Image",
                        )
                        .beginControlFlow("%T(%T.%M().%M(1.%M))", COLUMN, MODIFIER, FILL_MAX_WIDTH, GAP, CSS_REM)
                        .beginControlFlow("%T(%T.%M(), horizontalArrangement = %T.SpaceBetween, verticalAlignment = %T.Top)", ROW, MODIFIER, FILL_MAX_WIDTH, ARRANGEMENT, ALIGNMENT)
                        .beginControlFlow("%T(%M.%M().%M())", DIV, SPELL_HEADER_CONTAINER_STYLE, TO_MODIFIER, TO_ATTRS)
                        .addSpellThumbnail()
                        .beginControlFlow("%T(%T.%M(0.25.%M).%M(1f))", COLUMN, MODIFIER, GAP, CSS_REM, FLEX_GROW)
                        .addStatement("%T(%T.%M().%M(2.%M).%M(0.%M).%M()) { %T(name) }", H1, HEADLINE_TEXT_STYLE, TO_MODIFIER, FONT_SIZE, CSS_REM, MARGIN, PX, TO_ATTRS, SPAN_TEXT)
                        .addStatement("%T(subtitle, %T.%M(%T.Italic).%M(0.9.%M))", SPAN_TEXT, MODIFIER, FONT_STYLE, FONT_STYLE_ENUM, FONT_SIZE, CSS_REM)
                        .addStatement("%T(veldekar, %T.%M(0.9.%M))", SPAN_TEXT, MODIFIER, FONT_SIZE, CSS_REM)
                        .endControlFlow()
                        .endControlFlow()
                        .addStatement("headerExtra?.invoke()")
                        .endControlFlow()
                        .beginControlFlow("%T(%T.%M().%M(0.75.%M))", COLUMN, MODIFIER, FILL_MAX_WIDTH, GAP, CSS_REM)
                        .addStatement("metadata()")
                        .beginControlFlow("%T(%T.%M().%M(top = 0.5.%M))", COLUMN, MODIFIER, FILL_MAX_WIDTH, PADDING, CSS_REM)
                        .addStatement("content()")
                        .endControlFlow()
                        .endControlFlow()
                        .endControlFlow()
                        .beginControlFlow("contextMenuState?.let { menuState ->")
                        .addStatement("%M(state = menuState, onClose = { contextMenuState = null })", IMAGE_CONTEXT_MENU)
                        .endControlFlow()
                        .build()
                )
                .build()
        )

        file.addFunction(
            FunSpec.builder("SpellItem")
                .addAnnotation(COMPOSABLE)
                .addParameter("name", String::class)
                .addParameter("subtitle", String::class)
                .addParameter("veldekar", String::class)
                .addParameter("image", String::class)
                .addParameter(ParameterSpec.builder("fullImage", String::class).defaultValue("%S", "").build())
                .addParameter(ParameterSpec.builder("imageWidth", Int::class.asTypeName().copy(nullable = true)).defaultValue("null").build())
                .addParameter(ParameterSpec.builder("imageHeight", Int::class.asTypeName().copy(nullable = true)).defaultValue("null").build())
                .addParameter(ParameterSpec.builder("isAiImage", Boolean::class).defaultValue("false").build())
                .addParameter(ParameterSpec.builder("eagerImage", Boolean::class).defaultValue("false").build())
                .addParameter(ParameterSpec.builder("highPriorityImage", Boolean::class).defaultValue("false").build())
                .addParameter(ParameterSpec.builder("onImageContextMenu", ON_IMAGE_CONTEXT_MENU_TYPE).defaultValue("null").build())
                .addParameter("index", String::class)
                .addParameter("expanded", Boolean::class)
                .addParameter("onToggle", LambdaTypeName.get(returnType = UNIT))
                .addParameter("metadata", LambdaTypeName.get(returnType = UNIT).copy(annotations = listOf(AnnotationSpec.builder(COMPOSABLE).build())))
                .addParameter("content", LambdaTypeName.get(returnType = UNIT).copy(annotations = listOf(AnnotationSpec.builder(COMPOSABLE).build())))
                .addCode(
                    CodeBlock.builder()
                        .beginControlFlow("%T(%M.%M().%M(index))", COLUMN, SPELL_ITEM_CARD_STYLE, TO_MODIFIER, ID)
                        .beginControlFlow("%T(%T.%M().%M(%T.Pointer).%M { onToggle() }, verticalAlignment = %T.CenterVertically, horizontalArrangement = %T.SpaceBetween)", ROW, MODIFIER, FILL_MAX_WIDTH, CURSOR_MOD, CURSOR, ON_CLICK, ALIGNMENT, ARRANGEMENT)
                        .beginControlFlow("%T(%M.%M().%M())", DIV, SPELL_HEADER_CONTAINER_STYLE, TO_MODIFIER, TO_ATTRS)
                        .addSpellThumbnail()
                        .beginControlFlow("%T(%T.%M(0.25.%M).%M(1f))", COLUMN, MODIFIER, GAP, CSS_REM, FLEX_GROW)
                        .beginControlFlow("%T(\"/spell-\" + index, modifier = %T.%M { it.stopPropagation() })", LINK, MODIFIER, ON_CLICK)
                        .addStatement("val nameSize = if (expanded) 2.%M else 1.2.%M", CSS_REM, CSS_REM)
                        .addStatement("%T(name, %T.%M(nameSize).%M(700))", SPAN_TEXT, MODIFIER, FONT_SIZE, FONT_WEIGHT)
                        .endControlFlow()
                        .addStatement("if (expanded) %T(subtitle, %T.%M(%T.Italic).%M(0.9.%M))", SPAN_TEXT, MODIFIER, FONT_STYLE, FONT_STYLE_ENUM, FONT_SIZE, CSS_REM)
                        .addStatement("%T(veldekar, %T.%M(0.9.%M))", SPAN_TEXT, MODIFIER, FONT_SIZE, CSS_REM)
                        .endControlFlow()
                        .endControlFlow()
                        .addStatement("if (expanded) %T() else %T()", ARROW_UP_ICON, ARROW_DOWN_ICON)
                        .endControlFlow()
                        .beginControlFlow("if (expanded)")
                        .beginControlFlow("%T(%T.%M().%M(top = 1.%M))", COLUMN, MODIFIER, FILL_MAX_WIDTH, PADDING, CSS_REM)
                        .beginControlFlow("%T(%T.%M().%M(0.75.%M))", COLUMN, MODIFIER, FILL_MAX_WIDTH, GAP, CSS_REM)
                        .addStatement("metadata()")
                        .beginControlFlow("%T(%T.%M().%M(top = 0.5.%M))", COLUMN, MODIFIER, FILL_MAX_WIDTH, PADDING, CSS_REM)
                        .addStatement("content()")
                        .endControlFlow()
                        .endControlFlow()
                        .endControlFlow()
                        .endControlFlow()
                        .endControlFlow()
                        .build()
                )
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
                        .beginControlFlow("%T(%T.%M().%M(2.%M).%M(1.%M))", COLUMN, MODIFIER, FILL_MAX_WIDTH, PADDING, CSS_REM, GAP, CSS_REM)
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
                            "%T(path = %S, variant = %M.then(%M), modifier = %T.%M(%T.Flex).%M(%T.Center).%M(%S))",
                            LINK,
                            "/spells#${srdSpell.index}",
                            UNDECORATED_LINK_VARIANT,
                            UNCOLORED_LINK_VARIANT,
                            MODIFIER,
                            DISPLAY_MOD,
                            DISPLAY_STYLE,
                            ALIGN_ITEMS_MOD,
                            ALIGN_ITEMS,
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
                        .beginControlFlow("%T(onClick = { if (expandedSpells.size == allIndices.size) expandedSpells = emptySet() else expandedSpells = allIndices })", BUTTON)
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

    private fun CodeBlock.Builder.addSpellThumbnail(): CodeBlock.Builder = apply {
        beginControlFlow("if (image.isNotEmpty())")
        addStatement("val imgSrc = if (image.startsWith(\"/\")) image else \"/\" + image")
        beginControlFlow(
            "%M(onOpen = onImageContextMenu, modifier = %M.%M(), contentAlignment = %T.BottomEnd)",
            IMAGE_CONTEXT_MENU_TARGET,
            SPELL_IMAGE_STYLE,
            TO_MODIFIER,
            ALIGNMENT,
        )
        addStatement(
            "%T(src = imgSrc, width = imageWidth, height = imageHeight, eager = eagerImage, highPriority = highPriorityImage, modifier = %M.%M())",
            LAZY_IMG,
            SPELL_IMAGE_ELEMENT_STYLE,
            TO_MODIFIER,
        )
        beginControlFlow("if (isAiImage)")
        add("%T(\n", SPAN_TEXT)
        indent()
        add("\"✨\",\n")
        add(
            "modifier = %T.%M(true).%M(2.4.%M).%M(bottom = (-0.65).%M, right = 0.%M).%M {\n",
            MODIFIER,
            ARIA_HIDDEN,
            FONT_SIZE,
            CSS_REM,
            MARGIN,
            CSS_REM,
            CSS_REM,
            STYLE_MODIFIER,
        )
        indent()
        add("property(\"text-shadow\", \"0 0 2px black, 0 0 2px black, 0 0 2px black, 0 0 2px black\")\n")
        unindent()
        add("}\n")
        unindent()
        add(")\n")
        endControlFlow()
        endControlFlow()
        endControlFlow()
    }

    private fun String.capitalize() = replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    private fun String.toCamelCase() = split("-").joinToString("") { it.capitalize() }
}
