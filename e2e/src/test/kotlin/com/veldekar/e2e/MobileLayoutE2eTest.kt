package com.veldekar.e2e

import com.microsoft.playwright.Browser
import com.microsoft.playwright.BrowserType
import com.microsoft.playwright.Locator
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
            val legendBox = assertNotNull(legend.boundingBox())
            val listBox = assertNotNull(page.locator("main > div > div").first().boundingBox())
            assertTrue(
                legendBox.y >= listBox.y + listBox.height - 2.0,
                "Expected Capital city legend below list on mobile (legend.y=${legendBox.y}, listBottom=${listBox.y + listBox.height})",
            )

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
            val legendBox = assertNotNull(page.locator("text=Capital city").boundingBox())
            val listBox = assertNotNull(page.locator("main > div > div").first().boundingBox())
            assertTrue(
                legendBox.y >= listBox.y + listBox.height - 2.0,
                "Expected Capital city legend below list on desktop (legend.y=${legendBox.y}, listBottom=${listBox.y + listBox.height})",
            )
            assertNoDocumentHorizontalOverflow(page, "/places desktop")
            recorder.assertNoErrors("placesDesktop")
        }
    }

    @Test
    fun godsGroupsByAlignmentWithIconsAndNoClipping() {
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

        openPage(browser, PageOptions(width = 1280, height = 800)) { page, recorder ->
            page.navigate("${server.baseUrl}/gods")
            page.locator("h1:has-text('Gods')").waitFor()

            val headers = page.evaluate(
                """
                () => Array.from(document.querySelectorAll('main > div > div > div:first-child > div'))
                    .map(el => el.textContent.trim())
                """.trimIndent()
            ) as List<*>
            assertEquals(listOf("Name", "Title"), headers)
            assertEquals(1, page.locator("main div:text-is('Name')").count())
            assertTrue(page.locator("h2#good:has-text('😇')").isVisible())
            assertTrue(page.locator("h2#evil:has-text('😈')").isVisible())
            assertTrue(page.locator("h2#neutral:has-text('☯️')").isVisible())
            assertNoDocumentHorizontalOverflow(page, "/gods desktop")
            recorder.assertNoErrors("godsDesktop")
        }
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
    fun sessionHeatmapAndChartFitMobileViewportCleanly() {
        listOf(320 to 568, 375 to 812).forEach { (width, height) ->
            openPage(browser, PageOptions(width = width, height = height, hasTouch = true)) { page, recorder ->
                page.navigate("${server.baseUrl}/session-heatmap")
                page.locator("h1:has-text('Sessions per Season Heatmap')").waitFor()

                assertNoDocumentHorizontalOverflow(page, "/session-heatmap @ ${width}x$height")
                assertNoClippedScrollContainers(page, "/session-heatmap @ ${width}x$height")

                val expectedHeaders = listOf("Year", "Winter", "Spring", "Summer", "Fall")
                val headerStates = page.evaluate(
                    """
                    () => ['Year', 'Winter', 'Spring', 'Summer', 'Fall'].map(name => {
                        const cell = document.querySelector("div[aria-label='" + name + "']");
                        const label = cell ? cell.querySelector('span') : null;
                        const r = cell ? cell.getBoundingClientRect() : null;
                        return {
                            name,
                            text: label ? label.textContent.trim() : null,
                            writingMode: label ? getComputedStyle(label).writingMode : null,
                            right: r ? r.right : null,
                            visible: r ? (r.width > 0 && r.height > 0) : false
                        };
                    })
                    """.trimIndent()
                ) as List<*>
                assertEquals(expectedHeaders.size, headerStates.size)
                headerStates.forEachIndexed { idx, entry ->
                    val map = entry as Map<*, *>
                    assertEquals(expectedHeaders[idx], map["text"])
                    assertEquals(true, map["visible"], "Expected ${expectedHeaders[idx]} header visible at ${width}x$height")
                    assertEquals("vertical-rl", map["writingMode"], "Expected vertical header for ${expectedHeaders[idx]} at ${width}x$height")
                    val right = (map["right"] as Number).toDouble()
                    assertTrue(right <= width.toDouble() + 1.0, "Expected ${expectedHeaders[idx]} right=$right <= $width")
                }

                if (width == 375) {
                    page.navigate("${server.baseUrl}/session-chart")
                    page.locator("h1:has-text('Sessions per Season')").waitFor()
                    page.waitForFunction("() => window.charts && Object.keys(window.charts).length > 0")

                    assertNoDocumentHorizontalOverflow(page, "/session-chart mobile")
                    val indexAxis = page.evaluate(
                        "() => Object.values(window.charts)[0].options.indexAxis"
                    ) as String
                    assertEquals("y", indexAxis, "Expected horizontal bar chart (indexAxis='y') on mobile")
                    val canvasBox = assertNotNull(page.locator("canvas").boundingBox())
                    assertTrue(canvasBox.width >= 300.0, "Expected mobile chart width >= 300px, got ${canvasBox.width}")
                    assertTrue(canvasBox.height >= 450.0, "Expected mobile chart height >= 450px, got ${canvasBox.height}")
                }
                recorder.assertNoErrors("sessionChartsMobile@${width}x$height")
            }
        }

        openPage(browser, PageOptions(width = 1280, height = 800)) { page, recorder ->
            page.navigate("${server.baseUrl}/session-heatmap")
            page.locator("h1:has-text('Sessions per Season Heatmap')").waitFor()

            val writingModes = page.evaluate(
                """
                () => ['Year', 'Winter', 'Spring', 'Summer', 'Fall'].map(name => {
                    const label = document.querySelector("div[aria-label='" + name + "'] span");
                    return label ? getComputedStyle(label).writingMode : null;
                })
                """.trimIndent()
            ) as List<*>
            assertEquals(List(5) { "horizontal-tb" }, writingModes)

            page.navigate("${server.baseUrl}/session-chart")
            page.locator("h1:has-text('Sessions per Season')").waitFor()
            page.waitForFunction("() => window.charts && Object.keys(window.charts).length > 0")
            assertNoDocumentHorizontalOverflow(page, "/session-chart desktop")
            val desktopIndexAxis = page.evaluate(
                "() => Object.values(window.charts)[0].options.indexAxis"
            ) as String
            assertEquals("x", desktopIndexAxis, "Expected vertical bar chart (indexAxis='x') on desktop")

            recorder.assertNoErrors("sessionHeatmapAndChartDesktop")
        }
    }

    @Test
    fun navMenuItemsSpanFullMenuWidthAndNavigateOnRightEdgeTap() {
        openPage(browser, PageOptions(width = 1280, height = 800)) { page, recorder ->
            page.navigate("${server.baseUrl}/")
            page.locator("button[aria-label='Open menu']").click()
            val dialog = page.locator("[role='dialog'][aria-label='More navigation pages']")
            dialog.waitFor()
            val dialogBox = assertNotNull(dialog.boundingBox())

            val godsLink = dialog.locator("a[href='/gods']")
            val guildsLink = dialog.locator("a[href='/guilds']")
            val godsBox = assertNotNull(godsLink.boundingBox())
            val guildsBox = assertNotNull(guildsLink.boundingBox())

            assertTrue(
                godsBox.width >= dialogBox.width - 2.0,
                "Expected Gods link width (${godsBox.width}) to span dialog width (${dialogBox.width})",
            )
            assertTrue(
                guildsBox.width >= dialogBox.width - 2.0,
                "Expected Guilds link width (${guildsBox.width}) to span dialog width (${dialogBox.width})",
            )

            godsLink.click(Locator.ClickOptions().setPosition(godsBox.width - 6.0, godsBox.height / 2.0))
            page.waitForFunction("() => window.location.pathname === '/gods'")
            recorder.assertNoErrors("moreMenuFullWidthDesktop")
        }

        openPage(browser, PageOptions(width = 375, height = 812, hasTouch = true)) { page, recorder ->
            page.navigate("${server.baseUrl}/")
            page.locator("button[aria-label='Open navigation menu']").click()
            val drawer = page.locator("[role='dialog'][aria-label='Navigation menu']")
            drawer.waitFor()
            drawer.evaluate("el => Promise.all(el.getAnimations().map(a => a.finished))")

            val godsLink = drawer.locator("a[href='/gods']")
            godsLink.waitFor()
            val godsBox = assertNotNull(godsLink.boundingBox())
            assertTrue(godsBox.width >= 140.0, "Expected mobile drawer Gods link width >= 140px, got ${godsBox.width}")

            godsLink.tap(Locator.TapOptions().setPosition(8.0, godsBox.height / 2.0))
            page.waitForFunction("() => window.location.pathname === '/gods'")
            recorder.assertNoErrors("sideMenuFullWidthMobile")
        }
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
            assertEquals(
                "rgb(255, 255, 255)",
                closeLink.evaluate("el => getComputedStyle(el).backgroundColor"),
            )

            closeLink.click()
            page.waitForFunction("() => window.location.pathname === '/'")

            page.locator("button[aria-label='Open navigation menu']").click()
            val drawer = page.locator("[role='dialog'][aria-label='Navigation menu']")
            drawer.waitFor()
            drawer.locator("a[href='/map']").click()
            waitForMapReady(page)
            closeLink.waitFor()
            val revisitBox = assertNotNull(closeLink.boundingBox())
            assertTrue(revisitBox.width >= 44.0, "Expected revisit close button width >= 44px, got ${revisitBox.width}")
            assertTrue(revisitBox.height >= 44.0, "Expected revisit close button height >= 44px, got ${revisitBox.height}")
            assertEquals(
                "rgb(255, 255, 255)",
                closeLink.evaluate("el => getComputedStyle(el).backgroundColor"),
            )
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
