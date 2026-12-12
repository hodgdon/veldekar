package com.veldekar.components.sections

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.varabyte.kobweb.browser.dom.ElementTarget
import com.varabyte.kobweb.compose.css.AlignItems
import com.varabyte.kobweb.compose.css.FontWeight
import com.varabyte.kobweb.compose.css.JustifyContent
import com.varabyte.kobweb.compose.css.TextAlign
import com.varabyte.kobweb.compose.css.functions.clamp
import com.varabyte.kobweb.compose.dom.refScope
import com.varabyte.kobweb.compose.dom.svg.Path
import com.varabyte.kobweb.compose.foundation.layout.Column
import com.varabyte.kobweb.compose.foundation.layout.Row
import com.varabyte.kobweb.compose.foundation.layout.Spacer
import com.varabyte.kobweb.compose.ui.Alignment.CenterVertically
import com.varabyte.kobweb.compose.ui.Alignment.End
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.graphics.Colors
import com.varabyte.kobweb.compose.ui.modifiers.alignItems
import com.varabyte.kobweb.compose.ui.modifiers.animation
import com.varabyte.kobweb.compose.ui.modifiers.ariaHidden
import com.varabyte.kobweb.compose.ui.modifiers.ariaLabel
import com.varabyte.kobweb.compose.ui.modifiers.backgroundColor
import com.varabyte.kobweb.compose.ui.modifiers.borderRadius
import com.varabyte.kobweb.compose.ui.modifiers.boxShadow
import com.varabyte.kobweb.compose.ui.modifiers.color
import com.varabyte.kobweb.compose.ui.modifiers.display
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxHeight
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.fontSize
import com.varabyte.kobweb.compose.ui.modifiers.fontWeight
import com.varabyte.kobweb.compose.ui.modifiers.gap
import com.varabyte.kobweb.compose.ui.modifiers.height
import com.varabyte.kobweb.compose.ui.modifiers.justifyContent
import com.varabyte.kobweb.compose.ui.modifiers.maxHeight
import com.varabyte.kobweb.compose.ui.modifiers.maxWidth
import com.varabyte.kobweb.compose.ui.modifiers.minHeight
import com.varabyte.kobweb.compose.ui.modifiers.minWidth
import com.varabyte.kobweb.compose.ui.modifiers.onAnimationEnd
import com.varabyte.kobweb.compose.ui.modifiers.onClick
import com.varabyte.kobweb.compose.ui.modifiers.onKeyDown
import com.varabyte.kobweb.compose.ui.modifiers.padding
import com.varabyte.kobweb.compose.ui.modifiers.role
import com.varabyte.kobweb.compose.ui.modifiers.setVariable
import com.varabyte.kobweb.compose.ui.modifiers.tabIndex
import com.varabyte.kobweb.compose.ui.modifiers.textAlign
import com.varabyte.kobweb.compose.ui.modifiers.translateX
import com.varabyte.kobweb.compose.ui.modifiers.width
import com.varabyte.kobweb.compose.ui.modifiers.zIndex
import com.varabyte.kobweb.compose.ui.styleModifier
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.silk.components.graphics.Image
import com.varabyte.kobweb.silk.components.icons.CloseIcon
import com.varabyte.kobweb.silk.components.icons.HamburgerIcon
import com.varabyte.kobweb.silk.components.icons.IconRenderStyle
import com.varabyte.kobweb.silk.components.icons.createIcon
import com.varabyte.kobweb.silk.components.navigation.Link
import com.varabyte.kobweb.silk.components.navigation.UncoloredLinkVariant
import com.varabyte.kobweb.silk.components.navigation.UndecoratedLinkVariant
import com.varabyte.kobweb.silk.components.overlay.AdvancedPopover
import com.varabyte.kobweb.silk.components.overlay.KeepPopupOpenStrategy
import com.varabyte.kobweb.silk.components.overlay.ManualOpenClosePopupStrategy
import com.varabyte.kobweb.silk.components.overlay.OpenClosePopupStrategy
import com.varabyte.kobweb.silk.components.overlay.Overlay
import com.varabyte.kobweb.silk.components.overlay.OverlayVars
import com.varabyte.kobweb.silk.components.overlay.PopupPlacement.BottomRight
import com.varabyte.kobweb.silk.components.overlay.PopupPlacementStrategy
import com.varabyte.kobweb.silk.components.overlay.manual
import com.varabyte.kobweb.silk.components.overlay.never
import com.varabyte.kobweb.silk.style.CssStyle
import com.varabyte.kobweb.silk.style.animation.Keyframes
import com.varabyte.kobweb.silk.style.animation.toAnimation
import com.varabyte.kobweb.silk.style.base
import com.varabyte.kobweb.silk.style.breakpoint.displayIfAtLeast
import com.varabyte.kobweb.silk.style.breakpoint.displayUntil
import com.varabyte.kobweb.silk.style.selectors.hover
import com.varabyte.kobweb.silk.style.toModifier
import com.varabyte.kobweb.silk.theme.colors.ColorMode
import com.varabyte.kobweb.silk.theme.colors.palette.color
import com.varabyte.kobweb.silk.theme.colors.palette.toPalette
import com.veldekar.components.widgets.IconButton
import com.veldekar.model.NavPage
import com.veldekar.toSitePalette
import org.jetbrains.compose.web.css.AnimationDirection
import org.jetbrains.compose.web.css.AnimationFillMode
import org.jetbrains.compose.web.css.AnimationTimingFunction
import org.jetbrains.compose.web.css.DisplayStyle
import org.jetbrains.compose.web.css.cssRem
import org.jetbrains.compose.web.css.keywords.auto
import org.jetbrains.compose.web.css.ms
import org.jetbrains.compose.web.css.percent
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.Nav
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLElement

private const val LOGO_WIDTH = 338
private const val LOGO_HEIGHT = 38

@Composable
private fun MoreVertIcon(modifier: Modifier = Modifier) {
    createIcon(renderStyle = IconRenderStyle.Fill(), attrs = modifier.toAttrs()) {
        Path {
            d(
                "M12 8c1.1 0 2-.9 2-2s-.9-2-2-2-2 .9-2 2 .9 2 2 2z" +
                    "m0 2c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2z" +
                    "m0 6c-1.1 0-2 .9-2 2s.9 2 2 2 2-.9 2-2-.9-2-2-2z"
            )
        }
    }
}

val NavHeaderStyle = CssStyle.base {
    Modifier.fillMaxWidth().padding(leftRight = 1.cssRem, topBottom = 0.5.cssRem).zIndex(50)
}

val NavMenuLinkStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .borderRadius(0.375.cssRem)
    }
    hover {
        Modifier.backgroundColor(colorMode.toPalette().color.toRgb().copyf(alpha = 0.08f))
    }
}

@Composable
private fun NavLink(
    path: String,
    text: String,
    isActive: Boolean,
    fillWidth: Boolean = false,
    justifyContent: JustifyContent = JustifyContent.Center,
    onClick: (() -> Unit)? = null,
) {
    val activeModifier = if (isActive) {
        Modifier
            .fontWeight(FontWeight.Bold)
            .color(ColorMode.current.toSitePalette().brand.primary)
    } else Modifier

    val layoutModifier = if (fillWidth) {
        NavMenuLinkStyle.toModifier().padding(leftRight = 0.75.cssRem)
    } else {
        Modifier.padding(leftRight = 0.5.cssRem)
    }

    Link(
        path,
        text,
        variant = UndecoratedLinkVariant.then(UncoloredLinkVariant),
        modifier = Modifier
            .display(DisplayStyle.Flex)
            .alignItems(AlignItems.Center)
            .justifyContent(justifyContent)
            .minWidth(48.px)
            .minHeight(48.px)
            .then(layoutModifier)
            .then(activeModifier)
            .then(onClick?.let { Modifier.onClick { onClick() } } ?: Modifier)
    )
}

@Composable
private fun MenuItems(
    pages: List<NavPage>,
    currentPath: String,
    fillWidth: Boolean = false,
    justifyContent: JustifyContent = JustifyContent.Center,
    onClick: (() -> Unit)? = null,
) {
    pages.forEach { page ->
        NavLink(
            path = page.path,
            text = page.title,
            isActive = currentPath == page.path,
            fillWidth = fillWidth,
            justifyContent = justifyContent,
            onClick = onClick,
        )
    }
}

@Composable
private fun PrimaryMenuItems(currentPath: String = "", onClick: (() -> Unit)? = null) {
    val pages = NavPage.primary().let { if (currentPath == "/") it.filter { p -> p != NavPage.HOME } else it }
    MenuItems(pages, currentPath, onClick = onClick)
}

@Composable
private fun SecondaryMenuItems(currentPath: String = "", onClick: (() -> Unit)? = null) {
    MenuItems(
        pages = NavPage.secondary(),
        currentPath = currentPath,
        fillWidth = true,
        justifyContent = JustifyContent.FlexStart,
        onClick = onClick,
    )
}

@Composable
private fun AllMenuItems(currentPath: String = "", onClick: (() -> Unit)? = null) {
    val pages = NavPage.all().let { if (currentPath == "/") it.filter { p -> p != NavPage.HOME } else it }
    MenuItems(
        pages = pages,
        currentPath = currentPath,
        fillWidth = true,
        justifyContent = JustifyContent.FlexEnd,
        onClick = onClick,
    )
}

val MoreMenuPopoverStyle = CssStyle.base {
    Modifier
        .backgroundColor(colorMode.toSitePalette().nearBackground)
        .borderRadius(0.5.cssRem)
        .padding(0.5.cssRem)
        .boxShadow(offsetX = 0.px, offsetY = 2.px, blurRadius = 8.px, color = Colors.Black.copyf(alpha = 0.15f))
        .zIndex(200)
}

@Composable
private fun MoreMenuButton(currentPath: String = "") {
    val openCloseStrategy: ManualOpenClosePopupStrategy = remember { OpenClosePopupStrategy.manual() }
    val placementStrategy = remember { PopupPlacementStrategy.of(BottomRight) }
    var triggerButton by remember { mutableStateOf<HTMLButtonElement?>(null) }
    var dialogElement by remember { mutableStateOf<HTMLElement?>(null) }
    var wasOpen by remember { mutableStateOf(false) }

    LaunchedEffect(openCloseStrategy.isOpen) {
        if (openCloseStrategy.isOpen) {
            wasOpen = true
            val firstFocusable = dialogElement?.querySelector("a, button") as? HTMLElement
            (firstFocusable ?: dialogElement)?.focus()
        } else if (wasOpen) {
            wasOpen = false
            triggerButton?.focus()
        }
    }

    IconButton(
        onClick = { openCloseStrategy.isOpen = !openCloseStrategy.isOpen },
        ariaLabel = "Open menu",
        ariaExpanded = openCloseStrategy.isOpen,
        onButtonRef = { triggerButton = it }
    ) {
        MoreVertIcon(Modifier.ariaHidden(true))
    }
    if (openCloseStrategy.isOpen) {
        Overlay(
            Modifier
                .setVariable(OverlayVars.BackgroundColor, Colors.Transparent)
                .onClick { openCloseStrategy.isOpen = false }
        )
    }
    AdvancedPopover(
        target = ElementTarget.PreviousSibling,
        modifier = MoreMenuPopoverStyle.toModifier(),
        openCloseStrategy = openCloseStrategy,
        placementStrategy = placementStrategy,
        keepOpenStrategy = KeepPopupOpenStrategy.never()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .gap(0.25.cssRem)
                .role("dialog")
                .ariaLabel("More navigation pages")
                .tabIndex(-1)
                .styleModifier { property("aria-modal", "true") }
                .onKeyDown { event ->
                    if (event.key == "Escape") {
                        event.stopPropagation()
                        openCloseStrategy.isOpen = false
                    }
                },
            ref = refScope {
                ref { el ->
                    el.setAttribute("aria-modal", "true")
                    dialogElement = el
                }
            }
        ) {
            SecondaryMenuItems(currentPath = currentPath, onClick = { openCloseStrategy.isOpen = false })
        }
    }
}

@Composable
private fun HamburgerButton(
    isOpen: Boolean,
    onButtonRef: (HTMLButtonElement) -> Unit,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        ariaLabel = "Open navigation menu",
        ariaExpanded = isOpen,
        onButtonRef = onButtonRef
    ) {
        HamburgerIcon(Modifier.ariaHidden(true))
    }
}

@Composable
private fun CloseButton(
    onButtonRef: ((HTMLButtonElement) -> Unit)? = null,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick, ariaLabel = "Close menu", onButtonRef = onButtonRef) {
        CloseIcon(Modifier.ariaHidden(true))
    }
}

val SideMenuSlideInAnim = Keyframes {
    from {
        Modifier.translateX(100.percent)
    }

    to {
        Modifier
    }
}

// Note: When the user closes the side menu, we don't immediately stop rendering it (at which point it would disappear
// abruptly). Instead, we start animating it out and only stop rendering it when the animation is complete.
enum class SideMenuState {
    CLOSED,
    OPEN,
    CLOSING;

    fun close() = when (this) {
        CLOSED -> CLOSED
        OPEN -> CLOSING
        CLOSING -> CLOSING
    }
}

@Composable
fun NavHeader(currentPath: String = "") {
    Nav(Modifier.fillMaxWidth().toAttrs()) {
        Row(NavHeaderStyle.toModifier(), verticalAlignment = CenterVertically) {
            Link(
                "/",
                modifier = Modifier
                    .minWidth(0.px)
                    .minHeight(48.px)
                    .display(DisplayStyle.Flex)
                    .alignItems(AlignItems.Center)
            ) {
                // Block display overrides inline display of the <img> tag, so it calculates centering better
                // maxHeight instead of height keeps height:auto so the image scales proportionally when
                // maxWidth(100%) shrinks it on narrow screens, preventing horizontal overflow.
                Image(
                    src = "/veldekar-logo.webp",
                    description = "Veldekar Logo",
                    width = LOGO_WIDTH,
                    height = LOGO_HEIGHT,
                    modifier = Modifier.width(auto).height(auto).maxHeight(1.2.cssRem).maxWidth(100.percent).display(DisplayStyle.Block)
                )
            }

            Spacer()

            Row(Modifier.gap(1.5.cssRem).displayIfAtLeast(MD), verticalAlignment = CenterVertically) {
                PrimaryMenuItems(currentPath)
                MoreMenuButton(currentPath)
            }

            Row(
                Modifier
                    .fontSize(1.5.cssRem)
                    .gap(1.cssRem)
                    .displayUntil(MD),
                verticalAlignment = CenterVertically
            ) {
                var menuState by remember { mutableStateOf(SideMenuState.CLOSED) }
                var hamburgerButton by remember { mutableStateOf<HTMLButtonElement?>(null) }

                HamburgerButton(
                    isOpen = menuState == SideMenuState.OPEN,
                    onButtonRef = { hamburgerButton = it },
                    onClick = { menuState = SideMenuState.OPEN }
                )

                if (menuState != SideMenuState.CLOSED) {
                    SideMenu(
                        menuState,
                        currentPath,
                        close = { menuState = menuState.close() },
                        onAnimationEnd = {
                            if (menuState == SideMenuState.CLOSING) {
                                menuState = SideMenuState.CLOSED
                                hamburgerButton?.focus()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SideMenu(
    menuState: SideMenuState,
    currentPath: String = "",
    close: () -> Unit,
    onAnimationEnd: () -> Unit
) {
    var closeButton by remember { mutableStateOf<HTMLButtonElement?>(null) }

    LaunchedEffect(menuState) {
        if (menuState == SideMenuState.OPEN) {
            closeButton?.focus()
        }
    }

    Overlay(
        Modifier
            .setVariable(OverlayVars.BackgroundColor, Colors.Transparent)
            .onClick { close() }
            .zIndex(200)
    ) {
        key(menuState) { // Force recompute animation parameters when close button is clicked
            Column(
                Modifier
                    .fillMaxHeight()
                    .width(clamp(12.cssRem, 40.percent, 14.cssRem))
                    .align(CenterEnd)
                    // Close button will appear roughly over the hamburger button, so the user can close
                    // things without moving their finger / cursor much.
                    .padding(top = 1.cssRem, leftRight = 1.cssRem)
                    .gap(1.5.cssRem)
                    .backgroundColor(ColorMode.current.toSitePalette().nearBackground)
                    .animation(
                        SideMenuSlideInAnim.toAnimation(
                            duration = 200.ms,
                            timingFunction = if (menuState == SideMenuState.OPEN) AnimationTimingFunction.EaseOut else AnimationTimingFunction.EaseIn,
                            direction = if (menuState == SideMenuState.OPEN) AnimationDirection.Normal else AnimationDirection.Reverse,
                            fillMode = AnimationFillMode.Forwards
                        )
                    )
                    .borderRadius(topLeft = 2.cssRem)
                    .role("dialog")
                    .ariaLabel("Navigation menu")
                    .tabIndex(-1)
                    .onKeyDown { event ->
                        if (event.key == "Escape") {
                            event.stopPropagation()
                            close()
                        }
                    }
                    .onClick { it.stopPropagation() }
                    .onAnimationEnd { onAnimationEnd() }
                    .zIndex(200),
                horizontalAlignment = End,
                ref = refScope {
                    ref { el -> el.setAttribute("aria-modal", "true") }
                }
            ) {
                CloseButton(onButtonRef = { closeButton = it }, onClick = { close() })
                Column(
                    Modifier.fillMaxWidth().gap(0.25.cssRem).fontSize(1.4.cssRem).textAlign(TextAlign.End),
                    horizontalAlignment = End
                ) {
                    AllMenuItems(currentPath, onClick = { close() })
                }
            }
        }
    }
}
