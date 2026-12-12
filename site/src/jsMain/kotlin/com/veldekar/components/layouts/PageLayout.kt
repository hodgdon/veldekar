package com.veldekar.components.layouts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.varabyte.kobweb.compose.css.FontWeight
import com.varabyte.kobweb.compose.foundation.layout.Box
import com.varabyte.kobweb.compose.foundation.layout.Column
import com.varabyte.kobweb.compose.foundation.layout.ColumnScope
import com.varabyte.kobweb.compose.ui.Alignment.CenterHorizontally
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.backgroundColor
import com.varabyte.kobweb.compose.ui.modifiers.border
import com.varabyte.kobweb.compose.ui.modifiers.borderRadius
import com.varabyte.kobweb.compose.ui.modifiers.color
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxSize
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.fontWeight
import com.varabyte.kobweb.compose.ui.modifiers.gridRow
import com.varabyte.kobweb.compose.ui.modifiers.gridTemplateRows
import com.varabyte.kobweb.compose.ui.modifiers.height
import com.varabyte.kobweb.compose.ui.modifiers.id
import com.varabyte.kobweb.compose.ui.modifiers.left
import com.varabyte.kobweb.compose.ui.modifiers.maxWidth
import com.varabyte.kobweb.compose.ui.modifiers.minHeight
import com.varabyte.kobweb.compose.ui.modifiers.padding
import com.varabyte.kobweb.compose.ui.modifiers.position
import com.varabyte.kobweb.compose.ui.modifiers.tabIndex
import com.varabyte.kobweb.compose.ui.modifiers.top
import com.varabyte.kobweb.compose.ui.modifiers.width
import com.varabyte.kobweb.compose.ui.modifiers.zIndex
import com.varabyte.kobweb.compose.ui.styleModifier
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.core.PageContext
import com.varabyte.kobweb.core.data.getValue
import com.varabyte.kobweb.core.layout.Layout
import com.varabyte.kobweb.silk.style.CssStyle
import com.varabyte.kobweb.silk.style.base
import com.varabyte.kobweb.silk.style.breakpoint.Breakpoint
import com.varabyte.kobweb.silk.style.selectors.focus
import com.varabyte.kobweb.silk.style.toAttrs
import com.varabyte.kobweb.silk.style.toModifier
import com.varabyte.kobweb.silk.theme.colors.palette.color
import com.varabyte.kobweb.silk.theme.colors.palette.toPalette
import com.veldekar.components.metadata.updateOpenGraphMetadata
import com.veldekar.components.sections.Footer
import com.veldekar.components.sections.NavHeader
import com.veldekar.components.widgets.LazyImg
import com.veldekar.toSitePalette
import kotlinx.browser.document
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.jetbrains.compose.web.css.Position
import org.jetbrains.compose.web.css.cssRem
import org.jetbrains.compose.web.css.fr
import org.jetbrains.compose.web.css.percent
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.css.vh
import org.jetbrains.compose.web.dom.A
import org.jetbrains.compose.web.dom.Header
import org.jetbrains.compose.web.dom.Main
import org.jetbrains.compose.web.dom.Text

// Standard "sr-only" / visually-hidden pattern: keeps content in the accessibility tree
// while making it invisible to sighted users.
val VisuallyHiddenStyle = CssStyle.base {
    Modifier.styleModifier {
        property("position", "absolute")
        property("width", "1px")
        property("height", "1px")
        property("padding", "0")
        property("margin", "-1px")
        property("overflow", "hidden")
        property("clip", "rect(0, 0, 0, 0)")
        property("white-space", "nowrap")
        property("border", "0")
    }
}

val SkipLinkStyle = CssStyle {
    base {
        Modifier.styleModifier {
            property("position", "absolute")
            property("width", "1px")
            property("height", "1px")
            property("padding", "0")
            property("margin", "-1px")
            property("overflow", "hidden")
            property("clip", "rect(0, 0, 0, 0)")
            property("white-space", "nowrap")
            property("border", "0")
        }
    }
    focus {
        Modifier
            .position(Position.Fixed)
            .top(0.5.cssRem)
            .left(0.5.cssRem)
            .zIndex(1000)
            .padding(leftRight = 1.cssRem, topBottom = 0.75.cssRem)
            .backgroundColor(colorMode.toSitePalette().nearBackground)
            .color(colorMode.toPalette().color)
            .border(2.px, Solid, colorMode.toSitePalette().brand.primary)
            .borderRadius(4.px)
            .fontWeight(FontWeight.SemiBold)
            .styleModifier {
                property("width", "auto")
                property("height", "auto")
                property("margin", "0")
                property("overflow", "visible")
                property("clip", "auto")
                property("white-space", "normal")
            }
    }
}

val PageContentStyle = CssStyle {
    base { Modifier.fillMaxSize().padding(leftRight = 1.cssRem, top = 0.5.cssRem) }
    Breakpoint.MD { Modifier.maxWidth(60.cssRem).padding(leftRight = 2.cssRem, top = 0.5.cssRem) }
}

val SunderedShieldStyle = CssStyle.base {
    Modifier.styleModifier {
        property("filter", if (colorMode.isDark) "invert(1) opacity(0.12)" else "opacity(0.08)")
    }
}

val PageModalBackdropStyle = CssStyle.base {
    Modifier.backgroundColor(colorMode.toSitePalette().nearBackground.toRgb().copyf(alpha = 0.8f))
}

val PageModalCardStyle = CssStyle.base {
    val palette = colorMode.toSitePalette()
    Modifier
        .fillMaxWidth()
        .padding(2.cssRem)
        .backgroundColor(palette.nearBackground)
        .border(1.px, Solid, palette.brand.primary)
        .borderRadius(8.px)
}

// SunderedShield SVG graphic with radial gradient fade-out effect
@Composable
private fun SvgSunderedShield(modifier: Modifier) {
    LazyImg(
        src = "/favicon.svg",
        alt = "",
        width = 741,
        height = 746,
        eager = true,
        highPriority = true,
        modifier = SunderedShieldStyle.toModifier()
            .then(modifier)
            .width(12.cssRem)
            .height(12.084.cssRem)
            .maxWidth(100.percent)
            .styleModifier {
                property("mask-image", "radial-gradient(circle at 0% 0%, rgba(0,0,0,1) 50%, rgba(0,0,0,0) 120%)")
                property(
                    "-webkit-mask-image",
                    "radial-gradient(circle at 0% 0%, rgba(0,0,0,1) 50%, rgba(0,0,0,0) 120%)"
                )
                property("pointer-events", "none")
                property("-webkit-user-drag", "none")
                property("user-select", "none")
            }
    )
}

@Suppress("LongParameterList")
class PageLayoutData(
    val title: String,
    val date: LocalDate? = null,
    val ogTitle: String? = null,
    val ogDescription: String? = null,
    val ogImage: String? = null,
    val ogImageWidth: Int? = null,
    val ogImageHeight: Int? = null,
    val ogImageAlt: String? = null,
    val aiHint: String? = null,
    val includeSrdAttribution: Boolean = false,
    val isModal: Boolean = false,
    val showModalCard: Boolean = true,
)

@Composable
@Layout
fun PageLayout(ctx: PageContext, content: @Composable ColumnScope.() -> Unit) {
    val data = ctx.data.getValue<PageLayoutData>()
    PageLayout(ctx, data, content)
}

@Composable
fun PageLayout(ctx: PageContext, data: PageLayoutData, content: @Composable ColumnScope.() -> Unit) {
    // Set the page title, preferring localized date if available
    LaunchedEffect(data.title, data.date) {
        if (data.date != null) {
            val date = data.date
            // Month is 0-indexed in JS Date
            val jsDate = kotlin.js.Date(date.year, date.month.number - 1, date.day)
            val options = js("({ year: 'numeric', month: 'long', day: 'numeric' })")
            val localizedDate = jsDate.asDynamic().toLocaleDateString(undefined, options) as String
            document.title = "Veldekar - $localizedDate"
        } else {
            document.title = "Veldekar - ${data.title}"
        }
    }

    // OpenGraph metadata management
    LaunchedEffect(data.title, data.ogTitle, data.ogDescription, data.ogImage, data.ogImageWidth, data.ogImageHeight, data.ogImageAlt, data.aiHint) {
        updateOpenGraphMetadata(
            title = data.ogTitle ?: "Veldekar - ${data.title}",
            description = data.ogDescription,
            image = data.ogImage,
            imageWidth = data.ogImageWidth,
            imageHeight = data.ogImageHeight,
            imageAlt = data.ogImageAlt,
            aiHint = data.aiHint,
        )
    }

    Box(
        Modifier
            .fillMaxWidth()
            .minHeight(100.vh)
            .gridTemplateRows {
                size(1.fr)
                size(minContent)
            },
        contentAlignment = Center
    ) {
        SvgSunderedShield(Modifier.gridRow(1).align(TopStart))

        if (data.isModal) {
            Box(
                PageModalBackdropStyle.toModifier()
                    .fillMaxSize()
                    .gridRow(1)
            )
        }

        Column(
            Modifier.fillMaxSize().gridRow(1),
            horizontalAlignment = CenterHorizontally,
        ) {
            A(href = "#main-content", attrs = SkipLinkStyle.toAttrs()) {
                Text("Skip to main content")
            }
            Header(Modifier.fillMaxWidth().toAttrs()) {
                NavHeader(ctx.route.path)
            }
            Main(PageContentStyle.toModifier().id("main-content").tabIndex(-1).toAttrs()) {
                if (data.isModal && data.showModalCard) {
                    Column(PageModalCardStyle.toModifier()) {
                        content()
                    }
                } else {
                    content()
                }
            }
        }
        // Associate the footer with the row that will get pushed off the bottom of the page if it can't fit.
        Footer(Modifier.fillMaxWidth().gridRow(2), data.includeSrdAttribution)
    }
}
