package com.veldekar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.minHeight
import com.varabyte.kobweb.compose.ui.modifiers.scrollBehavior
import com.varabyte.kobweb.core.App
import com.varabyte.kobweb.silk.SilkApp
import com.varabyte.kobweb.silk.components.layout.Surface
import com.varabyte.kobweb.silk.init.InitSilk
import com.varabyte.kobweb.silk.init.InitSilkContext
import com.varabyte.kobweb.silk.init.registerStyleBase
import com.varabyte.kobweb.silk.style.common.SmoothColorStyle
import com.varabyte.kobweb.silk.style.toModifier
import com.varabyte.kobweb.silk.theme.colors.ColorMode
import com.varabyte.kobweb.silk.theme.colors.systemPreference
import kotlinx.browser.window
import org.jetbrains.compose.web.css.vh
import org.w3c.dom.MediaQueryListEvent
import org.w3c.dom.events.Event

@InitSilk
fun initColorMode(ctx: InitSilkContext) {
    ctx.config.initialColorMode = ColorMode.systemPreference
}

@InitSilk
fun initStyles(ctx: InitSilkContext) {
    ctx.stylesheet.apply {
        registerStyleBase("body") { Modifier.scrollBehavior(Smooth) }
    }
}

@App
@Composable
fun AppEntry(content: @Composable () -> Unit) {
    SilkApp {
        var colorMode by ColorMode.currentState
        DisposableEffect(Unit) {
            val mediaQuery = window.matchMedia("(prefers-color-scheme: dark)")
            val listener: (Event) -> Unit = { event ->
                val isDark = (event as? MediaQueryListEvent)?.matches ?: mediaQuery.matches
                colorMode = if (isDark) ColorMode.DARK else ColorMode.LIGHT
            }
            colorMode = if (mediaQuery.matches) ColorMode.DARK else ColorMode.LIGHT
            mediaQuery.addEventListener("change", listener)
            onDispose {
                mediaQuery.removeEventListener("change", listener)
            }
        }
        Surface(SmoothColorStyle.toModifier().minHeight(100.vh)) {
            content()
        }
    }
}
