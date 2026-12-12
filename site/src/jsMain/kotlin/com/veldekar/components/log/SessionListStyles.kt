package com.veldekar.components.log

import com.varabyte.kobweb.compose.css.AlignItems.Companion.Center
import com.varabyte.kobweb.compose.css.Overflow.Companion.Hidden
import com.varabyte.kobweb.compose.css.TextDecorationLine.Companion.None
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.alignItems
import com.varabyte.kobweb.compose.ui.modifiers.borderBottom
import com.varabyte.kobweb.compose.ui.modifiers.color
import com.varabyte.kobweb.compose.ui.modifiers.display
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.flexDirection
import com.varabyte.kobweb.compose.ui.modifiers.flexGrow
import com.varabyte.kobweb.compose.ui.modifiers.flexShrink
import com.varabyte.kobweb.compose.ui.modifiers.fontSize
import com.varabyte.kobweb.compose.ui.modifiers.fontWeight
import com.varabyte.kobweb.compose.ui.modifiers.gap
import com.varabyte.kobweb.compose.ui.modifiers.height
import com.varabyte.kobweb.compose.ui.modifiers.margin
import com.varabyte.kobweb.compose.ui.modifiers.minWidth
import com.varabyte.kobweb.compose.ui.modifiers.objectFit
import com.varabyte.kobweb.compose.ui.modifiers.overflow
import com.varabyte.kobweb.compose.ui.modifiers.padding
import com.varabyte.kobweb.compose.ui.modifiers.position
import com.varabyte.kobweb.compose.ui.modifiers.textDecorationLine
import com.varabyte.kobweb.compose.ui.modifiers.width
import com.varabyte.kobweb.compose.ui.modifiers.zIndex
import com.varabyte.kobweb.compose.ui.styleModifier
import com.varabyte.kobweb.silk.components.layout.DividerVars
import com.varabyte.kobweb.silk.style.CssStyle
import com.varabyte.kobweb.silk.style.base
import com.varabyte.kobweb.silk.style.breakpoint.Breakpoint.MD
import com.varabyte.kobweb.silk.theme.colors.palette.color
import com.varabyte.kobweb.silk.theme.colors.palette.toPalette
import org.jetbrains.compose.web.css.LineStyle
import org.jetbrains.compose.web.css.Position
import org.jetbrains.compose.web.css.cssRem
import org.jetbrains.compose.web.css.keywords.auto
import org.jetbrains.compose.web.css.percent
import org.jetbrains.compose.web.css.px

/**
 * Style for the session list item container.
 * On small screens: vertical layout (column direction)
 * On medium+ screens: horizontal layout (row direction)
 */
val SessionListItemContainerStyle = CssStyle {
    base {
        Modifier
            .position(Position.Relative)
            .fillMaxWidth()
            .display(Flex)
            .flexDirection(Column)
            .padding(0.75.cssRem)
            .gap(0.5.cssRem)
    }
    MD {
        Modifier
            .flexDirection(Row)
            .alignItems(Center)
            .gap(1.cssRem)
    }

    // Target the date link text when the container is hovered
    cssRule(":hover .session-date-link") {
        Modifier.textDecorationLine(Underline)
    }
}

/**
 * Style for the session list item image container.
 * On small screens: full width, auto height to preserve aspect ratio
 * On medium+ screens: fixed size box
 */
val SessionListItemImageStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .height(auto)
            .objectFit(Contain)
    }
    MD {
        Modifier
            .width(18.9.cssRem)
            .height(10.cssRem)
            .objectFit(Cover)
            .flexShrink(0f)
    }
}

/**
 * Style for the inner <img> inside [SessionListItemImageStyle].
 */
val SessionListItemImgElementStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .height(auto)
            .objectFit(Contain)
    }
    MD {
        Modifier
            .fillMaxWidth()
            .height(100.percent)
            .objectFit(Cover)
    }
}

/**
 * Style for the session card link wrapping the text column with a stretched-link ::after overlay.
 */
val SessionListItemLinkStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .minWidth(0.px)
            .textDecorationLine(None)
    }
    MD {
        Modifier.flexGrow(1f)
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
}

/**
 * Style for the session list item text column.
 */
val SessionListItemTextColumnStyle = CssStyle {
    base {
        Modifier
            .display(Flex)
            .flexDirection(Column)
            .minWidth(0.px)
            .overflow(Hidden)
            .padding(top = 0.5.cssRem, bottom = 0.5.cssRem) // Only vertical padding
    }
    MD {
        Modifier
            .flexGrow(1f)
            .padding(topBottom = 0.5.cssRem)
    }
}

val SessionListItemTitleStyle = CssStyle.base {
    Modifier
        .fontSize(1.1.cssRem)
        .fontWeight(700)
        .color(colorMode.toPalette().color)
        .textDecorationLine(None)
}

val SessionListItemDescriptionStyle = CssStyle.base {
    Modifier
        .fontSize(0.9.cssRem)
        .color(colorMode.toPalette().color)
        .textDecorationLine(None)
}

/**
 * Wrapper style for each session row in [SessionListLinks], rendering a bottom divider
 * on every item except the last without interleaving unkeyed `<hr>` nodes.
 */
val SessionListRowStyle = CssStyle {
    base {
        Modifier.fillMaxWidth()
    }
    cssRule(":not(:last-child)") {
        Modifier
            .padding(bottom = 0.5.cssRem)
            .margin(bottom = 0.5.cssRem)
            .borderBottom(1.px, LineStyle.Solid, DividerVars.Color.value())
    }
}
