package com.veldekar.pages

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.varabyte.kobweb.compose.css.Transition
import com.varabyte.kobweb.compose.foundation.layout.Arrangement
import com.varabyte.kobweb.compose.foundation.layout.Row
import com.varabyte.kobweb.compose.ui.Alignment
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.ariaHidden
import com.varabyte.kobweb.compose.ui.modifiers.backgroundColor
import com.varabyte.kobweb.compose.ui.modifiers.borderRadius
import com.varabyte.kobweb.compose.ui.modifiers.cursor
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.fontSize
import com.varabyte.kobweb.compose.ui.modifiers.gap
import com.varabyte.kobweb.compose.ui.modifiers.margin
import com.varabyte.kobweb.compose.ui.modifiers.minHeight
import com.varabyte.kobweb.compose.ui.modifiers.minWidth
import com.varabyte.kobweb.compose.ui.modifiers.opacity
import com.varabyte.kobweb.compose.ui.modifiers.padding
import com.varabyte.kobweb.compose.ui.modifiers.title
import com.varabyte.kobweb.compose.ui.modifiers.transition
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.data.add
import com.varabyte.kobweb.core.init.InitRoute
import com.varabyte.kobweb.core.init.InitRouteContext
import com.varabyte.kobweb.core.layout.Layout
import com.varabyte.kobweb.silk.components.forms.Button
import com.varabyte.kobweb.silk.components.forms.ButtonStyle
import com.varabyte.kobweb.silk.components.icons.ArrowDownIcon
import com.varabyte.kobweb.silk.components.icons.ArrowUpIcon
import com.varabyte.kobweb.silk.style.CssStyle
import com.varabyte.kobweb.silk.style.addVariant
import com.varabyte.kobweb.silk.style.base
import com.varabyte.kobweb.silk.style.selectors.hover
import com.varabyte.kobweb.silk.style.toModifier
import com.veldekar.UncoloredButtonVariant
import com.veldekar.components.layouts.PageLayoutData
import com.veldekar.components.layouts.VisuallyHiddenStyle
import com.veldekar.components.log.SessionListLinks
import com.veldekar.toSitePalette
import com.varabyte.kobweb.silk.style.toAttrs
import org.jetbrains.compose.web.css.cssRem
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.css.s
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.Text

// Section header row above session list
val SectionHeaderStyle = CssStyle.base {
    Modifier
        .fillMaxWidth()
        .margin(top = 0.5.cssRem, bottom = 1.cssRem)
}

// Subtle pill button variant for sort order toggle
val SortButtonVariant = ButtonStyle.addVariant {
    base {
        Modifier
            .minWidth(48.px)
            .minHeight(48.px)
            .gap(0.5.cssRem)
            .padding(leftRight = 0.7.cssRem, topBottom = 0.35.cssRem)
            .borderRadius(50.px)
            .fontSize(0.8.cssRem)
            .opacity(0.5f)
            .cursor(Pointer)
            .transition(
                Transition.of("background-color", 0.2.s),
                Transition.of("opacity", 0.2.s)
            )
    }
    hover {
        Modifier
            .opacity(1f)
            .backgroundColor(colorMode.toSitePalette().nearBackground)
    }
}

@InitRoute
fun initHomePage(ctx: InitRouteContext) {
    ctx.data.add(
        PageLayoutData(
            title = "Home",
            ogTitle = "Veldekar - Campaign Session Log",
            ogDescription = "Chronicles, session logs, interactive world map, and lore from the Veldekar D&D campaign.",
            ogImage = "ai/home-preview.webp",
            ogImageWidth = 1200,
            ogImageHeight = 630,
            ogImageAlt = "The heroes of Veldekar standing ready for adventure on an overlook overlooking the realm",
        )
    )
}

@Page
@Layout(".components.layouts.PageLayout")
@Composable
fun HomePage() {
    var reverseChronological by remember { mutableStateOf(true) }

    Div(Modifier.fillMaxWidth().padding(leftRight = 2.cssRem, bottom = 2.cssRem).toAttrs()) {
        H1(VisuallyHiddenStyle.toAttrs()) {
            Text("Campaign Session Log")
        }
        Row(
            SectionHeaderStyle.toModifier(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { reverseChronological = !reverseChronological },
                modifier = Modifier.title(if (reverseChronological) "Showing newest first" else "Showing oldest first"),
                variant = UncoloredButtonVariant.then(SortButtonVariant),
            ) {
                Text(if (reverseChronological) "Newest first" else "Oldest first")
                if (reverseChronological) {
                    ArrowDownIcon(Modifier.ariaHidden(true))
                } else {
                    ArrowUpIcon(Modifier.ariaHidden(true))
                }
            }
        }
        SessionListLinks(reverseChronological)
    }
}
