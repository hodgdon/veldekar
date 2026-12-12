package com.veldekar.e2e

import com.microsoft.playwright.Browser
import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions
import kotlin.test.assertTrue

internal class PageRecorder(private val allowAbortedRequests: Boolean) {
    val pageErrors = mutableListOf<String>()
    val consoleErrors = mutableListOf<String>()
    val httpErrors = mutableListOf<String>()
    val requestFailures = mutableListOf<String>()

    fun attach(page: Page) {
        page.onPageError { error ->
            pageErrors.add(error)
        }
        page.onConsoleMessage { msg ->
            if (msg.type() == "error") {
                consoleErrors.add(msg.text())
            }
        }
        page.onResponse { response ->
            if (response.status() >= 400) {
                httpErrors.add("${response.status()} ${response.url()}")
            }
        }
        page.onRequestFailed { request ->
            val failure = request.failure() ?: "unknown failure"
            if (allowAbortedRequests && failure == "net::ERR_ABORTED") {
                return@onRequestFailed
            }
            requestFailures.add("$failure ${request.url()}")
        }
    }

    fun assertNoErrors(context: String) {
        val problems = buildList {
            if (pageErrors.isNotEmpty()) add("pageErrors=$pageErrors")
            if (consoleErrors.isNotEmpty()) add("consoleErrors=$consoleErrors")
            if (httpErrors.isNotEmpty()) add("httpErrors=$httpErrors")
            if (requestFailures.isNotEmpty()) add("requestFailures=$requestFailures")
        }
        assertTrue(problems.isEmpty(), "Unexpected browser errors ($context): ${problems.joinToString("; ")}")
    }
}

internal data class PageOptions(
    val width: Int = 1280,
    val height: Int = 800,
    val hasTouch: Boolean = false,
    val allowAbortedRequests: Boolean = false,
)

internal fun openPage(
    browser: Browser,
    options: PageOptions = PageOptions(),
    block: (Page, PageRecorder) -> Unit,
) {
    val context = browser.newContext(
        Browser.NewContextOptions()
            .setViewportSize(options.width, options.height)
            .setHasTouch(options.hasTouch)
    )
    try {
        val page = context.newPage()
        page.setDefaultTimeout(15_000.0)
        PlaywrightAssertions.setDefaultAssertionTimeout(15_000.0)
        val recorder = PageRecorder(options.allowAbortedRequests).apply { attach(page) }
        block(page, recorder)
    } finally {
        context.close()
    }
}

internal fun waitForMapReady(page: Page, expectVectorBase: Boolean = true) {
    page.waitForSelector("#map.leaflet-container")
    page.waitForFunction(
        """
        (expectVectorBase) => {
            if (typeof window.__veldekarMapCleanup !== 'function') return false;
            if (!expectVectorBase) return true;
            const svgs = document.querySelectorAll('#map .leaflet-overlay-pane svg');
            if (svgs.length < 3) return false;
            for (const svg of svgs) {
                if (svg.childElementCount === 0) return false;
            }
            return Boolean(document.querySelector('#map #city-freeburg'));
        }
        """.trimIndent(),
        expectVectorBase
    )
}

internal fun expandLayersControl(page: Page, isTouch: Boolean = false) {
    val control = page.locator(".leaflet-control-layers")
    val isExpanded = page.locator(".leaflet-control-layers.leaflet-control-layers-expanded").count() > 0
    if (!isExpanded) {
        if (isTouch) {
            page.locator(".leaflet-control-layers-toggle").dispatchEvent("click")
        } else {
            control.hover()
        }
        page.waitForSelector(".leaflet-control-layers.leaflet-control-layers-expanded")
        // Leaflet 2 LayersControl._expandSafely() sets _preventClick = true until setTimeout(..., 0) fires.
        page.waitForTimeout(100.0)
    }
}
