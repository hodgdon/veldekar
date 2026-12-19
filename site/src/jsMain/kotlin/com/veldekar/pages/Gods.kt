package com.veldekar.pages

import androidx.compose.runtime.Composable
import com.varabyte.kobweb.compose.css.AlignItems
import com.varabyte.kobweb.compose.css.FontWeight
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.graphics.Color
import com.varabyte.kobweb.compose.ui.graphics.Colors
import com.varabyte.kobweb.compose.ui.modifiers.alignItems
import com.varabyte.kobweb.compose.ui.modifiers.ariaHidden
import com.varabyte.kobweb.compose.ui.modifiers.backgroundColor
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
import com.varabyte.kobweb.silk.style.CssStyle
import com.varabyte.kobweb.silk.style.breakpoint.Breakpoint
import com.varabyte.kobweb.silk.style.toAttrs
import com.varabyte.kobweb.silk.style.toModifier
import com.varabyte.kobweb.silk.theme.colors.ColorMode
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

private const val GODS_DESKTOP_COLUMNS = "minmax(160px, 1fr) minmax(280px, 2.5fr)"

private fun alignmentIcon(alignment: String): String = when (alignment.lowercase()) {
    "good" -> "😇"
    "evil" -> "😈"
    "neutral" -> "☯️"
    else -> ""
}

private fun alignmentAccentColor(alignment: String, colorMode: ColorMode): Color = when (alignment.lowercase()) {
    "good" -> if (colorMode.isDark) Color.rgb(0x60A5FA) else Color.rgb(0x2563EB)
    "evil" -> if (colorMode.isDark) Color.rgb(0xF87171) else Color.rgb(0xDC2626)
    "neutral" -> if (colorMode.isDark) Color.rgb(0x2DD4BF) else Color.rgb(0x0D9488)
    else -> colorMode.toPalette().color
}

val GodsListStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .display(DisplayStyle.Flex)
            .flexDirection(FlexDirection.Column)
            .margin(top = 0.5.cssRem, bottom = 2.cssRem)
    }

    // Override MarkdownStyle's large h2 sizing so alignment subheaders fit cleanly as table/list bands.
    cssRule("h2.god-section-heading") {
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

    cssRule(CSSMediaQuery.MediaFeature("min-width", StylePropertyValue("48rem")), "h2.god-section-heading") {
        Modifier
            .fontSize(1.15.cssRem)
            .borderRadius(0.px)
            .padding(topBottom = 0.65.cssRem, leftRight = 0.75.cssRem)
            .margin(top = 1.cssRem, bottom = 0.cssRem)
    }
}

val GodsHeaderRowStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .display(DisplayStyle.None)
            .borderBottom(2.px, LineStyle.Solid, colorMode.toPalette().color.toRgb().copyf(alpha = 0.2f))
            .fontWeight(FontWeight.Bold)
            .styleModifier {
                property("grid-template-columns", GODS_DESKTOP_COLUMNS)
            }
    }
    Breakpoint.MD {
        Modifier.display(DisplayStyle.Grid)
    }
    cssRule(" > div") {
        Modifier.padding(0.75.cssRem)
    }
}

val GodRowStyle = CssStyle {
    val borderColor = colorMode.toPalette().color.toRgb().copyf(alpha = 0.12f)
    base {
        Modifier
            .fillMaxWidth()
            .display(DisplayStyle.Flex)
            .flexDirection(FlexDirection.Column)
            .gap(0.15.cssRem)
            .padding(topBottom = 0.75.cssRem, leftRight = 0.25.cssRem)
            .borderBottom(1.px, LineStyle.Solid, borderColor)
    }
    Breakpoint.MD {
        Modifier
            .display(DisplayStyle.Grid)
            .alignItems(AlignItems.Baseline)
            .gap(0.px)
            .padding(0.px)
            .borderBottom(1.px, LineStyle.Solid, colorMode.toPalette().color.toRgb().copyf(alpha = 0.1f))
            .styleModifier {
                property("grid-template-columns", GODS_DESKTOP_COLUMNS)
            }
    }
}

val GodEvenRowStyle = CssStyle {
    Breakpoint.MD {
        Modifier.backgroundColor(colorMode.toPalette().color.toRgb().copyf(alpha = 0.05f))
    }
}

val GodOddRowStyle = CssStyle {
    Breakpoint.MD {
        Modifier.backgroundColor(Colors.Transparent)
    }
}

val GodNameCellStyle = CssStyle {
    base {
        Modifier
            .fontSize(1.05.cssRem)
            .fontWeight(FontWeight.SemiBold)
            .lineHeight(1.35)
    }
    Breakpoint.MD {
        Modifier
            .padding(0.75.cssRem)
            .fontSize(1.cssRem)
            .fontWeight(FontWeight.Normal)
            .lineHeight(1.5)
    }
}

val GodTitleCellStyle = CssStyle {
    base {
        Modifier
            .fontSize(0.95.cssRem)
            .color(colorMode.toPalette().color.toRgb().copyf(alpha = 0.88f))
            .lineHeight(1.4)
    }
    Breakpoint.MD {
        Modifier
            .padding(0.75.cssRem)
            .fontSize(1.cssRem)
            .color(colorMode.toPalette().color)
            .lineHeight(1.5)
    }
}

@InitRoute
fun initGodsPage(ctx: InitRouteContext) {
    ctx.data.add(
        PageLayoutData(
            title = "Gods",
            ogTitle = "Veldekar - Pantheon of Gods",
            ogDescription = "Explore the pantheon of deities and alignments worshipped across the world of Veldekar.",
            ogImage = "ai/gods-preview.webp",
            ogImageWidth = 1200,
            ogImageHeight = 630,
            ogImageAlt = "Mythic illustration of the pantheon of Veldekar's gods across good, neutral, and evil alignments",
        )
    )
}

@Page
@Layout(".components.layouts.LoreMarkdownLayout")
@Composable
fun GodsPage() {
    val colorMode = ColorMode.current
    val groupedGods = LoreData.godRows.groupBy { it.alignment }

    Div(GodsListStyle.toAttrs()) {
        Div(GodsHeaderRowStyle.toAttrs()) {
            Div { Text("Name") }
            Div { Text("Title") }
        }

        groupedGods.forEach { [alignment, gods] ->
            val icon = alignmentIcon(alignment)
            val accentColor = alignmentAccentColor(alignment, colorMode)

            H2(
                attrs = Modifier
                    .borderBottom(2.px, LineStyle.Solid, accentColor)
                    .toAttrs {
                        id(alignment.lowercase())
                        classes("god-section-heading")
                    }
            ) {
                if (icon.isNotEmpty()) {
                    Span(Modifier.ariaHidden(true).toAttrs()) {
                        Text(icon)
                    }
                }
                Text(alignment)
            }

            gods.forEachIndexed { index, (val name, val title) ->
                val stripeModifier = if (index % 2 == 1) GodEvenRowStyle.toModifier() else GodOddRowStyle.toModifier()
                Div(GodRowStyle.toModifier().then(stripeModifier).toAttrs()) {
                    Div(GodNameCellStyle.toAttrs()) {
                        Text(name)
                    }
                    Div(GodTitleCellStyle.toAttrs()) {
                        Text(title)
                    }
                }
            }
        }
    }
}
