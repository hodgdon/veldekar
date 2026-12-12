package com.veldekar.e2e

import com.microsoft.playwright.Browser
import com.microsoft.playwright.BrowserType
import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class MobileLayoutE2eTest {
    private lateinit var server: StaticSiteServer
    private lateinit var playwright: Playwright
    private lateinit var browser: Browser

    @BeforeAll
    fun setUp() {
        val siteDir = Path.of(requireNotNull(System.getProperty("veldekar.e2e.siteDir")))
        server = StaticSiteServer(siteDir)
        playwright = Playwright.create(
            Playwright.CreateOptions().setEnv(mapOf("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD" to "1"))
        )
        browser = playwright.chromium().launch(BrowserType.LaunchOptions().setHeadless(true))
    }

    @AfterAll
    fun tearDown() {
        if (::browser.isInitialized) browser.close()
        if (::playwright.isInitialized) playwright.close()
        if (::server.isInitialized) server.close()
    }

    @Test
    fun allPagesHaveNoHorizontalOverflowOnMobileAndDesktop() {
        val routes = listOf(
            "/",
            "/places",
            "/gods",
            "/guilds",
            "/history",
            "/session-heatmap",
            "/session-chart",
            "/spells",
            "/map",
        )
        val viewports = listOf(
            PageOptions(width = 375, height = 812, hasTouch = true),
            PageOptions(width = 390, height = 844, hasTouch = true),
            PageOptions(width = 1280, height = 800, hasTouch = false),
        )

        viewports.forEach { options ->
            openPage(browser, options) { page, recorder ->
                routes.forEach { route ->
                    page.navigate("${server.baseUrl}$route")
                    if (route == "/map") {
                        waitForMapReady(page)
                    } else {
                        page.locator("main").waitFor()
                    }
                    assertNoDocumentHorizontalOverflow(page, "$route @ ${options.width}x${options.height}")
                }
                recorder.assertNoErrors("allPagesHaveNoHorizontalOverflow@${options.width}x${options.height}")
            }
        }
    }

    @Test
    fun placesUsesCombinedCitiesColumnAndFitsMobileCardsAndDesktopGrid() {
        openPage(browser, PageOptions(width = 375, height = 812, hasTouch = true)) { page, recorder ->
            page.navigate("${server.baseUrl}/places")
            page.locator("h1:has-text('Places')").waitFor()

            assertNoDocumentHorizontalOverflow(page, "/places mobile")
            assertNoClippedScrollContainers(page, "/places mobile")

            val legend = page.locator("text=Capital city")
            assertTrue(legend.isVisible(), "Expected Capital city legend to be visible on mobile")

            val starCount = page.locator("main span[title='Capital']").count()
            assertTrue(starCount >= 28, "Expected capital star on every country, got $starCount")

            val flagsFitViewport = page.evaluate(
                """
                () => {
                    const vw = window.innerWidth;
                    return Array.from(document.querySelectorAll('main img')).every(img => {
                        const r = img.getBoundingClientRect();
                        return r.width > 200 && r.right <= vw + 1;
                    });
                }
                """.trimIndent()
            ) as Boolean
            assertTrue(flagsFitViewport, "Expected M3 mobile card flags to fill card width within viewport")
            recorder.assertNoErrors("placesMobile")
        }

        openPage(browser, PageOptions(width = 1280, height = 800)) { page, recorder ->
            page.navigate("${server.baseUrl}/places")
            page.locator("h1:has-text('Places')").waitFor()

            val headers = page.evaluate(
                """
                () => Array.from(document.querySelectorAll('main > div > div > div:first-child > div'))
                    .map(el => el.textContent.trim())
                """.trimIndent()
            ) as List<*>
            assertEquals(listOf("Flag", "Country", "Cities"), headers)
            assertNoDocumentHorizontalOverflow(page, "/places desktop")
            recorder.assertNoErrors("placesDesktop")
        }
    }

    @Test
    fun godsGroupsByAlignmentWithIconsAndNoClipping() =
        openPage(browser, PageOptions(width = 375, height = 812, hasTouch = true)) { page, recorder ->
            page.navigate("${server.baseUrl}/gods")
            page.locator("h1:has-text('Gods')").waitFor()

            assertNoDocumentHorizontalOverflow(page, "/gods mobile")
            assertNoClippedScrollContainers(page, "/gods mobile")

            assertTrue(page.locator("h2#good:has-text('😇')").isVisible())
            assertTrue(page.locator("h2#evil:has-text('😈')").isVisible())
            assertTrue(page.locator("h2#neutral:has-text('☯️')").isVisible())

            val allTextFits = page.evaluate(
                """
                () => {
                    const vw = window.innerWidth;
                    return Array.from(document.querySelectorAll('main div')).every(el => {
                        const r = el.getBoundingClientRect();
                        return r.right <= vw + 1;
                    });
                }
                """.trimIndent()
            ) as Boolean
            assertTrue(allTextFits, "Expected all God entries to fit inside 375px mobile viewport")
            recorder.assertNoErrors("godsMobile")
        }

    @Test
    fun guildsShowsCategoryIconsOnMobileAndUnifiedHeaderOnDesktop() {
        openPage(browser, PageOptions(width = 375, height = 812, hasTouch = true)) { page, recorder ->
            page.navigate("${server.baseUrl}/guilds")
            page.locator("h1:has-text('Guilds')").waitFor()

            assertNoDocumentHorizontalOverflow(page, "/guilds mobile")
            assertNoClippedScrollContainers(page, "/guilds mobile")

            assertTrue(page.locator("h2#magic-guilds:has-text('🔮')").isVisible())
            assertTrue(page.locator("h2#fighter-guilds:has-text('⚔️')").isVisible())
            assertTrue(page.locator("h2#thief-guilds:has-text('🗡️')").isVisible())
            assertTrue(page.locator("h2#trade-guilds:has-text('⚖️')").isVisible())
            recorder.assertNoErrors("guildsMobile")
        }

        openPage(browser, PageOptions(width = 1280, height = 800)) { page, recorder ->
            page.navigate("${server.baseUrl}/guilds")
            page.locator("h1:has-text('Guilds')").waitFor()

            val headers = page.evaluate(
                """
                () => Array.from(document.querySelectorAll('main > div > div > div:first-child > div'))
                    .map(el => el.textContent.trim())
                """.trimIndent()
            ) as List<*>
            assertEquals(listOf("Name", "Specialty", "Headquarters"), headers)
            assertNoDocumentHorizontalOverflow(page, "/guilds desktop")
            recorder.assertNoErrors("guildsDesktop")
        }
    }

    @Test
    fun sessionHeatmapAndChartFitMobileViewportCleanly() =
        openPage(browser, PageOptions(width = 375, height = 812, hasTouch = true)) { page, recorder ->
            page.navigate("${server.baseUrl}/session-heatmap")
            page.locator("h1:has-text('Sessions per Season Heatmap')").waitFor()

            assertNoDocumentHorizontalOverflow(page, "/session-heatmap mobile")
            assertNoClippedScrollContainers(page, "/session-heatmap mobile")

            val fallHeader = page.locator("div[aria-label='Fall']")
            fallHeader.waitFor()
            val fallBox = assertNotNull(fallHeader.boundingBox())
            assertTrue(
                fallBox.x + fallBox.width <= 375.0,
                "Expected Fall column to fit inside 375px viewport, got right=${fallBox.x + fallBox.width}",
            )

            page.navigate("${server.baseUrl}/session-chart")
            page.locator("h1:has-text('Sessions per Season')").waitFor()
            page.waitForFunction("() => window.charts && Object.keys(window.charts).length > 0")

            assertNoDocumentHorizontalOverflow(page, "/session-chart mobile")
            val canvasBox = assertNotNull(page.locator("canvas").boundingBox())
            assertTrue(canvasBox.width >= 300.0, "Expected mobile chart width >= 300px, got ${canvasBox.width}")
            assertTrue(canvasBox.height >= 240.0, "Expected mobile chart height >= 240px, got ${canvasBox.height}")
            recorder.assertNoErrors("sessionChartsMobile")
        }

    @Test
    fun mapCloseButtonMeetsMobileTouchTargetSize() =
        openPage(browser, PageOptions(width = 375, height = 812, hasTouch = true)) { page, recorder ->
            page.navigate("${server.baseUrl}/map")
            waitForMapReady(page)

            val closeLink = page.locator("a[aria-label='Close and return to home']")
            closeLink.waitFor()
            val box = assertNotNull(closeLink.boundingBox())
            assertTrue(box.width >= 44.0, "Expected mobile map close button width >= 44px, got ${box.width}")
            assertTrue(box.height >= 44.0, "Expected mobile map close button height >= 44px, got ${box.height}")
            recorder.assertNoErrors("mapMobileTouchTarget")
        }

    private fun assertNoDocumentHorizontalOverflow(page: Page, context: String) {
        val dims = page.evaluate(
            "() => ({ vw: window.innerWidth, sw: document.documentElement.scrollWidth })"
        ) as Map<*, *>
        val vw = (dims["vw"] as Number).toInt()
        val sw = (dims["sw"] as Number).toInt()
        assertTrue(sw <= vw, "Expected no horizontal overflow for $context, got scrollWidth=$sw > innerWidth=$vw")
    }

    private fun assertNoClippedScrollContainers(page: Page, context: String) {
        val clipped = page.evaluate(
            """
            () => Array.from(document.querySelectorAll('main *')).filter(el => {
                const cs = getComputedStyle(el);
                return (cs.overflowX === 'auto' || cs.overflowX === 'scroll') && el.scrollWidth > el.clientWidth + 2;
            }).length
            """.trimIndent()
        ) as Number
        assertEquals(0, clipped.toInt(), "Expected zero clipped horizontal scroll containers for $context")
    }
}
