package com.veldekar.pages

import androidx.compose.runtime.Composable
import com.varabyte.kobweb.compose.css.AlignItems
import com.varabyte.kobweb.compose.css.FontWeight
import com.varabyte.kobweb.compose.css.ObjectFit
import com.varabyte.kobweb.compose.css.Overflow
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.graphics.Color
import com.varabyte.kobweb.compose.ui.graphics.Colors
import com.varabyte.kobweb.compose.ui.modifiers.alignItems
import com.varabyte.kobweb.compose.ui.modifiers.ariaHidden
import com.varabyte.kobweb.compose.ui.modifiers.backgroundColor
import com.varabyte.kobweb.compose.ui.modifiers.border
import com.varabyte.kobweb.compose.ui.modifiers.borderBottom
import com.varabyte.kobweb.compose.ui.modifiers.borderRadius
import com.varabyte.kobweb.compose.ui.modifiers.borderTop
import com.varabyte.kobweb.compose.ui.modifiers.color
import com.varabyte.kobweb.compose.ui.modifiers.display
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxSize
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.flexDirection
import com.varabyte.kobweb.compose.ui.modifiers.fontSize
import com.varabyte.kobweb.compose.ui.modifiers.fontWeight
import com.varabyte.kobweb.compose.ui.modifiers.gap
import com.varabyte.kobweb.compose.ui.modifiers.height
import com.varabyte.kobweb.compose.ui.modifiers.lineHeight
import com.varabyte.kobweb.compose.ui.modifiers.margin
import com.varabyte.kobweb.compose.ui.modifiers.minWidth
import com.varabyte.kobweb.compose.ui.modifiers.objectFit
import com.varabyte.kobweb.compose.ui.modifiers.overflow
import com.varabyte.kobweb.compose.ui.modifiers.padding
import com.varabyte.kobweb.compose.ui.modifiers.title
import com.varabyte.kobweb.compose.ui.modifiers.width
import com.varabyte.kobweb.compose.ui.styleModifier
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.data.add
import com.varabyte.kobweb.core.init.InitRoute
import com.varabyte.kobweb.core.init.InitRouteContext
import com.varabyte.kobweb.core.layout.Layout
import com.varabyte.kobweb.navigation.BasePath
import com.varabyte.kobweb.silk.components.navigation.Link
import com.varabyte.kobweb.silk.components.navigation.UncoloredLinkVariant
import com.varabyte.kobweb.silk.components.navigation.UndecoratedLinkVariant
import com.varabyte.kobweb.silk.style.CssStyle
import com.varabyte.kobweb.silk.style.base
import com.varabyte.kobweb.silk.style.breakpoint.Breakpoint
import com.varabyte.kobweb.silk.style.toAttrs
import com.varabyte.kobweb.silk.style.toModifier
import com.varabyte.kobweb.silk.theme.colors.ColorMode
import com.varabyte.kobweb.silk.theme.colors.palette.color
import com.varabyte.kobweb.silk.theme.colors.palette.toPalette
import com.veldekar.components.layouts.MarkdownStyle
import com.veldekar.components.layouts.PageLayoutData
import com.veldekar.components.layouts.VisuallyHiddenStyle
import com.veldekar.components.widgets.LazyImg
import com.veldekar.data.CountryData
import com.veldekar.model.CountryInfo
import com.veldekar.toSitePalette
import org.jetbrains.compose.web.css.DisplayStyle
import org.jetbrains.compose.web.css.FlexDirection
import org.jetbrains.compose.web.css.LineStyle
import org.jetbrains.compose.web.css.cssRem
import org.jetbrains.compose.web.css.keywords.auto
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.B
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Span
import org.jetbrains.compose.web.dom.Text

private const val EAGER_FLAG_COUNT = 8
private const val DESKTOP_GRID_COLUMNS = "112px minmax(170px, 1.1fr) minmax(260px, 2fr)"

private external fun encodeURIComponent(str: String): String

private fun capitalStarColor(colorMode: ColorMode): Color =
    if (colorMode.isDark) Color.rgb(0xF3DB5B) else Color.rgb(0xB45309)

val PlacesListStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .display(DisplayStyle.Flex)
            .flexDirection(FlexDirection.Column)
            .gap(1.cssRem)
            .margin(top = 1.cssRem, bottom = 0.75.cssRem)
    }
    Breakpoint.MD {
        Modifier
            .gap(0.px)
            .margin(top = 1.5.cssRem, bottom = 0.75.cssRem)
    }
}

val PlacesHeaderRowStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .display(DisplayStyle.None)
            .borderBottom(2.px, LineStyle.Solid, colorMode.toPalette().color.toRgb().copyf(alpha = 0.2f))
            .fontWeight(FontWeight.Bold)
            .styleModifier {
                property("grid-template-columns", DESKTOP_GRID_COLUMNS)
            }
    }
    Breakpoint.MD {
        Modifier.display(DisplayStyle.Grid)
    }
    cssRule(" > div") {
        Modifier.padding(0.75.cssRem)
    }
}

val PlaceItemStyle = CssStyle {
    val palette = colorMode.toSitePalette()
    val textColor = colorMode.toPalette().color.toRgb()
    base {
        Modifier
            .fillMaxWidth()
            .display(DisplayStyle.Flex)
            .flexDirection(FlexDirection.Column)
            .backgroundColor(palette.nearBackground)
            .border(1.px, LineStyle.Solid, textColor.copyf(alpha = 0.14f))
            .borderRadius(12.px)
            .overflow(Overflow.Hidden)
    }
    Breakpoint.MD {
        Modifier
            .display(DisplayStyle.Grid)
            .alignItems(AlignItems.Center)
            .backgroundColor(Colors.Transparent)
            .border(0.px)
            .borderRadius(0.px)
            .overflow(Overflow.Visible)
            .borderBottom(1.px, LineStyle.Solid, textColor.copyf(alpha = 0.1f))
            .styleModifier {
                property("grid-template-columns", DESKTOP_GRID_COLUMNS)
            }
    }
}

val PlaceEvenItemStyle = CssStyle {
    Breakpoint.MD {
        Modifier.backgroundColor(colorMode.toPalette().color.toRgb().copyf(alpha = 0.05f))
    }
}

val PlaceFlagCellStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .borderBottom(1.px, LineStyle.Solid, colorMode.toPalette().color.toRgb().copyf(alpha = 0.12f))
    }
    Breakpoint.MD {
        Modifier
            .width(auto)
            .padding(0.75.cssRem)
            .borderBottom(0.px)
            .styleModifier {
                property("grid-column", "1")
                property("grid-row", "1")
            }
    }
}

val PlaceFlagWithNotesCellStyle = CssStyle {
    Breakpoint.MD {
        Modifier.styleModifier {
            property("grid-row", "1 / span 2")
        }
    }
}

val PlaceFlagLinkStyle = CssStyle {
    base {
        Modifier
            .display(DisplayStyle.Block)
            .fillMaxWidth()
    }
    Breakpoint.MD {
        Modifier.width(96.px)
    }
}

val PlaceFlagImgStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .height(auto)
            .display(DisplayStyle.Block)
            .objectFit(ObjectFit.Contain)
    }
    Breakpoint.MD {
        Modifier
            .width(96.px)
            .minWidth(96.px)
            .borderRadius(4.px)
            .border(1.px, LineStyle.Solid, Colors.Gray.copyf(alpha = 0.25f))
    }
}

val PlaceCountryCellStyle = CssStyle {
    base {
        Modifier
            .padding(top = 0.85.cssRem, right = 1.cssRem, bottom = 0.25.cssRem, left = 1.cssRem)
            .fontSize(1.2.cssRem)
            .fontWeight(FontWeight.SemiBold)
            .lineHeight(1.3)
    }
    Breakpoint.MD {
        Modifier
            .padding(0.75.cssRem)
            .fontSize(1.cssRem)
            .fontWeight(FontWeight.Normal)
            .lineHeight(1.5)
            .styleModifier {
                property("grid-column", "2")
                property("grid-row", "1")
            }
    }
}

val PlaceCitiesCellStyle = CssStyle {
    base {
        Modifier
            .padding(top = 0.15.cssRem, right = 1.cssRem, bottom = 0.85.cssRem, left = 1.cssRem)
            .lineHeight(1.5)
    }
    Breakpoint.MD {
        Modifier
            .padding(0.75.cssRem)
            .styleModifier {
                property("grid-column", "3")
                property("grid-row", "1")
            }
    }
}

val PlaceCitiesWithNotesCellStyle = CssStyle {
    base {
        Modifier.padding(top = 0.15.cssRem, right = 1.cssRem, bottom = 0.6.cssRem, left = 1.cssRem)
    }
    Breakpoint.MD {
        Modifier.padding(top = 0.75.cssRem, right = 0.75.cssRem, bottom = 0.25.cssRem, left = 0.75.cssRem)
    }
}

val PlaceNotesCellStyle = CssStyle {
    base {
        Modifier
            .padding(top = 0.55.cssRem, right = 1.cssRem, bottom = 0.85.cssRem, left = 1.cssRem)
            .borderTop(1.px, LineStyle.Solid, colorMode.toPalette().color.toRgb().copyf(alpha = 0.08f))
            .fontSize(0.9.cssRem)
            .lineHeight(1.45)
    }
    Breakpoint.MD {
        Modifier
            .padding(top = 0.2.cssRem, right = 0.75.cssRem, bottom = 0.75.cssRem, left = 0.75.cssRem)
            .borderTop(0.px)
            .fontSize(0.92.cssRem)
            .styleModifier {
                property("grid-column", "2 / -1")
                property("grid-row", "2")
            }
    }
}

val PlaceCapitalStarStyle = CssStyle.base {
    Modifier
        .color(capitalStarColor(colorMode))
        .margin(right = 0.25.cssRem)
        .fontSize(0.95.cssRem)
}

@InitRoute
fun initPlacesPage(ctx: InitRouteContext) {
    ctx.data.add(
        PageLayoutData(
            title = "Places",
            ogTitle = "Veldekar - Places",
            ogDescription = "Explore the countries, national flags, capitals, notable cities, and lore of the world of Veldekar.",
            ogImage = "images/countries-preview.webp",
            ogImageWidth = 1200,
            ogImageHeight = 630,
            ogImageAlt = "A 5x6 grid showing all 28 national flags of Veldekar",
        )
    )
}

@Page
@Layout(".components.layouts.PageLayout")
@Composable
fun PlacesPage() {
    Div(attrs = Modifier.fillMaxSize().then(MarkdownStyle.toModifier()).toAttrs()) {
        H1 {
            Text("Places")
        }

        Div(PlacesListStyle.toAttrs()) {
            Div(PlacesHeaderRowStyle.toAttrs()) {
                Div { Text("Flag") }
                Div { Text("Country") }
                Div { Text("Cities") }
            }

            CountryData.countries
                .sortedBy { it.name }
                .forEachIndexed { index, country ->
                    PlaceCardRow(
                        country = country,
                        isEven = index % 2 == 1,
                        eagerLoad = index < EAGER_FLAG_COUNT,
                    )
                }
        }

        P(
            Modifier
                .fontSize(0.9.cssRem)
                .color(ColorMode.current.toPalette().color.toRgb().copyf(alpha = 0.75f))
                .margin(top = 0.25.cssRem, bottom = 1.5.cssRem)
                .toAttrs()
        ) {
            Span(PlaceCapitalStarStyle.toModifier().ariaHidden(true).toAttrs()) {
                Text("★")
            }
            Text("Capital city")
        }
    }
}

@Composable
private fun PlaceCardRow(country: CountryInfo, isEven: Boolean, eagerLoad: Boolean) {
    val hasNotes = country.notes.isNotEmpty()
    val itemModifier = PlaceItemStyle.toModifier()
        .then(if (isEven) PlaceEvenItemStyle.toModifier() else Modifier)
    val flagCellModifier = PlaceFlagCellStyle.toModifier()
        .then(if (hasNotes) PlaceFlagWithNotesCellStyle.toModifier() else Modifier)
    val citiesCellModifier = PlaceCitiesCellStyle.toModifier()
        .then(if (hasNotes) PlaceCitiesWithNotesCellStyle.toModifier() else Modifier)

    val otherCities = country.notableCities.filterNot { it == country.capital }

    Div(itemModifier.toAttrs()) {
        Div(flagCellModifier.toAttrs()) {
            Link(
                path = "/map?country=${encodeURIComponent(country.name)}",
                variant = UndecoratedLinkVariant.then(UncoloredLinkVariant),
                modifier = PlaceFlagLinkStyle.toModifier(),
            ) {
                LazyImg(
                    src = BasePath.prependTo(country.flagPath),
                    alt = "Flag of ${country.name}",
                    width = country.flagWidth,
                    height = country.flagHeight,
                    eager = eagerLoad,
                    modifier = PlaceFlagImgStyle.toModifier().styleModifier {
                        property("aspect-ratio", "${country.flagWidth} / ${country.flagHeight}")
                    },
                )
            }
        }

        Div(PlaceCountryCellStyle.toAttrs()) {
            Link(
                path = "/map?country=${encodeURIComponent(country.name)}",
                text = country.name,
            )
        }

        Div(citiesCellModifier.toAttrs()) {
            var hasPrevious = false
            country.capital?.let { capital ->
                Span(VisuallyHiddenStyle.toAttrs()) {
                    Text("Capital: ")
                }
                Span(PlaceCapitalStarStyle.toModifier().ariaHidden(true).title("Capital").toAttrs()) {
                    Text("★")
                }
                Link(
                    path = "/map?city=${encodeURIComponent(capital)}",
                    text = capital,
                )
                hasPrevious = true
            }
            otherCities.forEach { city ->
                if (hasPrevious) {
                    Text(", ")
                }
                Link(
                    path = "/map?city=${encodeURIComponent(city)}",
                    text = city,
                )
                hasPrevious = true
            }
        }

        if (hasNotes) {
            Div(PlaceNotesCellStyle.toAttrs()) {
                country.notes.forEachIndexed { index, (val label, val value) ->
                    if (index > 0) {
                        Text(" • ")
                    }
                    B {
                        Text("$label:")
                    }
                    Text(" $value")
                }
            }
        }
    }
}
