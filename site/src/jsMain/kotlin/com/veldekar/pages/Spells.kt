package com.veldekar.pages

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.varabyte.kobweb.compose.foundation.layout.Arrangement
import com.varabyte.kobweb.compose.foundation.layout.Column
import com.varabyte.kobweb.compose.foundation.layout.Row
import com.varabyte.kobweb.compose.ui.Alignment
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.ariaHidden
import com.varabyte.kobweb.compose.ui.modifiers.ariaLabel
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.fontSize
import com.varabyte.kobweb.compose.ui.modifiers.gap
import com.varabyte.kobweb.compose.ui.modifiers.padding
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.PageContext
import com.varabyte.kobweb.core.data.add
import com.varabyte.kobweb.core.init.InitRoute
import com.varabyte.kobweb.core.init.InitRouteContext
import com.varabyte.kobweb.core.rememberPageContext
import com.varabyte.kobweb.silk.components.forms.Button
import com.varabyte.kobweb.silk.components.icons.CloseIcon
import com.varabyte.kobweb.silk.components.navigation.Link
import com.varabyte.kobweb.silk.components.navigation.UncoloredLinkVariant
import com.varabyte.kobweb.silk.components.navigation.UndecoratedLinkVariant
import com.varabyte.kobweb.silk.components.text.SpanText
import com.varabyte.kobweb.silk.style.breakpoint.Breakpoint
import com.varabyte.kobweb.silk.style.breakpoint.displayIfAtLeast
import com.varabyte.kobweb.silk.style.toModifier
import com.veldekar.HeadlineTextStyle
import com.veldekar.components.layouts.PageLayout
import com.veldekar.components.layouts.PageLayoutData
import com.veldekar.components.srd.SpellCardContent
import com.veldekar.components.srd.SpellDetailCloseLinkStyle
import com.veldekar.components.srd.SpellDetailPageContainerStyle
import com.veldekar.components.srd.SpellItem
import com.veldekar.components.srd.SpellMetadata
import com.veldekar.components.srd.buildSpellImageMenuItems
import com.veldekar.components.widgets.ImageContextMenu
import com.veldekar.components.widgets.ImageContextMenuState
import com.veldekar.components.widgets.ImageContextMenuTrigger
import com.veldekar.components.widgets.RichBlocks
import com.veldekar.data.SpellRepository
import kotlinx.browser.document
import org.jetbrains.compose.web.css.cssRem
import org.jetbrains.compose.web.dom.H1

private const val EAGER_SPELL_IMAGE_COUNT = 3
private const val SPELL_OG_IMAGE_WIDTH = 1200
private const val SPELL_OG_IMAGE_HEIGHT = 630

@InitRoute
fun initSpellsPage(ctx: InitRouteContext) {
    ctx.data.add(
        PageLayoutData(
            title = "Spells",
            ogTitle = "Veldekar - Spells",
            ogDescription = "Spells of Veldekar — custom campaign lore, favorite spells of the heroes, and 5e SRD spell reference.",
            ogImage = "ai/spells-preview.webp",
            ogImageWidth = 1200,
            ogImageHeight = 630,
            ogImageAlt = "The spellcasters of Veldekar unleashing signature spells side-by-side",
            includeSrdAttribution = true,
        )
    )
}

@Page(routeOverride = "spells")
@Composable
fun SpellsPage() {
    val ctx = rememberPageContext()
    val spells = SpellRepository.spells
    val allIndices = remember(spells) { spells.map { spell -> spell.index }.toSet() }
    var expandedSpells by remember { mutableStateOf(setOf<String>()) }
    var contextMenuState by remember { mutableStateOf<ImageContextMenuState?>(null) }

    DisposableEffect(ctx.route.fragment) {
        val fragment = ctx.route.fragment
        if (!fragment.isNullOrEmpty()) {
            document.getElementById(fragment)?.asDynamic()?.scrollIntoView(
                js("({ behavior: 'instant', block: 'start' })")
            )
        }
        onDispose {}
    }

    PageLayout(ctx) {
        Column(Modifier.fillMaxWidth().padding(topBottom = 2.cssRem).gap(2.cssRem)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                H1(HeadlineTextStyle.toModifier().toAttrs()) {
                    SpanText("Spells")
                }
                Button(
                    onClick = {
                        expandedSpells = if (expandedSpells.size == allIndices.size) emptySet() else allIndices
                    },
                    modifier = Modifier.displayIfAtLeast(Breakpoint.MD),
                ) {
                    SpanText(if (expandedSpells.size == allIndices.size) "Collapse All" else "Expand All")
                }
            }

            Column(Modifier.fillMaxWidth().gap(1.cssRem)) {
                spells.forEachIndexed { idx, spell ->
                    val imageMenuItems = remember(spell) { buildSpellImageMenuItems(spell) }
                    val onImageContextMenu: (Double, Double, ImageContextMenuTrigger) -> Unit = remember(imageMenuItems) {
                        { x, y, trigger ->
                            contextMenuState = ImageContextMenuState(
                                x,
                                y,
                                imageMenuItems,
                                trigger,
                            )
                        }
                    }

                    SpellItem(
                        spell = spell,
                        eagerImage = idx < EAGER_SPELL_IMAGE_COUNT,
                        highPriorityImage = idx == 0,
                        onImageContextMenu = onImageContextMenu,
                        expanded = expandedSpells.contains(spell.index),
                        onToggle = {
                            expandedSpells = if (expandedSpells.contains(spell.index)) {
                                expandedSpells - spell.index
                            } else {
                                expandedSpells + spell.index
                            }
                        },
                        metadata = { SpellMetadata(spell) },
                    ) {
                        RichBlocks(SpellRepository.descriptionBlocks(spell.spellOrdinal))
                    }
                }
            }
        }

        contextMenuState?.let { menuState ->
            ImageContextMenu(state = menuState, onClose = { contextMenuState = null })
        }
    }
}

@Composable
fun SpellDetailPage(ctx: PageContext, spellOrdinal: Int) {
    val spell = SpellRepository.spells[spellOrdinal]
    val data = PageLayoutData(
        title = spell.name,
        ogTitle = spell.name,
        ogDescription = spell.veldekar,
        ogImage = spell.image,
        ogImageWidth = SPELL_OG_IMAGE_WIDTH,
        ogImageHeight = SPELL_OG_IMAGE_HEIGHT,
        ogImageAlt = "Illustration of the spell ${spell.name}",
        includeSrdAttribution = true,
        isModal = true,
    )
    PageLayout(ctx, data) {
        Column(SpellDetailPageContainerStyle.toModifier()) {
            SpellCardContent(
                spell = spell,
                headerExtra = {
                    Link(
                        path = "/spells#${spell.index}",
                        variant = UndecoratedLinkVariant.then(UncoloredLinkVariant),
                        modifier = SpellDetailCloseLinkStyle.toModifier().ariaLabel("Close and return to spells list"),
                    ) {
                        CloseIcon(Modifier.fontSize(1.5.cssRem).ariaHidden(true))
                    }
                },
                metadata = { SpellMetadata(spell) },
                content = { RichBlocks(SpellRepository.descriptionBlocks(spell.spellOrdinal)) },
            )
        }
    }
}
