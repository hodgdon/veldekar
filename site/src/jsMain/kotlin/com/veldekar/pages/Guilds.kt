package com.veldekar.pages

import androidx.compose.runtime.Composable
import com.varabyte.kobweb.compose.css.AlignItems
import com.varabyte.kobweb.compose.css.FontWeight
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.graphics.Colors
import com.varabyte.kobweb.compose.ui.modifiers.alignItems
import com.varabyte.kobweb.compose.ui.modifiers.ariaHidden
import com.varabyte.kobweb.compose.ui.modifiers.backgroundColor
import com.varabyte.kobweb.compose.ui.modifiers.border
import com.varabyte.kobweb.compose.ui.modifiers.borderBottom
import com.varabyte.kobweb.compose.ui.modifiers.borderRadius
import com.varabyte.kobweb.compose.ui.modifiers.color
import com.varabyte.kobweb.compose.ui.modifiers.display
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.flexDirection
import com.varabyte.kobweb.compose.ui.modifiers.fontSize
import com.varabyte.kobweb.compose.ui.modifiers.fontWeight
import com.varabyte.kobweb.compose.ui.modifiers.gap
import com.varabyte.kobweb.compose.ui.modifiers.lineHeight
import com.varabyte.kobweb.compose.ui.modifiers.margin
import com.varabyte.kobweb.compose.ui.modifiers.padding
import com.varabyte.kobweb.compose.ui.styleModifier
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.data.add
import com.varabyte.kobweb.core.init.InitRoute
import com.varabyte.kobweb.core.init.InitRouteContext
import com.varabyte.kobweb.core.layout.Layout
import com.varabyte.kobweb.silk.components.navigation.Link
import com.varabyte.kobweb.silk.style.CssStyle
import com.varabyte.kobweb.silk.style.breakpoint.Breakpoint
import com.varabyte.kobweb.silk.style.toAttrs
import com.varabyte.kobweb.silk.style.toModifier
import com.varabyte.kobweb.silk.theme.colors.palette.color
import com.varabyte.kobweb.silk.theme.colors.palette.toPalette
import com.veldekar.components.layouts.PageLayoutData
import com.veldekar.data.LoreData
import com.veldekar.toSitePalette
import org.jetbrains.compose.web.css.CSSMediaQuery
import org.jetbrains.compose.web.css.DisplayStyle
import org.jetbrains.compose.web.css.FlexDirection
import org.jetbrains.compose.web.css.LineStyle
import org.jetbrains.compose.web.css.StylePropertyValue
import org.jetbrains.compose.web.css.cssRem
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val GUILDS_DESKTOP_COLUMNS = "minmax(180px, 1.1fr) minmax(130px, 0.85fr) minmax(240px, 2fr)"

private fun guildSectionIcon(sectionId: String): String = when (sectionId) {
    "magic-guilds" -> "🔮"
    "fighter-guilds" -> "⚔️"
    "thief-guilds" -> "🗡️"
    "trade-guilds" -> "⚖️"
    else -> ""
}

val GuildListStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .display(DisplayStyle.Flex)
            .flexDirection(FlexDirection.Column)
            .margin(top = 0.5.cssRem, bottom = 2.cssRem)
    }

    // Override MarkdownStyle's large h2 sizing so section subheaders fit cleanly as table/list bands.
    cssRule("h2.guild-section-heading") {
        Modifier
            .display(DisplayStyle.Flex)
            .alignItems(AlignItems.Center)
            .gap(0.5.cssRem)
            .fontSize(1.15.cssRem)
            .fontWeight(FontWeight.Bold)
            .lineHeight(1.3)
            .backgroundColor(colorMode.toSitePalette().nearBackground)
            .borderRadius(8.px)
            .padding(topBottom = 0.55.cssRem, leftRight = 0.75.cssRem)
            .margin(top = 1.25.cssRem, bottom = 0.25.cssRem)
    }

    cssRule(CSSMediaQuery.MediaFeature("min-width", StylePropertyValue("48rem")), "h2.guild-section-heading") {
        Modifier
            .fontSize(1.15.cssRem)
            .borderRadius(0.px)
            .borderBottom(1.px, LineStyle.Solid, colorMode.toPalette().color.toRgb().copyf(alpha = 0.15f))
            .padding(topBottom = 0.65.cssRem, leftRight = 0.75.cssRem)
            .margin(top = 1.cssRem, bottom = 0.cssRem)
    }
}

val GuildsHeaderRowStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .display(DisplayStyle.None)
            .borderBottom(2.px, LineStyle.Solid, colorMode.toPalette().color.toRgb().copyf(alpha = 0.2f))
            .fontWeight(FontWeight.Bold)
            .styleModifier {
                property("grid-template-columns", GUILDS_DESKTOP_COLUMNS)
            }
    }
    Breakpoint.MD {
        Modifier.display(DisplayStyle.Grid)
    }
    cssRule(" > div") {
        Modifier.padding(0.75.cssRem)
    }
}

val GuildRowStyle = CssStyle {
    val borderColor = colorMode.toPalette().color.toRgb().copyf(alpha = 0.12f)
    base {
        Modifier
            .fillMaxWidth()
            .display(DisplayStyle.Grid)
            .alignItems(AlignItems.Baseline)
            .gap(rowGap = 0.25.cssRem, columnGap = 0.75.cssRem)
            .padding(topBottom = 0.75.cssRem, leftRight = 0.25.cssRem)
            .borderBottom(1.px, LineStyle.Solid, borderColor)
            .styleModifier {
                property("grid-template-columns", "minmax(0, 1fr) auto")
            }
    }
    Breakpoint.MD {
        Modifier
            .gap(0.px)
            .padding(0.px)
            .borderBottom(1.px, LineStyle.Solid, colorMode.toPalette().color.toRgb().copyf(alpha = 0.1f))
            .styleModifier {
                property("grid-template-columns", GUILDS_DESKTOP_COLUMNS)
            }
    }
}

val GuildEvenRowStyle = CssStyle {
    Breakpoint.MD {
        Modifier.backgroundColor(colorMode.toPalette().color.toRgb().copyf(alpha = 0.05f))
    }
}

val GuildOddRowStyle = CssStyle {
    Breakpoint.MD {
        Modifier.backgroundColor(Colors.Transparent)
    }
}

val GuildNameCellStyle = CssStyle {
    base {
        Modifier
            .fontSize(1.05.cssRem)
            .fontWeight(FontWeight.SemiBold)
            .lineHeight(1.35)
            .styleModifier {
                property("grid-column", "1")
                property("grid-row", "1")
            }
    }
    Breakpoint.MD {
        Modifier
            .padding(0.75.cssRem)
            .fontSize(1.cssRem)
            .fontWeight(FontWeight.Normal)
            .lineHeight(1.5)
    }
}

val GuildSpecialtyCellStyle = CssStyle {
    val palette = colorMode.toSitePalette()
    val textColor = colorMode.toPalette().color.toRgb()
    base {
        Modifier
            .fontSize(0.8.cssRem)
            .padding(topBottom = 0.15.cssRem, leftRight = 0.55.cssRem)
            .borderRadius(999.px)
            .backgroundColor(palette.nearBackground)
            .border(1.px, LineStyle.Solid, textColor.copyf(alpha = 0.15f))
            .styleModifier {
                property("grid-column", "2")
                property("grid-row", "1")
                property("white-space", "nowrap")
            }
    }
    Breakpoint.MD {
        Modifier
            .padding(0.75.cssRem)
            .fontSize(1.cssRem)
            .borderRadius(0.px)
            .backgroundColor(Colors.Transparent)
            .border(0.px)
    }
}

val GuildEmptySpecialtyCellStyle = CssStyle {
    base {
        Modifier.display(DisplayStyle.None)
    }
    Breakpoint.MD {
        Modifier
            .display(DisplayStyle.Block)
            .padding(0.75.cssRem)
            .color(colorMode.toPalette().color.toRgb().copyf(alpha = 0.4f))
            .styleModifier {
                property("grid-column", "2")
                property("grid-row", "1")
            }
    }
}

val GuildHeadquartersCellStyle = CssStyle {
    base {
        Modifier
            .fontSize(0.92.cssRem)
            .lineHeight(1.55)
            .styleModifier {
                property("grid-column", "1 / -1")
                property("grid-row", "2")
            }
    }
    Breakpoint.MD {
        Modifier
            .padding(0.75.cssRem)
            .fontSize(1.cssRem)
            .lineHeight(1.5)
            .styleModifier {
                property("grid-column", "3")
                property("grid-row", "1")
            }
    }
}

@InitRoute
fun initGuildsPage(ctx: InitRouteContext) {
    ctx.data.add(
        PageLayoutData(
            title = "Guilds",
            ogTitle = "Veldekar - Guilds",
            ogDescription = "Explore the Magic, Fighter, Thief, and Trade guilds of Veldekar and their headquarters across the realm.",
            ogImage = "ai/guilds-preview.webp",
            ogImageWidth = 1200,
            ogImageHeight = 630,
            ogImageAlt = "Illustration of the Magic, Fighter, Thief, and Trade guilds of Veldekar",
        )
    )
}

@Page
@Layout(".components.layouts.LoreMarkdownLayout")
@Composable
fun GuildsPage() {
    Div(GuildListStyle.toAttrs()) {
        Div(GuildsHeaderRowStyle.toAttrs()) {
            Div { Text("Name") }
            Div { Text("Specialty") }
            Div { Text("Headquarters") }
        }

        LoreData.guildSections.forEach { section ->
            val icon = guildSectionIcon(section.id)
            H2(attrs = {
                id(section.id)
                classes("guild-section-heading")
            }) {
                if (icon.isNotEmpty()) {
                    Span(Modifier.ariaHidden(true).toAttrs()) {
                        Text(icon)
                    }
                }
                Text(section.heading)
            }

            section.guilds.forEachIndexed { index, guild ->
                val stripeModifier = if (index % 2 == 1) GuildEvenRowStyle.toModifier() else GuildOddRowStyle.toModifier()
                val specialtyText = guild.specialty?.takeIf { it.isNotBlank() }

                Div(GuildRowStyle.toModifier().then(stripeModifier).toAttrs()) {
                    Div(GuildNameCellStyle.toAttrs()) {
                        Text(guild.name)
                    }

                    if (specialtyText != null) {
                        Div(GuildSpecialtyCellStyle.toAttrs()) {
                            Text(specialtyText)
                        }
                    } else {
                        Div(GuildEmptySpecialtyCellStyle.toAttrs()) {
                            Text("—")
                        }
                    }

                    Div(GuildHeadquartersCellStyle.toAttrs()) {
                        guild.headquarters.forEachIndexed { segIndex, segment ->
                            if (segIndex > 0) {
                                Text(", ")
                            }
                            if (segment.mapHref != null) {
                                Link(segment.mapHref) {
                                    Text(segment.text)
                                }
                            } else {
                                Text(segment.text)
                            }
                        }
                    }
                }
            }
        }
    }
}
