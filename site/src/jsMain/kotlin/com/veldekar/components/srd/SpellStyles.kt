package com.veldekar.components.srd

import com.varabyte.kobweb.compose.css.AlignItems
import com.varabyte.kobweb.compose.css.Cursor
import com.varabyte.kobweb.compose.css.JustifyContent
import com.varabyte.kobweb.compose.css.ObjectFit
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.graphics.Colors
import com.varabyte.kobweb.compose.ui.modifiers.alignItems
import com.varabyte.kobweb.compose.ui.modifiers.backgroundColor
import com.varabyte.kobweb.compose.ui.modifiers.border
import com.varabyte.kobweb.compose.ui.modifiers.borderRadius
import com.varabyte.kobweb.compose.ui.modifiers.color
import com.varabyte.kobweb.compose.ui.modifiers.cursor
import com.varabyte.kobweb.compose.ui.modifiers.display
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.flexDirection
import com.varabyte.kobweb.compose.ui.modifiers.flexGrow
import com.varabyte.kobweb.compose.ui.modifiers.flexShrink
import com.varabyte.kobweb.compose.ui.modifiers.fontSize
import com.varabyte.kobweb.compose.ui.modifiers.fontWeight
import com.varabyte.kobweb.compose.ui.modifiers.gap
import com.varabyte.kobweb.compose.ui.modifiers.height
import com.varabyte.kobweb.compose.ui.modifiers.justifyContent
import com.varabyte.kobweb.compose.ui.modifiers.margin
import com.varabyte.kobweb.compose.ui.modifiers.minHeight
import com.varabyte.kobweb.compose.ui.modifiers.minWidth
import com.varabyte.kobweb.compose.ui.modifiers.objectFit
import com.varabyte.kobweb.compose.ui.modifiers.padding
import com.varabyte.kobweb.compose.ui.modifiers.position
import com.varabyte.kobweb.compose.ui.modifiers.width
import com.varabyte.kobweb.compose.ui.modifiers.zIndex
import com.varabyte.kobweb.compose.ui.styleModifier
import com.varabyte.kobweb.silk.style.CssStyle
import com.varabyte.kobweb.silk.style.base
import com.varabyte.kobweb.silk.style.breakpoint.Breakpoint
import com.varabyte.kobweb.silk.style.selectors.hover
import com.varabyte.kobweb.silk.theme.colors.palette.color
import com.varabyte.kobweb.silk.theme.colors.palette.toPalette
import com.veldekar.toSitePalette
import org.jetbrains.compose.web.css.CSSMediaQuery
import org.jetbrains.compose.web.css.DisplayStyle
import org.jetbrains.compose.web.css.FlexDirection
import org.jetbrains.compose.web.css.LineStyle
import org.jetbrains.compose.web.css.Position
import org.jetbrains.compose.web.css.StylePropertyValue
import org.jetbrains.compose.web.css.cssRem
import org.jetbrains.compose.web.css.keywords.auto
import org.jetbrains.compose.web.css.percent
import org.jetbrains.compose.web.css.px

val SpellHeaderContainerStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .flexGrow(1f)
            .minWidth(0.px)
            .display(DisplayStyle.Flex)
            .flexDirection(FlexDirection.Column)
            .gap(0.75.cssRem)
    }
    Breakpoint.MD {
        Modifier
            .flexDirection(FlexDirection.Row)
            .alignItems(AlignItems.Center)
            .gap(1.cssRem)
    }
}

val SpellImageStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .height(auto)
            .borderRadius(4.px)
            .objectFit(ObjectFit.Contain)
    }
    Breakpoint.MD {
        Modifier
            .width(18.9.cssRem)
            .height(10.cssRem)
            .borderRadius(4.px)
            .objectFit(ObjectFit.Contain)
            .flexShrink(0f)
    }
}

val SpellImageElementStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .height(auto)
            .borderRadius(4.px)
            .objectFit(ObjectFit.Contain)
    }
    Breakpoint.MD {
        Modifier
            .fillMaxWidth()
            .height(100.percent)
            .borderRadius(4.px)
            .objectFit(ObjectFit.Contain)
    }
}

val SpellMetadataCardStyle = CssStyle.base {
    val palette = colorMode.toSitePalette()
    Modifier
        .fillMaxWidth()
        .backgroundColor(palette.nearBackground)
        .border(1.px, LineStyle.Solid, palette.brand.primary)
        .borderRadius(4.px)
        .padding(1.cssRem)
}

val SpellPopupCardStyle = CssStyle.base {
    val palette = colorMode.toSitePalette()
    Modifier
        .backgroundColor(palette.nearBackground)
        .border(1.px, LineStyle.Solid, palette.brand.primary)
        .borderRadius(4.px)
        .padding(0.75.cssRem)
        .gap(0.5.cssRem)
}

val SpellMetadataToggleButtonStyle = CssStyle {
    base {
        Modifier
            .display(DisplayStyle.Flex)
            .alignItems(AlignItems.Center)
            .gap(0.35.cssRem)
            .minHeight(44.px)
            .padding(topBottom = 0.25.cssRem, leftRight = 0.45.cssRem)
            .margin(top = (-0.25).cssRem, bottom = (-0.25).cssRem, left = (-0.45).cssRem)
            .backgroundColor(Colors.Transparent)
            .border(0.px)
            .borderRadius(6.px)
            .color(colorMode.toPalette().color)
            .cursor(Cursor.Pointer)
            .styleModifier {
                property("font", "inherit")
                property("text-align", "left")
            }
    }
    hover {
        Modifier.backgroundColor(colorMode.toPalette().color.toRgb().copyf(alpha = 0.08f))
    }
    cssRule(":focus-visible") {
        Modifier.styleModifier {
            property("outline", "2px solid ${colorMode.toSitePalette().brand.primary}")
            property("outline-offset", "2px")
        }
    }
}

val SpellMetadataInfoIconStyle = CssStyle.base {
    Modifier
        .fontSize(1.cssRem)
        .flexShrink(0f)
        .color(colorMode.toSitePalette().brand.primary)
}

val SpellItemCardStyle = CssStyle {
    base {
        Modifier
            .position(Position.Relative)
            .fillMaxWidth()
            .backgroundColor(colorMode.toSitePalette().nearBackground)
            .border(1.px, LineStyle.Solid, colorMode.toPalette().color.toRgb().copyf(alpha = 0.08f))
            .borderRadius(8.px)
            .padding(1.cssRem)
            .gap(1.cssRem)
            .styleModifier {
                property("scroll-margin-top", "1rem")
            }
    }
    hover {
        Modifier.border(
            1.px,
            LineStyle.Solid,
            colorMode.toSitePalette().brand.primary.toRgb().copyf(alpha = 0.45f)
        )
    }
}

val SpellItemTitleLinkStyle = CssStyle {
    base {
        Modifier
    }
    cssRule("::after") {
        Modifier
            .position(Position.Absolute)
            .styleModifier {
                property("content", "\"\"")
                property("inset", "0")
            }
            .zIndex(1)
    }
    cssRule(CSSMediaQuery.MediaFeature("min-width", StylePropertyValue("48rem")), "::after") {
        Modifier.styleModifier {
            property("content", "none")
        }
    }
}

val SpellItemTitleTextStyle = CssStyle.base {
    Modifier
        .fontSize(1.2.cssRem)
        .fontWeight(700)
}

val SpellItemExpandedTitleTextStyle = CssStyle {
    base {
        Modifier
            .fontSize(1.2.cssRem)
            .fontWeight(700)
    }
    Breakpoint.MD {
        Modifier.fontSize(2.cssRem)
    }
}

val SpellDetailPageContainerStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .padding(topBottom = 1.cssRem)
            .gap(1.cssRem)
    }
    Breakpoint.MD {
        Modifier.padding(2.cssRem)
    }
}

val SpellDetailHeaderStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .display(DisplayStyle.Flex)
            .flexDirection(FlexDirection.ColumnReverse)
            .gap(0.5.cssRem)
    }
    Breakpoint.MD {
        Modifier
            .flexDirection(FlexDirection.Row)
            .justifyContent(JustifyContent.SpaceBetween)
            .alignItems(AlignItems.FlexStart)
            .gap(1.cssRem)
    }
}

val SpellDetailCloseLinkStyle = CssStyle {
    base {
        Modifier
            .minWidth(48.px)
            .minHeight(48.px)
            .flexShrink(0f)
            .display(DisplayStyle.Flex)
            .alignItems(AlignItems.Center)
            .justifyContent(JustifyContent.Center)
            .borderRadius(50.percent)
            .backgroundColor(colorMode.toPalette().color.toRgb().copyf(alpha = 0.08f))
            .border(1.px, LineStyle.Solid, colorMode.toPalette().color.toRgb().copyf(alpha = 0.16f))
            .styleModifier {
                property("align-self", "flex-end")
            }
    }
    Breakpoint.MD {
        Modifier.styleModifier {
            property("align-self", "flex-start")
        }
    }
    hover {
        Modifier
            .backgroundColor(colorMode.toPalette().color.toRgb().copyf(alpha = 0.16f))
            .border(1.px, LineStyle.Solid, colorMode.toSitePalette().brand.primary)
    }
    cssRule(":focus-visible") {
        Modifier.styleModifier {
            property("outline", "2px solid ${colorMode.toSitePalette().brand.primary}")
            property("outline-offset", "2px")
        }
    }
}
