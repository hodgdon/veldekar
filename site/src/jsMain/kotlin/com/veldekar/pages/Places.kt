package com.veldekar.pages

import androidx.compose.runtime.Composable
import com.varabyte.kobweb.compose.css.FontWeight
import com.varabyte.kobweb.compose.css.ObjectFit
import com.varabyte.kobweb.compose.css.Overflow
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.graphics.Colors
import com.varabyte.kobweb.compose.ui.modifiers.backgroundColor
import com.varabyte.kobweb.compose.ui.modifiers.border
import com.varabyte.kobweb.compose.ui.modifiers.borderBottom
import com.varabyte.kobweb.compose.ui.modifiers.borderRadius
import com.varabyte.kobweb.compose.ui.modifiers.display
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxSize
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.fontWeight
import com.varabyte.kobweb.compose.ui.modifiers.height
import com.varabyte.kobweb.compose.ui.modifiers.margin
import com.varabyte.kobweb.compose.ui.modifiers.minWidth
import com.varabyte.kobweb.compose.ui.modifiers.objectFit
import com.varabyte.kobweb.compose.ui.modifiers.overflow
import com.varabyte.kobweb.compose.ui.modifiers.padding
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
import com.varabyte.kobweb.silk.style.toAttrs
import com.varabyte.kobweb.silk.theme.colors.palette.color
import com.varabyte.kobweb.silk.theme.colors.palette.toPalette
import com.veldekar.components.layouts.MarkdownStyle
import com.veldekar.components.layouts.PageLayoutData
import com.veldekar.components.widgets.LazyImg
import com.veldekar.data.CountryData
import com.veldekar.model.CountryInfo
import org.jetbrains.compose.web.css.DisplayStyle
import org.jetbrains.compose.web.css.LineStyle
import org.jetbrains.compose.web.css.cssRem
import org.jetbrains.compose.web.css.keywords.auto
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.B
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.Table
import org.jetbrains.compose.web.dom.Tbody
import org.jetbrains.compose.web.dom.Td
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Th
import org.jetbrains.compose.web.dom.Thead
import org.jetbrains.compose.web.dom.Tr

private const val EAGER_FLAG_COUNT = 8

private external fun encodeURIComponent(str: String): String

val PlacesTableStyle = CssStyle {
    base {
        Modifier.fillMaxSize()
    }

    cssRule("table") {
        Modifier
            .fillMaxWidth()
            .margin(topBottom = 1.5.cssRem)
            .styleModifier {
                property("border-collapse", "collapse")
            }
    }

    cssRule("thead") {
        Modifier
            .borderBottom(2.px, LineStyle.Solid, colorMode.toPalette().color.toRgb().copyf(alpha = 0.2f))
    }

    cssRule("th") {
        Modifier
            .padding(0.75.cssRem)
            .styleModifier {
                property("text-align", "left")
            }
            .fontWeight(FontWeight.Bold)
    }

    cssRule("td") {
        Modifier
            .padding(0.75.cssRem)
            .borderBottom(1.px, LineStyle.Solid, colorMode.toPalette().color.toRgb().copyf(alpha = 0.1f))
    }

    cssRule("tr.place-row-even") {
        Modifier.backgroundColor(colorMode.toPalette().color.toRgb().copyf(alpha = 0.05f))
    }

    cssRule("tr.place-row-with-notes > td:not(.place-flag-cell)") {
        Modifier
            .padding(top = 0.75.cssRem, right = 0.75.cssRem, bottom = 0.25.cssRem, left = 0.75.cssRem)
            .styleModifier {
                property("border-bottom", "none")
            }
    }

    cssRule("tr.place-notes-row > td") {
        Modifier.padding(top = 0.25.cssRem, right = 0.75.cssRem, bottom = 0.75.cssRem, left = 0.75.cssRem)
    }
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
    Div(attrs = listOf(MarkdownStyle, PlacesTableStyle).toAttrs()) {
        H1 {
            Text("Places")
        }

        Div(Modifier.fillMaxWidth().overflow { x(Overflow.Auto) }.toAttrs()) {
            Table {
                Thead {
                    Tr {
                        Th { Text("Flag") }
                        Th { Text("Country") }
                        Th { Text("Capital") }
                        Th { Text("Notable Cities") }
                    }
                }
                Tbody {
                    CountryData.countries
                        .sortedBy { it.name }
                        .forEachIndexed { index, country ->
                            PlaceRow(
                                country = country,
                                isEven = index % 2 == 1,
                                eagerLoad = index < EAGER_FLAG_COUNT,
                            )
                        }
                }
            }
        }
    }
}

@Composable
private fun PlaceRow(country: CountryInfo, isEven: Boolean, eagerLoad: Boolean) {
    val hasNotes = country.notes.isNotEmpty()

    Tr(
        attrs = {
            when {
                isEven && hasNotes -> classes("place-row-even", "place-row-with-notes")
                isEven -> classes("place-row-even")
                hasNotes -> classes("place-row-with-notes")
            }
        }
    ) {
        Td(
            attrs = {
                classes("place-flag-cell")
                if (hasNotes) {
                    attr("rowspan", "2")
                }
            }
        ) {
            Link(
                path = "/map?country=${encodeURIComponent(country.name)}",
                variant = UndecoratedLinkVariant.then(UncoloredLinkVariant),
            ) {
                LazyImg(
                    src = BasePath.prependTo(country.flagPath),
                    alt = "Flag of ${country.name}",
                    width = country.flagWidth,
                    height = country.flagHeight,
                    eager = eagerLoad,
                    modifier = Modifier
                        .width(96.px)
                        .minWidth(96.px)
                        .height(auto)
                        .display(DisplayStyle.Block)
                        .borderRadius(4.px)
                        .border(1.px, LineStyle.Solid, Colors.Gray.copyf(alpha = 0.25f))
                        .objectFit(ObjectFit.Contain)
                        .styleModifier {
                            property("aspect-ratio", "${country.flagWidth} / ${country.flagHeight}")
                        }
                )
            }
        }
        Td {
            Link(
                path = "/map?country=${encodeURIComponent(country.name)}",
                text = country.name,
            )
        }
        Td {
            country.capital?.let { capital ->
                Link(
                    path = "/map?city=${encodeURIComponent(capital)}",
                    text = capital,
                )
            }
        }
        Td {
            country.notableCities.forEachIndexed { index, city ->
                if (index > 0) {
                    Text(", ")
                }
                Link(
                    path = "/map?city=${encodeURIComponent(city)}",
                    text = city,
                )
            }
        }
    }

    if (hasNotes) {
        Tr(
            attrs = {
                if (isEven) {
                    classes("place-notes-row", "place-row-even")
                } else {
                    classes("place-notes-row")
                }
            }
        ) {
            Td(attrs = { attr("colspan", "3") }) {
                country.notes.forEachIndexed { index, note ->
                    if (index > 0) {
                        Text(" • ")
                    }
                    B {
                        Text("${note.label}:")
                    }
                    Text(" ${note.value}")
                }
            }
        }
    }
}
