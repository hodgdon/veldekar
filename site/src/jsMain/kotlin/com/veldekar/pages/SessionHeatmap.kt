package com.veldekar.pages

import androidx.compose.runtime.Composable
import com.varabyte.kobweb.compose.css.AlignItems
import com.varabyte.kobweb.compose.css.FontWeight
import com.varabyte.kobweb.compose.css.JustifyContent
import com.varabyte.kobweb.compose.css.TextAlign
import com.varabyte.kobweb.compose.foundation.layout.Column
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.graphics.Color
import com.varabyte.kobweb.compose.ui.graphics.Colors
import com.varabyte.kobweb.compose.ui.modifiers.alignItems
import com.varabyte.kobweb.compose.ui.modifiers.ariaLabel
import com.varabyte.kobweb.compose.ui.modifiers.backgroundColor
import com.varabyte.kobweb.compose.ui.modifiers.borderRadius
import com.varabyte.kobweb.compose.ui.modifiers.color
import com.varabyte.kobweb.compose.ui.modifiers.display
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.fontSize
import com.varabyte.kobweb.compose.ui.modifiers.fontWeight
import com.varabyte.kobweb.compose.ui.modifiers.gap
import com.varabyte.kobweb.compose.ui.modifiers.justifyContent
import com.varabyte.kobweb.compose.ui.modifiers.lineHeight
import com.varabyte.kobweb.compose.ui.modifiers.maxWidth
import com.varabyte.kobweb.compose.ui.modifiers.minHeight
import com.varabyte.kobweb.compose.ui.modifiers.padding
import com.varabyte.kobweb.compose.ui.modifiers.textAlign
import com.varabyte.kobweb.compose.ui.modifiers.title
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
import com.veldekar.HeadlineTextStyle
import com.veldekar.charts.ChartResources
import com.veldekar.charts.SessionYearData
import com.veldekar.components.layouts.PageLayoutData
import org.jetbrains.compose.web.css.DisplayStyle
import org.jetbrains.compose.web.css.cssRem
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

val HeatmapGridStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .maxWidth(800.px)
            .display(DisplayStyle.Grid)
            .gap(4.px)
            .styleModifier {
                property("grid-template-columns", "auto repeat(4, minmax(0, 1fr))")
            }
    }
    Breakpoint.MD {
        Modifier.gap(6.px)
    }
}

val HeatmapHeaderCellStyle = CssStyle {
    base {
        Modifier
            .display(DisplayStyle.Flex)
            .alignItems(AlignItems.FlexEnd)
            .justifyContent(JustifyContent.Center)
            .fontWeight(FontWeight.Bold)
            .fontSize(0.9.cssRem)
            .padding(top = 4.px, right = 2.px, bottom = 6.px, left = 2.px)
    }
    Breakpoint.SM {
        Modifier
            .alignItems(AlignItems.Center)
            .justifyContent(JustifyContent.FlexStart)
            .fontSize(0.95.cssRem)
            .padding(8.px)
    }
}

val HeatmapSeasonHeaderCellStyle = CssStyle {
    base {
        Modifier
            .display(DisplayStyle.Flex)
            .alignItems(AlignItems.FlexEnd)
            .justifyContent(JustifyContent.Center)
            .fontWeight(FontWeight.Bold)
            .fontSize(0.9.cssRem)
            .padding(top = 4.px, right = 2.px, bottom = 6.px, left = 2.px)
    }
    Breakpoint.SM {
        Modifier
            .alignItems(AlignItems.Center)
            .fontSize(0.95.cssRem)
            .padding(8.px)
    }
}

val HeatmapHeaderLabelStyle = CssStyle {
    base {
        Modifier
            .lineHeight(1.1)
            .styleModifier {
                property("writing-mode", "vertical-rl")
                property("transform", "rotate(180deg)")
                property("white-space", "nowrap")
            }
    }
    Breakpoint.SM {
        Modifier.styleModifier {
            property("writing-mode", "horizontal-tb")
            property("transform", "none")
        }
    }
}

val HeatmapYearCellStyle = CssStyle {
    base {
        Modifier
            .fontWeight(FontWeight.Bold)
            .fontSize(0.9.cssRem)
            .padding(topBottom = 6.px, leftRight = 4.px)
            .display(DisplayStyle.Flex)
            .alignItems(AlignItems.Center)
    }
    Breakpoint.SM {
        Modifier
            .fontSize(1.cssRem)
            .padding(8.px)
    }
}

val HeatmapDataCellStyle = CssStyle {
    base {
        Modifier
            .padding(topBottom = 6.px, leftRight = 4.px)
            .textAlign(TextAlign.Center)
            .borderRadius(4.px)
            .minHeight(40.px)
            .fontSize(0.95.cssRem)
            .display(DisplayStyle.Flex)
            .alignItems(AlignItems.Center)
            .justifyContent(JustifyContent.Center)
    }
    Breakpoint.SM {
        Modifier
            .padding(8.px)
            .fontSize(1.cssRem)
    }
}

@InitRoute
fun initSessionHeatmapPage(ctx: InitRouteContext) {
    ctx.data.add(
        PageLayoutData(
            title = "Session Heatmap",
            ogTitle = "Veldekar Session Heatmap",
            ogDescription = "Grid displaying the density of D&D sessions played across years and seasons.",
            ogImage = "images/session-heatmap-preview.webp",
            ogImageWidth = 1200,
            ogImageHeight = 630,
            ogImageAlt = "Heatmap showing session density"
        )
    )
}

@Page
@Layout(".components.layouts.PageLayout")
@Composable
fun SessionHeatmapPage() {
    val chartDataList = ChartResources.sessionsByYear()

    Column(Modifier.fillMaxWidth().padding(topBottom = 1.cssRem).gap(2.cssRem)) {
        Column(Modifier.fillMaxWidth().gap(1.cssRem)) {
            H1(HeadlineTextStyle.toAttrs()) {
                Text("Sessions per Season Heatmap")
            }
            HeatmapGrid(chartDataList)
        }
    }
}

@Composable
fun HeatmapGrid(data: List<SessionYearData>) {
    val maxCount = data.maxOfOrNull @Suppress("DestructuringDeclaration") {
        maxOf(it.winter, it.spring, it.summer, it.fall)
    } ?: 1
    val seasons = listOf("Winter", "Spring", "Summer", "Fall")

    Div(HeatmapGridStyle.toAttrs()) {
        Div(
            HeatmapHeaderCellStyle.toAttrs {
                attr("aria-label", "Year")
                attr("title", "Year")
            }
        ) {
            Span(HeatmapHeaderLabelStyle.toAttrs()) { Text("Year") }
        }
        seasons.forEach { season ->
            Div(
                HeatmapSeasonHeaderCellStyle.toAttrs {
                    attr("aria-label", season)
                    attr("title", season)
                }
            ) {
                Span(HeatmapHeaderLabelStyle.toAttrs()) { Text(season) }
            }
        }

        data.forEach { (val year, val winter, val spring, val summer, val fall) ->
            Div(HeatmapYearCellStyle.toAttrs()) {
                Text("$year")
            }
            HeatmapCell(winter, maxCount, "Winter $year")
            HeatmapCell(spring, maxCount, "Spring $year")
            HeatmapCell(summer, maxCount, "Summer $year")
            HeatmapCell(fall, maxCount, "Fall $year")
        }
    }
}

@Composable
fun HeatmapCell(count: Int, maxCount: Int, seasonLabel: String) {
    val colorMode = ColorMode.current
    val intensity = if (count == 0) 0.05f else (0.2 + (0.8 * (count.toDouble() / maxCount.toDouble()))).toFloat()
    val textColor = if (colorMode.isDark || intensity > 0.8f) Colors.White else Colors.Black

    Div(
        HeatmapDataCellStyle.toModifier()
            .backgroundColor(Color.rgb(29, 78, 216).copyf(alpha = intensity))
            .color(textColor)
            .ariaLabel("$seasonLabel: $count sessions")
            .title("$seasonLabel: $count sessions")
            .toAttrs()
    ) {
        Text(if (count > 0) count.toString() else "-")
    }
}
