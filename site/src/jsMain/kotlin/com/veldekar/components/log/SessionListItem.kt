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
import com.veldekar.model.SessionData
import org.jetbrains.compose.web.css.Position
import org.jetbrains.compose.web.css.cssRem
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.H2

private const val SESSION_CARD_IMAGE_WIDTH = 520
private const val SESSION_CARD_IMAGE_HEIGHT = 273

@Composable
private fun AiTextSparkle() {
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

/**
 * SessionListItem renders a single session list item with thumbnail image, title, and description.
 */
@Composable
fun SessionListItem(
    session: SessionData,
    eagerImage: Boolean = false,
    highPriorityImage: Boolean = eagerImage,
    onImageContextMenu: ((x: Double, y: Double, trigger: ImageContextMenuTrigger) -> Unit)? = null,
) {
    val ctx = rememberPageContext()
    val path = session.path
    val aiHint = session.aiHint
    Div(Modifier.fillMaxWidth().toAttrs()) {
        session.veldekarDates.forEach { id ->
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
                    src = session.cardImage,
                    alt = "",
                    width = SESSION_CARD_IMAGE_WIDTH,
                    height = SESSION_CARD_IMAGE_HEIGHT,
                    eager = eagerImage,
                    highPriority = highPriorityImage,
                    modifier = SessionListItemImgElementStyle.toModifier(),
                )
                if (session.isAiImage) {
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
            Link(
                path = path,
                modifier = SessionListItemLinkStyle.toModifier(),
            ) {
                Div(SessionListItemTextColumnStyle.toModifier().toAttrs()) {
                    LocalizedSessionDate(session.date, modifier = Modifier.classNames("session-date-link"))
                    H2(
                        Modifier
                            .margin(0.px)
                            .fontSize(1.1.cssRem)
                            .fontWeight(700)
                            .lineHeight(1.5)
                            .toAttrs()
                    ) {
                        if (session.isAiText) {
                            AiTextSparkle()
                        }
                        SpanText(
                            session.title,
                            modifier = SessionListItemTitleStyle.toModifier()
                        )
                    }
                    Div {
                        if (session.isAiText) {
                            AiTextSparkle()
                        }
                        SpanText(
                            session.description,
                            modifier = SessionListItemDescriptionStyle.toModifier()
                        )
                    }
                }
            }
        }
    }
}
