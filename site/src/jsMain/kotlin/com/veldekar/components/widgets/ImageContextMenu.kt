package com.veldekar.components.widgets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.varabyte.kobweb.compose.css.AlignItems
import com.varabyte.kobweb.compose.css.AnimationIterationCount
import com.varabyte.kobweb.compose.css.Cursor
import com.varabyte.kobweb.compose.css.FontWeight
import com.varabyte.kobweb.compose.css.JustifyContent
import com.varabyte.kobweb.compose.css.Overflow
import com.varabyte.kobweb.compose.css.TextDecorationLine
import com.varabyte.kobweb.compose.css.WhiteSpace
import com.varabyte.kobweb.compose.dom.refScope
import com.varabyte.kobweb.compose.foundation.layout.Box
import com.varabyte.kobweb.compose.foundation.layout.BoxScope
import com.varabyte.kobweb.compose.ui.Alignment
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.graphics.Colors
import com.varabyte.kobweb.compose.ui.modifiers.alignItems
import com.varabyte.kobweb.compose.ui.modifiers.animation
import com.varabyte.kobweb.compose.ui.modifiers.ariaHidden
import com.varabyte.kobweb.compose.ui.modifiers.backgroundColor
import com.varabyte.kobweb.compose.ui.modifiers.border
import com.varabyte.kobweb.compose.ui.modifiers.borderBottom
import com.varabyte.kobweb.compose.ui.modifiers.borderRadius
import com.varabyte.kobweb.compose.ui.modifiers.borderTop
import com.varabyte.kobweb.compose.ui.modifiers.bottom
import com.varabyte.kobweb.compose.ui.modifiers.boxShadow
import com.varabyte.kobweb.compose.ui.modifiers.color
import com.varabyte.kobweb.compose.ui.modifiers.cursor
import com.varabyte.kobweb.compose.ui.modifiers.display
import com.varabyte.kobweb.compose.ui.modifiers.flexGrow
import com.varabyte.kobweb.compose.ui.modifiers.flexShrink
import com.varabyte.kobweb.compose.ui.modifiers.fontSize
import com.varabyte.kobweb.compose.ui.modifiers.fontWeight
import com.varabyte.kobweb.compose.ui.modifiers.gap
import com.varabyte.kobweb.compose.ui.modifiers.height
import com.varabyte.kobweb.compose.ui.modifiers.justifyContent
import com.varabyte.kobweb.compose.ui.modifiers.left
import com.varabyte.kobweb.compose.ui.modifiers.margin
import com.varabyte.kobweb.compose.ui.modifiers.maxHeight
import com.varabyte.kobweb.compose.ui.modifiers.maxWidth
import com.varabyte.kobweb.compose.ui.modifiers.minHeight
import com.varabyte.kobweb.compose.ui.modifiers.minWidth
import com.varabyte.kobweb.compose.ui.modifiers.onClick
import com.varabyte.kobweb.compose.ui.modifiers.onContextMenu
import com.varabyte.kobweb.compose.ui.modifiers.onMouseDown
import com.varabyte.kobweb.compose.ui.modifiers.onTouchStart
import com.varabyte.kobweb.compose.ui.modifiers.overflow
import com.varabyte.kobweb.compose.ui.modifiers.padding
import com.varabyte.kobweb.compose.ui.modifiers.position
import com.varabyte.kobweb.compose.ui.modifiers.right
import com.varabyte.kobweb.compose.ui.modifiers.textDecorationLine
import com.varabyte.kobweb.compose.ui.modifiers.top
import com.varabyte.kobweb.compose.ui.modifiers.translateY
import com.varabyte.kobweb.compose.ui.modifiers.whiteSpace
import com.varabyte.kobweb.compose.ui.modifiers.width
import com.varabyte.kobweb.compose.ui.modifiers.zIndex
import com.varabyte.kobweb.compose.ui.styleModifier
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.silk.components.icons.CheckIcon
import com.varabyte.kobweb.silk.components.icons.ClipboardIcon
import com.varabyte.kobweb.silk.components.icons.CloseIcon
import com.varabyte.kobweb.silk.components.text.SpanText
import com.varabyte.kobweb.silk.style.CssStyle
import com.varabyte.kobweb.silk.style.animation.Keyframes
import com.varabyte.kobweb.silk.style.base
import com.varabyte.kobweb.silk.style.selectors.hover
import com.varabyte.kobweb.silk.style.toModifier
import com.varabyte.kobweb.silk.theme.colors.ColorMode
import com.varabyte.kobweb.silk.theme.colors.palette.color
import com.varabyte.kobweb.silk.theme.colors.palette.toPalette
import com.veldekar.toSitePalette
import kotlinx.browser.document
import kotlinx.browser.window
import org.jetbrains.compose.web.css.AnimationDirection
import org.jetbrains.compose.web.css.AnimationFillMode
import org.jetbrains.compose.web.css.AnimationTimingFunction
import org.jetbrains.compose.web.css.CSSMediaQuery
import org.jetbrains.compose.web.css.DisplayStyle
import org.jetbrains.compose.web.css.LineStyle
import org.jetbrains.compose.web.css.Position
import org.jetbrains.compose.web.css.StylePropertyValue
import org.jetbrains.compose.web.css.cssRem
import org.jetbrains.compose.web.css.ms
import org.jetbrains.compose.web.css.percent
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.css.vh
import org.jetbrains.compose.web.dom.A
import org.jetbrains.compose.web.dom.Button
import org.jetbrains.compose.web.dom.Div
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLTextAreaElement
import org.w3c.dom.events.Event
import org.w3c.dom.events.KeyboardEvent
import kotlin.js.Date
import kotlin.math.abs

private const val VIEWPORT_MARGIN_PX = 8.0
private const val COPY_FEEDBACK_CLOSE_DELAY_MS = 800
private const val LONG_PRESS_DELAY_MS = 450
private const val LONG_PRESS_MOVE_TOLERANCE_PX = 10.0
private const val SUPPRESS_CLICK_WINDOW_MS = 700.0
private const val SUPPRESS_CONTEXT_MENU_WINDOW_MS = 800.0
private const val MOBILE_BREAKPOINT_PX = 768
private const val HAPTIC_FEEDBACK_MS = 10

/**
 * How the image menu was invoked, used to select floating menu vs. bottom sheet presentation.
 */
enum class ImageContextMenuTrigger {
    CONTEXT_MENU,
    LONG_PRESS,
}

/**
 * Represents a labeled image URL surfaced in the image context menu.
 */
@Immutable
data class ImageMenuItem(
    val label: String,
    val url: String,
)

/**
 * UI state for the image context menu / mobile bottom sheet.
 */
@Immutable
data class ImageContextMenuState(
    val x: Double,
    val y: Double,
    val items: List<ImageMenuItem>,
    val trigger: ImageContextMenuTrigger = ImageContextMenuTrigger.CONTEXT_MENU,
)

val ImageContextMenuTargetStyle = CssStyle {
    base {
        Modifier.styleModifier {
            property("-webkit-touch-callout", "none")
            property("-webkit-user-select", "none")
            property("user-select", "none")
        }
    }
    // Keep desktop mouse Shift+Right-Click hitting the <img> directly, while preventing iOS/Android
    // touch browsers from launching native image-lift / Save-to-Photos / Live Text callouts.
    cssRule(CSSMediaQuery.MediaFeature("hover", StylePropertyValue("none")), " img") {
        Modifier.styleModifier {
            property("pointer-events", "none")
            property("-webkit-user-drag", "none")
        }
    }
    cssRule(CSSMediaQuery.MediaFeature("pointer", StylePropertyValue("coarse")), " img") {
        Modifier.styleModifier {
            property("pointer-events", "none")
            property("-webkit-user-drag", "none")
        }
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

val ImageContextMenuSheetSlideUpAnim = Keyframes {
    from {
        Modifier.translateY(100.percent)
    }
    to {
        Modifier.translateY(0.percent)
    }
}

val ImageContextMenuSheetBackdropStyle = CssStyle.base {
    Modifier
        .position(Position.Fixed)
        .styleModifier {
            property("inset", "0")
        }
        .zIndex(1000)
        .backgroundColor(Colors.Black.copyf(alpha = 0.45f))
}

val ImageContextMenuSheetStyle = CssStyle {
    base {
        Modifier
            .position(Position.Fixed)
            .zIndex(1001)
            .left(0.px)
            .right(0.px)
            .bottom(0.px)
            .width(100.percent)
            .maxWidth(30.cssRem)
            .backgroundColor(colorMode.toSitePalette().nearBackground)
            .borderTop(1.px, LineStyle.Solid, colorMode.toPalette().color.toRgb().copyf(alpha = 0.16f))
            .borderRadius(topLeft = 1.cssRem, topRight = 1.cssRem, bottomRight = 0.px, bottomLeft = 0.px)
            .boxShadow(offsetX = 0.px, offsetY = (-4).px, blurRadius = 24.px, color = Colors.Black.copyf(alpha = 0.3f))
            .maxHeight(75.vh)
            .overflow(Overflow.Hidden, Overflow.Auto)
            .animation(
                ImageContextMenuSheetSlideUpAnim.toAnimation(
                    duration = 180.ms,
                    timingFunction = AnimationTimingFunction.EaseOut,
                    direction = AnimationDirection.Normal,
                    iterationCount = AnimationIterationCount.of(1),
                    fillMode = AnimationFillMode.Forwards,
                )
            )
            .styleModifier {
                property("margin-left", "auto")
                property("margin-right", "auto")
                property("padding-top", "0.5rem")
                property("padding-bottom", "calc(0.75rem + env(safe-area-inset-bottom, 0px))")
            }
    }
    cssRule(CSSMediaQuery.MediaFeature("prefers-reduced-motion", StylePropertyValue("reduce"))) {
        Modifier.styleModifier {
            property("animation", "none")
        }
    }
}

val ImageContextMenuSheetHandleStyle = CssStyle.base {
    Modifier
        .width(2.25.cssRem)
        .height(0.25.cssRem)
        .borderRadius(999.px)
        .backgroundColor(colorMode.toPalette().color.toRgb().copyf(alpha = 0.25f))
        .styleModifier {
            property("margin", "0 auto 0.35rem auto")
        }
}

val ImageContextMenuSheetHeaderStyle = CssStyle.base {
    Modifier
        .display(DisplayStyle.Flex)
        .alignItems(AlignItems.Center)
        .justifyContent(JustifyContent.SpaceBetween)
        .padding(top = 0.15.cssRem, right = 0.5.cssRem, bottom = 0.35.cssRem, left = 1.cssRem)
        .borderBottom(1.px, LineStyle.Solid, colorMode.toPalette().color.toRgb().copyf(alpha = 0.12f))
}

val ImageContextMenuSheetCloseButtonStyle = CssStyle {
    base {
        Modifier
            .minWidth(44.px)
            .minHeight(44.px)
            .display(DisplayStyle.Flex)
            .alignItems(AlignItems.Center)
            .justifyContent(JustifyContent.Center)
            .backgroundColor(Colors.Transparent)
            .border(0.px)
            .borderRadius(50.percent)
            .color(colorMode.toPalette().color)
            .cursor(Cursor.Pointer)
    }
    hover {
        Modifier.backgroundColor(colorMode.toPalette().color.toRgb().copyf(alpha = 0.08f))
    }
}

val ImageContextMenuSheetItemStyle = CssStyle {
    base {
        Modifier
            .minHeight(52.px)
            .display(DisplayStyle.Flex)
            .alignItems(AlignItems.Center)
            .justifyContent(JustifyContent.SpaceBetween)
            .gap(0.75.cssRem)
            .padding(top = 0.25.cssRem, right = 0.75.cssRem, bottom = 0.25.cssRem, left = 1.cssRem)
    }
    hover {
        Modifier.backgroundColor(colorMode.toPalette().color.toRgb().copyf(alpha = 0.06f))
    }
}

val ImageContextMenuSheetLinkStyle = CssStyle.base {
    Modifier
        .flexGrow(1f)
        .display(DisplayStyle.Flex)
        .alignItems(AlignItems.Center)
        .minHeight(48.px)
        .padding(topBottom = 0.5.cssRem)
        .color(colorMode.toPalette().color)
        .textDecorationLine(TextDecorationLine.None)
        .fontSize(1.cssRem)
        .whiteSpace(WhiteSpace.Normal)
        .cursor(Cursor.Pointer)
}

val ImageContextMenuSheetCopyButtonStyle = CssStyle {
    base {
        Modifier
            .flexShrink(0f)
            .minHeight(44.px)
            .minWidth(5.5.cssRem)
            .padding(topBottom = 0.45.cssRem, leftRight = 0.85.cssRem)
            .borderRadius(0.45.cssRem)
            .border(1.px, LineStyle.Solid, colorMode.toPalette().color.toRgb().copyf(alpha = 0.2f))
            .backgroundColor(Colors.Transparent)
            .color(colorMode.toPalette().color)
            .display(DisplayStyle.Flex)
            .alignItems(AlignItems.Center)
            .justifyContent(JustifyContent.Center)
            .gap(0.35.cssRem)
            .fontSize(0.9.cssRem)
            .cursor(Cursor.Pointer)
    }
    hover {
        Modifier.backgroundColor(colorMode.toPalette().color.toRgb().copyf(alpha = 0.1f))
    }
}

/**
 * Wraps an image thumbnail so desktop Shift-free right-click AND mobile long-press open the image
 * menu without interfering with vertical touch scrolling or native Shift+Right-Click.
 */
@Composable
fun ImageContextMenuTarget(
    onOpen: ((x: Double, y: Double, trigger: ImageContextMenuTrigger) -> Unit)?,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    onTap: ((metaOrCtrlKey: Boolean) -> Unit)? = null,
    onMiddleClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val latestOnOpen by rememberUpdatedState(onOpen)
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnMiddleClick by rememberUpdatedState(onMiddleClick)
    var targetElement by remember { mutableStateOf<HTMLElement?>(null) }

    val hasOpenHandler = onOpen != null
    val hasTapHandler = onTap != null
    val hasMiddleClickHandler = onMiddleClick != null

    DisposableEffect(targetElement, hasOpenHandler, hasTapHandler, hasMiddleClickHandler) {
        val element = targetElement
        val cleanup = if (element != null && (hasOpenHandler || hasTapHandler || hasMiddleClickHandler)) {
            attachTargetListeners(
                element = element,
                canOpen = hasOpenHandler,
                onOpen = { x, y, trigger -> latestOnOpen?.invoke(x, y, trigger) },
                onTap = if (hasTapHandler) { metaOrCtrl -> latestOnTap?.invoke(metaOrCtrl) } else null,
                onMiddleClick = if (hasMiddleClickHandler) { -> latestOnMiddleClick?.invoke() } else null,
            )
        } else {
            null
        }
        onDispose { cleanup?.invoke() }
    }

    Box(
        modifier = modifier.then(if (hasOpenHandler) ImageContextMenuTargetStyle.toModifier() else Modifier),
        contentAlignment = contentAlignment,
        ref = refScope {
            ref { element ->
                targetElement = element
            }
        },
        content = content,
    )
}

private fun attachTargetListeners(
    element: HTMLElement,
    canOpen: Boolean,
    onOpen: (x: Double, y: Double, trigger: ImageContextMenuTrigger) -> Unit,
    onTap: ((metaOrCtrlKey: Boolean) -> Unit)?,
    onMiddleClick: (() -> Unit)?,
): () -> Unit {
    val passiveOptions = js("({ passive: true })")
    val captureOptions = js("({ capture: true })")

    var timerId: Int? = null
    var startX = 0.0
    var startY = 0.0
    var touchActive = false
    var longPressFired = false
    var suppressClickUntil = 0.0
    var suppressContextMenuUntil = 0.0

    fun cancelTimer() {
        timerId?.let { window.clearTimeout(it) }
        timerId = null
    }

    val onTouchStart: (Event) -> Unit = { event ->
        if (canOpen) {
            val touches = event.asDynamic().touches
            val touchCount = (touches?.length as? Number)?.toInt() ?: 0
            if (touchCount == 1) {
                touchActive = true
                longPressFired = false
                suppressClickUntil = 0.0
                startX = (touches[0].clientX as Number).toDouble()
                startY = (touches[0].clientY as Number).toDouble()
                cancelTimer()
                timerId = window.setTimeout(
                    {
                        timerId = null
                        longPressFired = true
                        val now = Date.now()
                        suppressClickUntil = now + SUPPRESS_CLICK_WINDOW_MS
                        suppressContextMenuUntil = now + SUPPRESS_CONTEXT_MENU_WINDOW_MS
                        val hapticFeedbackMs = HAPTIC_FEEDBACK_MS
                        safelyVibrate(hapticFeedbackMs)
                        onOpen(startX, startY, ImageContextMenuTrigger.LONG_PRESS)
                    },
                    LONG_PRESS_DELAY_MS,
                )
            } else {
                cancelTimer()
            }
        }
    }

    val onTouchMove: (Event) -> Unit = { event ->
        if (timerId != null) {
            val touches = event.asDynamic().touches
            val touchCount = (touches?.length as? Number)?.toInt() ?: 0
            if (touchCount != 1) {
                cancelTimer()
            } else {
                val dx = abs((touches[0].clientX as Number).toDouble() - startX)
                val dy = abs((touches[0].clientY as Number).toDouble() - startY)
                if (dx > LONG_PRESS_MOVE_TOLERANCE_PX || dy > LONG_PRESS_MOVE_TOLERANCE_PX) {
                    cancelTimer()
                }
            }
        }
    }

    val onTouchEnd: (Event) -> Unit = { event ->
        touchActive = false
        cancelTimer()
        if (longPressFired) {
            event.preventDefault()
            longPressFired = false
        }
    }

    val onTouchCancel: (Event) -> Unit = { _ ->
        touchActive = false
        longPressFired = false
        cancelTimer()
    }

    val onWindowScroll: (Event) -> Unit = { _ ->
        cancelTimer()
    }

    val onContextMenu: (Event) -> Unit = { event ->
        if (canOpen && event.asDynamic().shiftKey != true) {
            event.preventDefault()
            event.stopPropagation()
            cancelTimer()
            if (Date.now() >= suppressContextMenuUntil) {
                val isTouchContext = touchActive || event.asDynamic().pointerType == "touch"
                if (isTouchContext) {
                    longPressFired = true
                    suppressClickUntil = Date.now() + SUPPRESS_CLICK_WINDOW_MS
                }
                val clientX = (event.asDynamic().clientX as Number).toDouble()
                val clientY = (event.asDynamic().clientY as Number).toDouble()
                val trigger = if (isTouchContext) {
                    ImageContextMenuTrigger.LONG_PRESS
                } else {
                    ImageContextMenuTrigger.CONTEXT_MENU
                }
                onOpen(clientX, clientY, trigger)
            }
        }
    }

    val onClickCapture: (Event) -> Unit = { event ->
        if (Date.now() < suppressClickUntil) {
            event.preventDefault()
            event.stopPropagation()
        } else if (onTap != null) {
            val dynamicEvent = event.asDynamic()
            val metaOrCtrl = dynamicEvent.metaKey == true || dynamicEvent.ctrlKey == true
            onTap(metaOrCtrl)
        }
    }

    val onAuxClick: (Event) -> Unit = { event ->
        if (onMiddleClick != null && (event.asDynamic().button as? Number)?.toInt() == 1) {
            event.preventDefault()
            onMiddleClick()
        }
    }

    if (canOpen) {
        element.addEventListener("touchstart", onTouchStart, passiveOptions)
        element.addEventListener("touchmove", onTouchMove, passiveOptions)
        element.addEventListener("touchend", onTouchEnd)
        element.addEventListener("touchcancel", onTouchCancel)
        element.addEventListener("contextmenu", onContextMenu)
        window.addEventListener("scroll", onWindowScroll, passiveOptions)
    }
    element.addEventListener("click", onClickCapture, captureOptions)
    if (onMiddleClick != null) {
        element.addEventListener("auxclick", onAuxClick)
    }

    return {
        cancelTimer()
        if (canOpen) {
            element.removeEventListener("touchstart", onTouchStart, passiveOptions)
            element.removeEventListener("touchmove", onTouchMove, passiveOptions)
            element.removeEventListener("touchend", onTouchEnd)
            element.removeEventListener("touchcancel", onTouchCancel)
            element.removeEventListener("contextmenu", onContextMenu)
            window.removeEventListener("scroll", onWindowScroll, passiveOptions)
        }
        element.removeEventListener("click", onClickCapture, captureOptions)
        if (onMiddleClick != null) {
            element.removeEventListener("auxclick", onAuxClick)
        }
    }
}

private fun safelyVibrate(hapticFeedbackMs: Int) {
    @Suppress("RETURN_VALUE_NOT_USED")
    runCatching { window.navigator.asDynamic().vibrate(hapticFeedbackMs) }
}

/**
 * Renders either a floating desktop context menu or a mobile bottom sheet listing full-sized and
 * additional image URLs.
 */
@Composable
fun ImageContextMenu(
    state: ImageContextMenuState,
    onClose: () -> Unit,
) {
    val palette = ColorMode.current.toSitePalette()
    val isBottomSheet = remember(state) {
        state.trigger == ImageContextMenuTrigger.LONG_PRESS || window.innerWidth < MOBILE_BREAKPOINT_PX
    }
    var position by remember(state) { mutableStateOf(state.x to state.y) }
    var copiedUrl by remember(state) { mutableStateOf<String?>(null) }
    var closeTimerId by remember(state) { mutableStateOf<Int?>(null) }
    var backdropPressed by remember(state) { mutableStateOf(false) }

    DisposableEffect(state, isBottomSheet) {
        val onKeyDown: (Event) -> Unit = { event ->
            if ((event as? KeyboardEvent)?.key == "Escape") {
                onClose()
            }
        }
        val onViewportChange: (Event) -> Unit = { _ -> onClose() }

        document.addEventListener("keydown", onKeyDown)
        if (!isBottomSheet) {
            window.addEventListener("scroll", onViewportChange)
            window.addEventListener("resize", onViewportChange)
        }

        onDispose {
            document.removeEventListener("keydown", onKeyDown)
            if (!isBottomSheet) {
                window.removeEventListener("scroll", onViewportChange)
                window.removeEventListener("resize", onViewportChange)
            }
            closeTimerId?.let { window.clearTimeout(it) }
        }
    }

    val backdropModifier = if (isBottomSheet) {
        ImageContextMenuSheetBackdropStyle.toModifier()
    } else {
        ImageContextMenuBackdropStyle.toModifier()
    }

    Div(
        backdropModifier
            .onMouseDown { backdropPressed = true }
            .onTouchStart { backdropPressed = true }
            .onClick {
                if (backdropPressed) {
                    onClose()
                }
            }
            .onContextMenu { event ->
                event.preventDefault()
                onClose()
            }
            .toAttrs()
    )

    val handleCopyClick: (String) -> Unit = { url ->
        copyImageUrlToClipboard(resolveAbsoluteImageUrl(url)) {
            copiedUrl = url
            closeTimerId?.let { window.clearTimeout(it) }
            closeTimerId = window.setTimeout(
                { onClose() },
                COPY_FEEDBACK_CLOSE_DELAY_MS,
            )
        }
    }

    if (isBottomSheet) {
        ImageContextMenuBottomSheet(
            items = state.items,
            copiedUrl = copiedUrl,
            primaryColor = palette.brand.primary,
            onClose = onClose,
            onCopy = handleCopyClick,
        )
    } else {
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
                        position = state.x.coerceIn(VIEWPORT_MARGIN_PX, maxX) to
                            state.y.coerceIn(VIEWPORT_MARGIN_PX, maxY)
                        onDispose {}
                    }
                }
        ) {
            state.items.forEach { item ->
                ImageContextMenuFloatingItem(
                    item = item,
                    isCopied = copiedUrl == item.url,
                    primaryColor = palette.brand.primary,
                    onClose = onClose,
                    onCopy = { handleCopyClick(item.url) },
                )
            }
        }
    }
}

@Composable
private fun ImageContextMenuFloatingItem(
    item: ImageMenuItem,
    isCopied: Boolean,
    primaryColor: com.varabyte.kobweb.compose.ui.graphics.Color,
    onClose: () -> Unit,
    onCopy: () -> Unit,
) {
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
                .then(if (isCopied) Modifier.color(primaryColor) else Modifier)
                .toAttrs {
                    attr("type", "button")
                    attr("aria-label", "Copy URL for ${item.label}")
                    onClick { event ->
                        event.stopPropagation()
                        onCopy()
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

@Composable
private fun ImageContextMenuBottomSheet(
    items: List<ImageMenuItem>,
    copiedUrl: String?,
    primaryColor: com.varabyte.kobweb.compose.ui.graphics.Color,
    onClose: () -> Unit,
    onCopy: (String) -> Unit,
) {
    Div(
        ImageContextMenuSheetStyle.toModifier()
            .onContextMenu { event ->
                event.preventDefault()
                event.stopPropagation()
            }
            .toAttrs {
                attr("role", "dialog")
                attr("aria-modal", "true")
                attr("aria-label", "Image actions")
                attr("tabindex", "-1")
                ref { element ->
                    (element as? HTMLElement)?.focus()
                    onDispose {}
                }
            }
    ) {
        Div(ImageContextMenuSheetHandleStyle.toModifier().ariaHidden(true).toAttrs())

        Div(ImageContextMenuSheetHeaderStyle.toModifier().toAttrs()) {
            SpanText(
                if (items.size == 1) "Image" else "Images",
                modifier = Modifier.fontWeight(FontWeight.SemiBold).fontSize(0.95.cssRem),
            )
            Button(
                attrs = ImageContextMenuSheetCloseButtonStyle.toModifier().toAttrs {
                    attr("type", "button")
                    attr("aria-label", "Close image menu")
                    onClick { event ->
                        event.stopPropagation()
                        onClose()
                    }
                }
            ) {
                CloseIcon(Modifier.ariaHidden(true))
            }
        }

        items.forEach { (val label, val url) ->
            val isCopied = copiedUrl == url
            Div(ImageContextMenuSheetItemStyle.toModifier().toAttrs()) {
                A(
                    href = resolveImageHref(url),
                    attrs = ImageContextMenuSheetLinkStyle.toModifier().toAttrs {
                        attr("target", "_blank")
                        attr("rel", "noopener noreferrer")
                        onClick { onClose() }
                    }
                ) {
                    SpanText(label)
                }

                Button(
                    attrs = ImageContextMenuSheetCopyButtonStyle.toModifier()
                        .then(if (isCopied) Modifier.color(primaryColor) else Modifier)
                        .toAttrs {
                            attr("type", "button")
                            attr("aria-label", "Copy URL for $label")
                            onClick { event ->
                                event.stopPropagation()
                                onCopy(url)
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
    if (clipboard?.writeText != null) {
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
    textarea.readOnly = true
    textarea.style.position = "fixed"
    textarea.style.opacity = "0"
    textarea.style.fontSize = "16px"
    body.appendChild(textarea)
    textarea.focus()
    textarea.select()
    val copied = runCatching { document.execCommand("copy") }.getOrDefault(false)
    body.removeChild(textarea)
    return copied
}
