package com.veldekar.components.widgets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.varabyte.kobweb.compose.foundation.layout.Box
import com.varabyte.kobweb.compose.ui.Alignment
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.modifiers.height
import com.varabyte.kobweb.compose.ui.modifiers.position
import com.varabyte.kobweb.compose.ui.styleModifier
import com.varabyte.kobweb.silk.style.CssStyle
import com.varabyte.kobweb.silk.style.breakpoint.Breakpoint
import com.varabyte.kobweb.silk.style.toModifier
import com.varabyte.kobweb.silk.theme.colors.ColorMode
import com.varabyte.kobweb.silk.theme.colors.palette.color
import com.varabyte.kobweb.silk.theme.colors.palette.toPalette
import com.veldekar.toSitePalette
import kotlinx.browser.document
import kotlinx.browser.window
import org.jetbrains.compose.web.css.Position
import org.jetbrains.compose.web.css.keywords.auto
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.Canvas
import org.w3c.dom.HTMLScriptElement
import kotlin.random.Random

private val pendingChartJsCallbacks = mutableListOf<() -> Unit>()
private var chartJsLoading = false

private fun loadChartJsAndRender(renderChart: () -> Unit) {
    val isLoaded = js(
        // language=javascript
        "typeof window.Chart !== 'undefined' && typeof window.Chart.registry !== 'undefined' && window.Chart.registry.plugins.get('annotation') != null"
    ) as Boolean
    if (isLoaded) {
        window.requestAnimationFrame { renderChart() }
        return
    }

    pendingChartJsCallbacks.add(renderChart)

    if (chartJsLoading) return
    chartJsLoading = true

    val head = document.head
    if (head != null && document.querySelector("link[rel='preconnect'][href='https://cdn.jsdelivr.net']") == null) {
        val preconnect = document.createElement("link")
        preconnect.setAttribute("rel", "preconnect")
        preconnect.setAttribute("href", "https://cdn.jsdelivr.net")
        preconnect.setAttribute("crossorigin", "anonymous")
        head.appendChild(preconnect)
    }

    // Download Chart.js and annotation plugin in parallel while executing strictly in order (async = false).
    val script = document.createElement("script").unsafeCast<HTMLScriptElement>()
    script.async = false
    script.src = "https://cdn.jsdelivr.net/npm/chart.js@4.6.3"

    val pluginScript = document.createElement("script").unsafeCast<HTMLScriptElement>()
    pluginScript.async = false
    pluginScript.src = "https://cdn.jsdelivr.net/npm/chartjs-plugin-annotation@3.1.0"
    pluginScript.addEventListener("load", {
        val event = org.w3c.dom.events.Event("chartJsLoaded")
        window.dispatchEvent(event)
    })

    head?.appendChild(script)
    head?.appendChild(pluginScript)

    window.addEventListener("chartJsLoaded", {
        pendingChartJsCallbacks.forEach { callback ->
            window.requestAnimationFrame { callback() }
        }
        pendingChartJsCallbacks.clear()
    })
}

val ChartContainerStyle = CssStyle {
    base {
        Modifier
            .fillMaxWidth()
            .position(Position.Relative)
            .height(300.px)
    }
    Breakpoint.MD {
        Modifier
            .height(auto)
            .styleModifier { property("aspect-ratio", "2 / 1") }
    }
}

@Composable
fun ChartJs(
    configJson: String,
    modifier: Modifier = Modifier
) {
    val uniqueId = remember { "chartjs-${Random.nextInt(100000)}" }
    val colorMode = ColorMode.current

    LaunchedEffect(configJson, colorMode) {
        val renderChart: () -> Unit = renderChart@{
            val canvas = document.getElementById(uniqueId)
            if (canvas == null) return@renderChart
            
            // We set default font color based on theme
            val palette = colorMode.toPalette()
            val sitePalette = colorMode.toSitePalette()
            val textColor = palette.color
            val gridColor = sitePalette.cobweb
            
            // language=javascript
            val js = """
                (function() {
                    Chart.defaults.color = '$textColor';
                    Chart.defaults.borderColor = '$gridColor';
                    if (Chart.defaults.scale && Chart.defaults.scale.grid) {
                        Chart.defaults.scale.grid.color = '$gridColor';
                    }
                    
                    const ctx = document.getElementById('$uniqueId');
                    // Destroy existing chart if it exists on this canvas
                    if (window.charts && window.charts['$uniqueId']) {
                        window.charts['$uniqueId'].destroy();
                    }
                    if (!window.charts) window.charts = {};
                    
                    const config = $configJson;
                    window.charts['$uniqueId'] = new Chart(ctx, config);
                })();
            """.trimIndent()
            
            val script = document.createElement("script")
            script.textContent = js
            document.body?.appendChild(script)
            script.remove()
        }

        loadChartJsAndRender(renderChart)
    }

    DisposableEffect(uniqueId) {
        onDispose {
            js("if (window.charts && window.charts[uniqueId]) { window.charts[uniqueId].destroy(); delete window.charts[uniqueId]; }")
        }
    }

    Box(
        modifier = ChartContainerStyle.toModifier().then(modifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            attrs = {
                id(uniqueId)
            }
        )
    }
}
