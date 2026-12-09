package com.veldekar.components.log

import androidx.compose.runtime.Composable
import com.varabyte.kobweb.compose.css.Cursor
import com.varabyte.kobweb.compose.ui.Alignment
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.ariaHidden
import com.varabyte.kobweb.compose.ui.modifiers.classNames
import com.varabyte.kobweb.compose.ui.modifiers.cursor
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.fontSize
import com.varabyte.kobweb.compose.ui.modifiers.fontWeight
import com.varabyte.kobweb.compose.ui.modifiers.id
import com.varabyte.kobweb.compose.ui.modifiers.lineHeight
import com.varabyte.kobweb.compose.ui.modifiers.margin
import com.varabyte.kobweb.compose.ui.modifiers.padding
import com.varabyte.kobweb.compose.ui.modifiers.position
import com.varabyte.kobweb.compose.ui.modifiers.zIndex
import com.varabyte.kobweb.compose.ui.styleModifier
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.core.rememberPageContext
import com.varabyte.kobweb.navigation.OpenLinkStrategy
import com.varabyte.kobweb.silk.components.navigation.Link
import com.varabyte.kobweb.silk.components.text.SpanText
import com.varabyte.kobweb.silk.style.toModifier
import com.veldekar.components.widgets.ImageContextMenuTarget
import com.veldekar.components.widgets.ImageContextMenuTrigger
import com.veldekar.components.widgets.LazyImg
import com.veldekar.components.widgets.LocalizedSessionDate
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.web.css.Position
import org.jetbrains.compose.web.css.cssRem
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2

/**
 * SimpleSessionListItem renders a compact session list item with only a date link.
 * Used for sessions without title or description.
 */
@Composable
fun SimpleSessionListItem(path: String, date: LocalDate, veldekarDates: List<String> = emptyList()) {
    Link(path = path, modifier = Modifier.fillMaxWidth().padding(0.75.cssRem)) {
        veldekarDates.forEach { id ->
            Div(Modifier.id(id).toAttrs())
        }
        LocalizedSessionDate(date)
    }
}

/**
 * SessionListItem renders a single session list item with optional image and description.
 */
@Composable
fun SessionListItem(
    path: String,
    title: String,
    description: String,
    imageUrl: String,
    imageWidth: Int? = null,
    imageHeight: Int? = null,
    date: LocalDate,
    veldekarDates: List<String> = emptyList(),
    isAiText: Boolean = false,
    isAiImage: Boolean = false,
    aiHint: String? = null,
    eagerImage: Boolean = false,
    highPriorityImage: Boolean = eagerImage,
    onImageContextMenu: ((x: Double, y: Double, trigger: ImageContextMenuTrigger) -> Unit)? = null,
) {
    val ctx = rememberPageContext()
    Div(Modifier.fillMaxWidth().toAttrs()) {
        veldekarDates.forEach { id ->
            Div(Modifier.id(id).toAttrs())
        }
        Div(
            SessionListItemContainerStyle.toModifier().toAttrs {
                if (aiHint != null) attr("data-ai-hint", aiHint)
            }
        ) {
            if (aiHint != null) {
                SpanText(
                    "AI Note: $aiHint",
                    modifier = Modifier.styleModifier {
                        property("position", "absolute")
                        property("width", "1px")
                        property("height", "1px")
                        property("overflow", "hidden")
                        property("clip", "rect(0 0 0 0)")
                        property("white-space", "nowrap")
                    }
                )
            }
            if (imageUrl.isNotEmpty()) {
                val imageAlt = if (title.isNotEmpty() || description.isNotEmpty()) {
                    ""
                } else {
                    "Session from $date"
                }
                ImageContextMenuTarget(
                    onOpen = onImageContextMenu,
                    modifier = SessionListItemImageStyle.toModifier()
                        .position(Position.Relative)
                        .zIndex(2)
                        .cursor(Cursor.Pointer),
                    contentAlignment = Alignment.BottomEnd,
                    onTap = { openInNewTab ->
                        ctx.router.navigateTo(
                            path,
                            openInternalLinksStrategy = if (openInNewTab) {
                                OpenLinkStrategy.IN_NEW_TAB
                            } else {
                                OpenLinkStrategy.IN_PLACE
                            },
                        )
                    },
                    onMiddleClick = {
                        ctx.router.navigateTo(path, openInternalLinksStrategy = OpenLinkStrategy.IN_NEW_TAB)
                    },
                ) {
                    LazyImg(
                        src = imageUrl,
                        alt = imageAlt,
                        width = imageWidth,
                        height = imageHeight,
                        eager = eagerImage,
                        highPriority = highPriorityImage,
                        modifier = SessionListItemImgElementStyle.toModifier(),
                    )
                    if (isAiImage) {
                        SpanText(
                            "✨",
                            modifier = Modifier
                                .ariaHidden(true)
                                .fontSize(2.4.cssRem)
                                .margin(bottom = (-.65).cssRem, right = (-0).cssRem)
                                .styleModifier {
                                    property("text-shadow", "0 0 2px black, 0 0 2px black, 0 0 2px black, 0 0 2px black")
                                }
                        )
                    }
                }
            }
            Link(
                path = path,
                modifier = SessionListItemLinkStyle.toModifier(),
            ) {
                Div(SessionListItemTextColumnStyle.toModifier().toAttrs()) {
                    LocalizedSessionDate(date, modifier = Modifier.classNames("session-date-link"))
                    if (title.isNotEmpty()) {
                        H2(
                            Modifier
                                .margin(0.px)
                                .fontSize(1.1.cssRem)
                                .fontWeight(700)
                                .lineHeight(1.5)
                                .toAttrs()
                        ) {
                            if (isAiText) {
                                SpanText(
                                    "✨ ",
                                    modifier = Modifier
                                        .ariaHidden(true)
                                        .styleModifier {
                                            property(
                                                "text-shadow",
                                                "0 0 2px black, 0 0 2px black, 0 0 2px black, 0 0 2px black"
                                            )
                                        }
                                )
                            }
                            SpanText(
                                title,
                                modifier = SessionListItemTitleStyle.toModifier()
                            )
                        }
                    }
                    if (description.isNotEmpty()) {
                        Div {
                            if (isAiText) {
                                SpanText(
                                    "✨ ",
                                    modifier = Modifier
                                        .ariaHidden(true)
                                        .styleModifier {
                                            property(
                                                "text-shadow",
                                                "0 0 2px black, 0 0 2px black, 0 0 2px black, 0 0 2px black"
                                            )
                                        }
                                )
                            }
                            SpanText(
                                description,
                                modifier = SessionListItemDescriptionStyle.toModifier()
                            )
                        }
                    }
                }
            }
        }
    }
}
