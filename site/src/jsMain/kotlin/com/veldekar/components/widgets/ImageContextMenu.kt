package com.veldekar.components.widgets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.varabyte.kobweb.compose.css.AlignItems
import com.varabyte.kobweb.compose.css.Cursor
import com.varabyte.kobweb.compose.css.JustifyContent
import com.varabyte.kobweb.compose.css.TextDecorationLine
import com.varabyte.kobweb.compose.css.WhiteSpace
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.graphics.Colors
import com.varabyte.kobweb.compose.ui.modifiers.alignItems
import com.varabyte.kobweb.compose.ui.modifiers.ariaHidden
import com.varabyte.kobweb.compose.ui.modifiers.backgroundColor
import com.varabyte.kobweb.compose.ui.modifiers.border
import com.varabyte.kobweb.compose.ui.modifiers.borderRadius
import com.varabyte.kobweb.compose.ui.modifiers.boxShadow
import com.varabyte.kobweb.compose.ui.modifiers.color
import com.varabyte.kobweb.compose.ui.modifiers.cursor
import com.varabyte.kobweb.compose.ui.modifiers.display
import com.varabyte.kobweb.compose.ui.modifiers.flexGrow
import com.varabyte.kobweb.compose.ui.modifiers.flexShrink
import com.varabyte.kobweb.compose.ui.modifiers.fontSize
import com.varabyte.kobweb.compose.ui.modifiers.gap
import com.varabyte.kobweb.compose.ui.modifiers.justifyContent
import com.varabyte.kobweb.compose.ui.modifiers.left
import com.varabyte.kobweb.compose.ui.modifiers.margin
import com.varabyte.kobweb.compose.ui.modifiers.maxWidth
import com.varabyte.kobweb.compose.ui.modifiers.minWidth
import com.varabyte.kobweb.compose.ui.modifiers.onClick
import com.varabyte.kobweb.compose.ui.modifiers.onContextMenu
import com.varabyte.kobweb.compose.ui.modifiers.padding
import com.varabyte.kobweb.compose.ui.modifiers.position
import com.varabyte.kobweb.compose.ui.modifiers.textDecorationLine
import com.varabyte.kobweb.compose.ui.modifiers.top
import com.varabyte.kobweb.compose.ui.modifiers.whiteSpace
import com.varabyte.kobweb.compose.ui.modifiers.zIndex
import com.varabyte.kobweb.compose.ui.styleModifier
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.silk.components.icons.CheckIcon
import com.varabyte.kobweb.silk.components.icons.ClipboardIcon
import com.varabyte.kobweb.silk.components.text.SpanText
import com.varabyte.kobweb.silk.style.CssStyle
import com.varabyte.kobweb.silk.style.base
import com.varabyte.kobweb.silk.style.selectors.hover
import com.varabyte.kobweb.silk.style.toModifier
import com.varabyte.kobweb.silk.theme.colors.ColorMode
import com.varabyte.kobweb.silk.theme.colors.palette.color
import com.varabyte.kobweb.silk.theme.colors.palette.toPalette
import com.veldekar.toSitePalette
import kotlinx.browser.document
import kotlinx.browser.window
import org.jetbrains.compose.web.css.DisplayStyle
import org.jetbrains.compose.web.css.LineStyle
import org.jetbrains.compose.web.css.Position
import org.jetbrains.compose.web.css.cssRem
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.A
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.w3c.dom.HTMLTextAreaElement
import org.w3c.dom.events.Event
import org.w3c.dom.events.KeyboardEvent

private const val VIEWPORT_MARGIN_PX = 8.0
private const val COPY_FEEDBACK_CLOSE_DELAY_MS = 800

/**
 * Represents a labeled image URL surfaced in the image right-click context menu.
 */
data class ImageMenuItem(
    val label: String,
    val url: String,
)

/**
 * UI state for the image right-click context menu.
 */
data class ImageContextMenuState(
    val x: Double,
    val y: Double,
    val items: List<ImageMenuItem>,
)

/**
 * Attaches a right-click context menu handler that passes viewport coordinates to [onOpen].
 * Shift+Right-Click is left unhandled so users can still open the native browser context menu.
 */
fun Modifier.imageContextMenu(onOpen: (x: Double, y: Double) -> Unit): Modifier =
    onContextMenu { event ->
        if (event.nativeEvent.asDynamic().shiftKey != true) {
            event.preventDefault()
            event.stopPropagation()
            onOpen(event.clientX.toDouble(), event.clientY.toDouble())
        }
    }

val ImageContextMenuBackdropStyle = CssStyle.base {
    Modifier
        .position(Position.Fixed)
        .styleModifier {
            property("inset", "0")
        }
        .zIndex(1000)
        .backgroundColor(Colors.Transparent)
}

val ImageContextMenuStyle = CssStyle.base {
    Modifier
        .position(Position.Fixed)
        .zIndex(1001)
        .backgroundColor(colorMode.toSitePalette().nearBackground)
        .border(1.px, LineStyle.Solid, colorMode.toPalette().color.toRgb().copyf(alpha = 0.16f))
        .borderRadius(0.5.cssRem)
        .boxShadow(offsetX = 0.px, offsetY = 4.px, blurRadius = 16.px, color = Colors.Black.copyf(alpha = 0.25f))
        .padding(topBottom = 0.35.cssRem)
        .minWidth(14.cssRem)
        .maxWidth(22.cssRem)
}

val ImageContextMenuItemStyle = CssStyle {
    base {
        Modifier
            .display(DisplayStyle.Flex)
            .alignItems(AlignItems.Center)
            .justifyContent(JustifyContent.SpaceBetween)
            .gap(0.5.cssRem)
    }
    hover {
        Modifier.backgroundColor(colorMode.toPalette().color.toRgb().copyf(alpha = 0.08f))
    }
}

val ImageContextMenuLinkStyle = CssStyle.base {
    Modifier
        .flexGrow(1f)
        .padding(top = 0.5.cssRem, right = 0.25.cssRem, bottom = 0.5.cssRem, left = 0.85.cssRem)
        .color(colorMode.toPalette().color)
        .textDecorationLine(TextDecorationLine.None)
        .fontSize(0.95.cssRem)
        .whiteSpace(WhiteSpace.NoWrap)
        .cursor(Cursor.Pointer)
}

val ImageContextMenuCopyButtonStyle = CssStyle {
    base {
        Modifier
            .flexShrink(0f)
            .margin(right = 0.5.cssRem)
            .padding(topBottom = 0.25.cssRem, leftRight = 0.55.cssRem)
            .borderRadius(0.35.cssRem)
            .border(1.px, LineStyle.Solid, colorMode.toPalette().color.toRgb().copyf(alpha = 0.2f))
            .backgroundColor(Colors.Transparent)
            .color(colorMode.toPalette().color)
            .display(DisplayStyle.Flex)
            .alignItems(AlignItems.Center)
            .gap(0.3.cssRem)
            .fontSize(0.8.cssRem)
            .cursor(Cursor.Pointer)
    }
    hover {
        Modifier.backgroundColor(colorMode.toPalette().color.toRgb().copyf(alpha = 0.1f))
    }
}

/**
 * Renders a floating right-click menu listing full-sized and additional image URLs.
 */
@Composable
fun ImageContextMenu(
    state: ImageContextMenuState,
    onClose: () -> Unit,
) {
    val palette = ColorMode.current.toSitePalette()
    var position by remember(state) { mutableStateOf(state.x to state.y) }
    var copiedUrl by remember(state) { mutableStateOf<String?>(null) }
    var closeTimerId by remember(state) { mutableStateOf<Int?>(null) }

    DisposableEffect(state) {
        val onKeyDown: (Event) -> Unit = { event ->
            if ((event as? KeyboardEvent)?.key == "Escape") {
                onClose()
            }
        }
        val onViewportChange: (Event) -> Unit = { _ -> onClose() }

        document.addEventListener("keydown", onKeyDown)
        window.addEventListener("scroll", onViewportChange)
        window.addEventListener("resize", onViewportChange)

        onDispose {
            document.removeEventListener("keydown", onKeyDown)
            window.removeEventListener("scroll", onViewportChange)
            window.removeEventListener("resize", onViewportChange)
            closeTimerId?.let { window.clearTimeout(it) }
        }
    }

    Div(
        ImageContextMenuBackdropStyle.toModifier()
            .onClick { onClose() }
            .onContextMenu { event ->
                event.preventDefault()
                onClose()
            }
            .toAttrs()
    )

    Div(
        ImageContextMenuStyle.toModifier()
            .left(position.first.px)
            .top(position.second.px)
            .onContextMenu { event ->
                event.preventDefault()
                event.stopPropagation()
            }
            .toAttrs {
                attr("role", "menu")
                ref { element ->
                    val rect = element.getBoundingClientRect()
                    val maxX = (window.innerWidth.toDouble() - rect.width - VIEWPORT_MARGIN_PX)
                        .coerceAtLeast(VIEWPORT_MARGIN_PX)
                    val maxY = (window.innerHeight.toDouble() - rect.height - VIEWPORT_MARGIN_PX)
                        .coerceAtLeast(VIEWPORT_MARGIN_PX)
                    position = state.x.coerceIn(VIEWPORT_MARGIN_PX, maxX) to state.y.coerceIn(VIEWPORT_MARGIN_PX, maxY)
                    onDispose {}
                }
            }
    ) {
        state.items.forEach { item ->
            val isCopied = copiedUrl == item.url
            Div(ImageContextMenuItemStyle.toModifier().toAttrs()) {
                A(
                    href = resolveImageHref(item.url),
                    attrs = ImageContextMenuLinkStyle.toModifier().toAttrs {
                        attr("target", "_blank")
                        attr("rel", "noopener noreferrer")
                        attr("role", "menuitem")
                        onClick { onClose() }
                    }
                ) {
                    SpanText(item.label)
                }

                Button(
                    attrs = ImageContextMenuCopyButtonStyle.toModifier()
                        .then(if (isCopied) Modifier.color(palette.brand.primary) else Modifier)
                        .toAttrs {
                            attr("type", "button")
                            attr("aria-label", "Copy URL for ${item.label}")
                            onClick { event ->
                                event.stopPropagation()
                                copyImageUrlToClipboard(resolveAbsoluteImageUrl(item.url)) {
                                    copiedUrl = item.url
                                    closeTimerId?.let { window.clearTimeout(it) }
                                    closeTimerId = window.setTimeout(
                                        { onClose() },
                                        COPY_FEEDBACK_CLOSE_DELAY_MS
                                    )
                                }
                            }
                        }
                ) {
                    if (isCopied) {
                        CheckIcon(Modifier.ariaHidden(true))
                        SpanText("Copied")
                    } else {
                        ClipboardIcon(Modifier.ariaHidden(true))
                        SpanText("Copy")
                    }
                }
            }
        }
    }
}

private fun resolveImageHref(url: String): String {
    return if (url.startsWith("http://") || url.startsWith("https://")) {
        url
    } else {
        "/${url.removePrefix("/")}"
    }
}

private fun resolveAbsoluteImageUrl(url: String): String {
    return if (url.startsWith("http://") || url.startsWith("https://")) {
        url
    } else {
        "${window.location.origin}/${url.removePrefix("/")}"
    }
}

private fun copyImageUrlToClipboard(url: String, onSuccess: () -> Unit) {
    val clipboard = window.navigator.asDynamic().clipboard
    if (clipboard != null && clipboard.writeText != null) {
        clipboard.writeText(url).then(
            { onSuccess() },
            {
                if (fallbackCopyToClipboard(url)) {
                    onSuccess()
                }
            }
        )
    } else if (fallbackCopyToClipboard(url)) {
        onSuccess()
    }
}

private fun fallbackCopyToClipboard(text: String): Boolean {
    val body = document.body ?: return false
    val textarea = document.createElement("textarea").unsafeCast<HTMLTextAreaElement>()
    textarea.value = text
    textarea.style.position = "fixed"
    textarea.style.opacity = "0"
    body.appendChild(textarea)
    textarea.focus()
    textarea.select()
    val copied = runCatching { document.execCommand("copy") }.getOrDefault(false)
    body.removeChild(textarea)
    return copied
}
