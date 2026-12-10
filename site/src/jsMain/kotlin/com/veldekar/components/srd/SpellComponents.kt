package com.veldekar.components.srd

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.varabyte.kobweb.compose.css.Cursor
import com.varabyte.kobweb.compose.css.FontStyle
import com.varabyte.kobweb.compose.foundation.layout.Column
import com.varabyte.kobweb.compose.foundation.layout.Row
import com.varabyte.kobweb.compose.ui.Alignment
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.ariaHidden
import com.varabyte.kobweb.compose.ui.modifiers.cursor
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.flexGrow
import com.varabyte.kobweb.compose.ui.modifiers.fontSize
import com.varabyte.kobweb.compose.ui.modifiers.fontStyle
import com.varabyte.kobweb.compose.ui.modifiers.fontWeight
import com.varabyte.kobweb.compose.ui.modifiers.gap
import com.varabyte.kobweb.compose.ui.modifiers.id
import com.varabyte.kobweb.compose.ui.modifiers.margin
import com.varabyte.kobweb.compose.ui.modifiers.minWidth
import com.varabyte.kobweb.compose.ui.modifiers.onClick
import com.varabyte.kobweb.compose.ui.modifiers.padding
import com.varabyte.kobweb.compose.ui.modifiers.position
import com.varabyte.kobweb.compose.ui.modifiers.zIndex
import com.varabyte.kobweb.compose.ui.styleModifier
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.core.rememberPageContext
import com.varabyte.kobweb.navigation.OpenLinkStrategy
import com.varabyte.kobweb.silk.components.icons.InfoIcon
import com.varabyte.kobweb.silk.components.layout.SimpleGrid
import com.varabyte.kobweb.silk.components.layout.Surface
import com.varabyte.kobweb.silk.components.layout.numColumns
import com.varabyte.kobweb.silk.components.navigation.Link
import com.varabyte.kobweb.silk.components.text.SpanText
import com.varabyte.kobweb.silk.style.breakpoint.Breakpoint
import com.varabyte.kobweb.silk.style.breakpoint.displayIfAtLeast
import com.varabyte.kobweb.silk.style.toModifier
import com.veldekar.HeadlineTextStyle
import com.veldekar.components.widgets.ImageContextMenu
import com.veldekar.components.widgets.ImageContextMenuState
import com.veldekar.components.widgets.ImageContextMenuTarget
import com.veldekar.components.widgets.ImageContextMenuTrigger
import com.veldekar.components.widgets.ImageMenuItem
import com.veldekar.components.widgets.LazyImg
import kotlinx.browser.window
import org.jetbrains.compose.web.css.Position
import org.jetbrains.compose.web.css.cssRem
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1

private fun isDesktopBreakpoint(): Boolean = window.matchMedia("(min-width: 48rem)").matches

@Composable
fun LabeledData(label: String, data: String, modifier: Modifier = Modifier) {
    Row(modifier.gap(0.5.cssRem)) {
        SpanText("$label:", Modifier.fontWeight(700))
        SpanText(data)
    }
}

@Composable
@Suppress("UnusedParameter")
fun SpellMetadata(
    spellIndex: String,
    castingTime: String,
    range: String,
    components: List<SpellComponent>,
    material: String?,
    duration: String,
    damageBase: String?,
    damageScaling: Map<String, String>?,
    savingThrow: String?,
    aoe: String?,
    concentration: Boolean,
    damageLabel: String = "Damage",
) {
    var componentsExpanded by remember { mutableStateOf(false) }
    var damageExpanded by remember { mutableStateOf(false) }
    Surface(SpellMetadataCardStyle.toModifier()) {
        SimpleGrid(numColumns(base = 1, md = 2), Modifier.fillMaxWidth().gap(0.5.cssRem)) {
            LabeledData("Casting Time", castingTime)
            LabeledData("Range", range)
            Column(Modifier.fillMaxWidth().gap(0.25.cssRem)) {
                val compsText = components.joinToString(", ") { it.initial }
                Button(
                    attrs = SpellMetadataToggleButtonStyle.toModifier().toAttrs {
                        attr("type", "button")
                        attr("aria-expanded", componentsExpanded.toString())
                        attr("aria-label", "Toggle component definitions: $compsText")
                        onClick { componentsExpanded = !componentsExpanded }
                    }
                ) {
                    SpanText("Components:", Modifier.fontWeight(700))
                    SpanText(compsText)
                    InfoIcon(SpellMetadataInfoIconStyle.toModifier().ariaHidden(true))
                }
                if (componentsExpanded) {
                    Surface(SpellPopupCardStyle.toModifier()) {
                        Column(Modifier.gap(0.5.cssRem)) {
                            components.forEach { component ->
                                Column(Modifier.gap(0.25.cssRem)) {
                                    Row(Modifier.gap(0.px), verticalAlignment = Alignment.CenterVertically) {
                                        SpanText(component.initial, Modifier.fontWeight(700))
                                        SpanText(component.name.lowercase().drop(1))
                                    }
                                    SpanText(component.definition, Modifier.fontSize(0.8.cssRem))
                                }
                            }
                        }
                    }
                }
            }
            material?.let { LabeledData("Material", it) }
            LabeledData("Duration", duration)
            damageBase?.let { base ->
                val scaling = damageScaling?.takeIf { it.isNotEmpty() }
                if (scaling != null) {
                    Column(Modifier.fillMaxWidth().gap(0.25.cssRem)) {
                        Button(
                            attrs = SpellMetadataToggleButtonStyle.toModifier().toAttrs {
                                attr("type", "button")
                                attr("aria-expanded", damageExpanded.toString())
                                attr("aria-label", "Toggle $damageLabel scaling: $base")
                                onClick { damageExpanded = !damageExpanded }
                            }
                        ) {
                            SpanText("$damageLabel:", Modifier.fontWeight(700))
                            SpanText(base)
                            InfoIcon(SpellMetadataInfoIconStyle.toModifier().ariaHidden(true))
                        }
                        if (damageExpanded) {
                            Surface(SpellPopupCardStyle.toModifier()) {
                                SimpleGrid(numColumns(1), Modifier.gap(0.5.cssRem)) {
                                    scaling.entries.forEach { (level, dice) ->
                                        Row(Modifier.gap(0.5.cssRem)) {
                                            SpanText("$level:", Modifier.fontWeight(700))
                                            SpanText(dice)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LabeledData(damageLabel, base)
                }
            }
            savingThrow?.let { LabeledData("Saving Throw", it) }
            aoe?.let { LabeledData("AOE", it) }
            LabeledData("Concentration", if (concentration) "Yes" else "No")
        }
    }
}

@Composable
private fun SpellThumbnail(
    image: String,
    imageWidth: Int?,
    imageHeight: Int?,
    isAiImage: Boolean,
    eagerImage: Boolean,
    highPriorityImage: Boolean,
    onImageContextMenu: ((Double, Double, ImageContextMenuTrigger) -> Unit)?,
    modifier: Modifier = Modifier,
    onTap: ((metaOrCtrlKey: Boolean) -> Unit)? = null,
    onMiddleClick: (() -> Unit)? = null,
) {
    if (image.isNotEmpty()) {
        val imgSrc = if (image.startsWith("/")) image else "/$image"
        ImageContextMenuTarget(
            onOpen = onImageContextMenu,
            modifier = SpellImageStyle.toModifier().then(modifier),
            contentAlignment = Alignment.BottomEnd,
            onTap = onTap,
            onMiddleClick = onMiddleClick,
        ) {
            LazyImg(
                src = imgSrc,
                width = imageWidth,
                height = imageHeight,
                eager = eagerImage,
                highPriority = highPriorityImage,
                modifier = SpellImageElementStyle.toModifier(),
            )
            if (isAiImage) {
                SpanText(
                    "✨",
                    modifier = Modifier
                        .ariaHidden(true)
                        .fontSize(2.4.cssRem)
                        .margin(bottom = (-0.65).cssRem, right = 0.cssRem)
                        .styleModifier {
                            property(
                                "text-shadow",
                                "0 0 2px black, 0 0 2px black, 0 0 2px black, 0 0 2px black"
                            )
                        }
                )
            }
        }
    }
}

@Composable
fun SpellCardContent(
    name: String,
    subtitle: String,
    veldekar: String,
    image: String,
    fullImage: String = "",
    imageWidth: Int? = null,
    imageHeight: Int? = null,
    isAiImage: Boolean = false,
    eagerImage: Boolean = true,
    highPriorityImage: Boolean = true,
    headerExtra: (@Composable () -> Unit)?,
    metadata: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    var contextMenuState by remember { mutableStateOf<ImageContextMenuState?>(null) }
    val onImageContextMenu: ((Double, Double, ImageContextMenuTrigger) -> Unit)? =
        if (fullImage.isNotEmpty()) {
            { x, y, trigger ->
                contextMenuState = ImageContextMenuState(
                    x,
                    y,
                    listOf(ImageMenuItem(label = "Full Sized Image", url = fullImage)),
                    trigger,
                )
            }
        } else {
            null
        }
    Column(Modifier.fillMaxWidth().gap(1.cssRem)) {
        Div(SpellDetailHeaderStyle.toModifier().toAttrs()) {
            Div(SpellHeaderContainerStyle.toModifier().toAttrs()) {
                SpellThumbnail(
                    image = image,
                    imageWidth = imageWidth,
                    imageHeight = imageHeight,
                    isAiImage = isAiImage,
                    eagerImage = eagerImage,
                    highPriorityImage = highPriorityImage,
                    onImageContextMenu = onImageContextMenu,
                )
                Column(Modifier.gap(0.25.cssRem).flexGrow(1f).minWidth(0.px)) {
                    H1(HeadlineTextStyle.toModifier().fontSize(2.cssRem).margin(0.px).toAttrs()) {
                        SpanText(name)
                    }
                    SpanText(subtitle, Modifier.fontStyle(FontStyle.Italic).fontSize(0.9.cssRem))
                    SpanText(veldekar, Modifier.fontSize(0.9.cssRem))
                }
            }
            headerExtra?.invoke()
        }
        Column(Modifier.fillMaxWidth().gap(0.75.cssRem)) {
            metadata()
            Column(Modifier.fillMaxWidth().padding(top = 0.5.cssRem)) {
                content()
            }
        }
    }
    contextMenuState?.let { menuState ->
        ImageContextMenu(state = menuState, onClose = { contextMenuState = null })
    }
}

@Composable
fun SpellItem(
    name: String,
    subtitle: String,
    veldekar: String,
    image: String,
    imageWidth: Int? = null,
    imageHeight: Int? = null,
    isAiImage: Boolean = false,
    eagerImage: Boolean = false,
    highPriorityImage: Boolean = false,
    onImageContextMenu: ((Double, Double, ImageContextMenuTrigger) -> Unit)? = null,
    index: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    metadata: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val ctx = rememberPageContext()
    val spellPath = "/spell-$index"
    Column(SpellItemCardStyle.toModifier().id(index)) {
        Row(
            Modifier
                .fillMaxWidth()
                .cursor(Cursor.Pointer)
                .onClick {
                    if (isDesktopBreakpoint()) {
                        onToggle()
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Div(SpellHeaderContainerStyle.toModifier().toAttrs()) {
                SpellThumbnail(
                    image = image,
                    imageWidth = imageWidth,
                    imageHeight = imageHeight,
                    isAiImage = isAiImage,
                    eagerImage = eagerImage,
                    highPriorityImage = highPriorityImage,
                    onImageContextMenu = onImageContextMenu,
                    modifier = Modifier
                        .position(Position.Relative)
                        .zIndex(2)
                        .cursor(Cursor.Pointer),
                    onTap = { openInNewTab ->
                        if (!isDesktopBreakpoint()) {
                            ctx.router.navigateTo(
                                spellPath,
                                openInternalLinksStrategy = if (openInNewTab) {
                                    OpenLinkStrategy.IN_NEW_TAB
                                } else {
                                    OpenLinkStrategy.IN_PLACE
                                },
                            )
                        }
                    },
                    onMiddleClick = {
                        if (!isDesktopBreakpoint()) {
                            ctx.router.navigateTo(
                                spellPath,
                                openInternalLinksStrategy = OpenLinkStrategy.IN_NEW_TAB,
                            )
                        }
                    },
                )
                Column(Modifier.gap(0.25.cssRem).flexGrow(1f).minWidth(0.px)) {
                    Link(
                        spellPath,
                        modifier = SpellItemTitleLinkStyle.toModifier().onClick { it.stopPropagation() },
                    ) {
                        SpanText(
                            name,
                            if (expanded) {
                                SpellItemExpandedTitleTextStyle.toModifier()
                            } else {
                                SpellItemTitleTextStyle.toModifier()
                            },
                        )
                    }
                    if (expanded) {
                        SpanText(
                            subtitle,
                            Modifier
                                .fontStyle(FontStyle.Italic)
                                .fontSize(0.9.cssRem)
                                .displayIfAtLeast(Breakpoint.MD),
                        )
                    }
                    SpanText(veldekar, Modifier.fontSize(0.9.cssRem))
                }
            }
        }
        if (expanded) {
            Column(
                Modifier
                    .id("$index-details")
                    .fillMaxWidth()
                    .padding(top = 1.cssRem)
                    .displayIfAtLeast(Breakpoint.MD)
            ) {
                Column(Modifier.fillMaxWidth().gap(0.75.cssRem)) {
                    metadata()
                    Column(Modifier.fillMaxWidth().padding(top = 0.5.cssRem)) {
                        content()
                    }
                }
            }
        }
    }
}
