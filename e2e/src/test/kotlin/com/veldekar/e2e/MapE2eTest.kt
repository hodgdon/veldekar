package com.veldekar.e2e

import com.microsoft.playwright.Browser
import com.microsoft.playwright.BrowserType
import com.microsoft.playwright.Playwright
import com.microsoft.playwright.options.BoundingBox
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import java.nio.file.Path
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class MapE2eTest {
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
    fun initialRenderLoadsVectorLayersAndDefaultOverlays() = openPage(browser) { page, recorder ->
        page.navigate("${server.baseUrl}/map")
        waitForMapReady(page)

        val mapBox = assertNotNull(page.locator("#map").boundingBox())
        assertTrue(mapBox.width >= 1200.0 && mapBox.height >= 700.0, "Unexpected #map bounds: $mapBox")

        val bgColor = page.evaluate("() => getComputedStyle(document.getElementById('map')).backgroundColor")
        assertEquals("rgb(194, 224, 255)", bgColor)

        val svgInfo = page.evaluate(
            """
            () => Array.from(document.querySelectorAll('#map .leaflet-overlay-pane svg')).map(svg => {
                const r = svg.getBoundingClientRect();
                return { children: svg.childElementCount, width: r.width, height: r.height };
            })
            """.trimIndent()
        ) as List<*>
        assertTrue(svgInfo.size >= 3, "Expected 3 vector overlay SVGs, got ${svgInfo.size}")
        svgInfo.take(3).forEach { entry ->
            val map = entry as Map<*, *>
            assertTrue((map["children"] as Number).toInt() > 0, "Empty SVG overlay: $map")
            assertTrue((map["width"] as Number).toDouble() > 0.0, "Zero-width SVG overlay: $map")
            assertTrue((map["height"] as Number).toDouble() > 0.0, "Zero-height SVG overlay: $map")
        }

        val bastion = page.locator(".veldekar-waypoint-icon").first()
        bastion.waitFor()
        bastion.click()
        page.locator(".leaflet-popup-content").waitFor()
        assertTrue(page.locator(".leaflet-popup-content").innerText().isNotBlank())
        recorder.assertNoErrors("initialRenderLoadsVectorLayersAndDefaultOverlays")
    }

    @Test
    fun layersControlGroupsAndBaseLayerSwitching() = openPage(browser) { page, recorder ->
        page.navigate("${server.baseUrl}/map")
        waitForMapReady(page)
        expandLayersControl(page)

        val baseHeaders = page.locator(".leaflet-control-layers-base .leaflet-control-layers-group-header")
            .allTextContents().map { it.trim() }
        val overlayHeaders = page.locator(".leaflet-control-layers-overlays .leaflet-control-layers-group-header")
            .allTextContents().map { it.trim() }
        assertEquals(listOf("Base Map"), baseHeaders)
        assertEquals(listOf("Zone Map", "Subzone Overlays", "Campaign Waypoints"), overlayHeaders)

        val zoneLabel = page.locator(".leaflet-control-layers-overlays label", hasText("Hand-drawn"))
        assertTrue(zoneLabel.evaluate("el => el.classList.contains('leaflet-control-layers-disabled')") as Boolean)
        assertTrue(zoneLabel.locator("input").isDisabled)

        page.locator(".leaflet-control-layers-base label", hasText("Hand-drawn")).locator("input").click()
        page.waitForFunction(
            """
            () => Array.from(document.querySelectorAll('#map img.leaflet-tile'))
                .some(img => img.src.includes('/worldTiles/') && img.complete && img.naturalWidth > 0)
            """.trimIndent()
        )
        val bgAfterTiles = page.evaluate("() => document.getElementById('map').style.background")
        assertEquals("", bgAfterTiles)

        page.locator(".leaflet-control-layers-base label", hasText("Vector")).locator("input").click()
        page.waitForFunction("() => document.getElementById('map').style.background !== ''")
        recorder.assertNoErrors("layersControlGroupsAndBaseLayerSwitching")
    }

    @Test
    fun overlaysAndCampaignWaypointsToggleCleanly() = openPage(browser) { page, recorder ->
        page.navigate("${server.baseUrl}/map")
        waitForMapReady(page)
        expandLayersControl(page)

        page.locator(".leaflet-control-layers-overlays label", hasText("Seshiss")).locator("input").click()
        page.waitForFunction(
            """
            () => Array.from(document.querySelectorAll('#map img.leaflet-image-layer'))
                .some(img => img.src.includes('seshiss-area-map.webp') && img.complete && img.naturalWidth > 0 && img.getBoundingClientRect().width > 0)
            """.trimIndent()
        )

        page.locator(".leaflet-control-layers-overlays label", hasText("Shards of Concar")).locator("input").click()
        page.waitForFunction("() => document.querySelectorAll('.veldekar-waypoint-icon').length > 1")

        page.locator(".veldekar-waypoint-icon[aria-label*='Lord Fox']").first().click()
        page.locator(".leaflet-popup-content").waitFor()
        assertTrue(page.locator(".leaflet-popup-content").innerText().contains("Shard 5"))

        expandLayersControl(page)
        page.locator(".leaflet-control-layers-overlays label", hasText("Brothers CSI")).locator("input").click()
        page.locator(".leaflet-control-layers-overlays label", hasText("Campaign Part 2")).locator("input").click()
        page.waitForTimeout(150.0)
        recorder.assertNoErrors("overlaysAndCampaignWaypointsToggleCleanly")
    }

    @Test
    fun zoomAndPanUpdateZoneTilesAndVectorVisibility() = openPage(browser) { page, recorder ->
        page.navigate("${server.baseUrl}/map")
        waitForMapReady(page)

        page.locator(".leaflet-control-zoom-in").click()
        page.waitForFunction(
            """
            () => Array.from(document.querySelectorAll('#map img.leaflet-tile'))
                .some(img => img.src.includes('/zoneTiles/0/') && img.complete && img.naturalWidth > 0)
            """.trimIndent()
        )

        expandLayersControl(page)
        val zoneLabel = page.locator(".leaflet-control-layers-overlays label", hasText("Hand-drawn"))
        assertFalse(zoneLabel.locator("input").isDisabled)
        assertFalse(zoneLabel.evaluate("el => el.classList.contains('leaflet-control-layers-disabled')") as Boolean)

        page.waitForFunction(
            "() => parseFloat(getComputedStyle(document.querySelector('#map .leaflet-overlay-pane svg')).opacity) === 0"
        )

        zoneLabel.locator("input").click()
        page.waitForFunction(
            "() => parseFloat(getComputedStyle(document.querySelector('#map .leaflet-overlay-pane svg')).opacity) === 1"
        )

        page.locator(".leaflet-control-zoom-out").click()
        page.locator(".leaflet-control-zoom-out").click()
        page.waitForTimeout(250.0)

        val mapBox = assertNotNull(page.locator("#map").boundingBox())
        dragMap(page, mapBox, dx = 180.0, dy = 120.0)
        page.waitForTimeout(200.0)

        val svgWidth = page.evaluate(
            "() => document.querySelector('#map .leaflet-overlay-pane svg').getBoundingClientRect().width"
        ) as Number
        assertTrue(svgWidth.toDouble() > 0.0)
        recorder.assertNoErrors("zoomAndPanUpdateZoneTilesAndVectorVisibility")
    }

    @Test
    fun countryDropdownSelectsAndHighlightsCountry() = openPage(browser) { page, recorder ->
        page.navigate("${server.baseUrl}/map")
        waitForMapReady(page)

        page.locator(".country-select-button").click()
        page.waitForSelector(".country-select-dropdown.show")
        val options = page.locator(".country-select-dropdown .country-option")
        assertTrue(options.count() > 5)

        val asilOption = page.locator(".country-select-dropdown .country-option[data-value='Asil']")
        val flagBg = asilOption.locator(".country-option-flag").evaluate("el => el.style.backgroundImage") as String
        assertTrue(flagBg.contains("asil.svg"), "Expected flag background, got: $flagBg")

        asilOption.click()
        page.waitForFunction("() => !document.querySelector('.country-select-dropdown').classList.contains('show')")
        assertEquals("Asil", page.locator(".country-select-button span").innerText().trim())
        page.waitForSelector("#map .leaflet-overlay-pane path.leaflet-interactive")
        recorder.assertNoErrors("countryDropdownSelectsAndHighlightsCountry")
    }

    @Test
    fun urlQueryParametersConfigureMapState() = openPage(browser) { page, recorder ->
        page.navigate("${server.baseUrl}/map?country=Bondovriar")
        waitForMapReady(page)
        assertEquals("Bondōvriar", page.locator(".country-select-button span").innerText().trim())

        page.navigate("${server.baseUrl}/map?city=Freeburg")
        waitForMapReady(page)
        page.waitForSelector("#map .leaflet-overlay-pane path.leaflet-interactive")

        page.navigate("${server.baseUrl}/map?tiles=1&enable=shards,seshiss&disable=zone&coords=true")
        waitForMapReady(page, expectVectorBase = false)
        page.waitForFunction(
            """
            () => Array.from(document.querySelectorAll('#map img.leaflet-tile'))
                .some(img => img.src.includes('/worldTiles/') && img.complete && img.naturalWidth > 0)
            """.trimIndent()
        )
        page.waitForFunction("() => document.querySelectorAll('.veldekar-waypoint-icon').length > 1")
        page.waitForFunction(
            """
            () => Array.from(document.querySelectorAll('#map img.leaflet-image-layer'))
                .some(img => img.src.includes('seshiss-area-map.webp') && img.complete && img.naturalWidth > 0)
            """.trimIndent()
        )
        val mousePos = page.locator(".leaflet-control-mouseposition")
        mousePos.waitFor()
        val mapBox = assertNotNull(page.locator("#map").boundingBox())
        page.mouse().move(mapBox.x + mapBox.width / 2.0, mapBox.y + mapBox.height / 2.0)
        page.waitForFunction(
            "() => /^x: \\d+, y: \\d+$/.test(document.querySelector('.leaflet-control-mouseposition')?.textContent?.trim() || '')"
        )

        page.navigate("${server.baseUrl}/map?freeburg=1")
        waitForMapReady(page)
        page.waitForSelector(".freeburg-modal-backdrop.open .freeburg-modal-body svg")
        recorder.assertNoErrors("urlQueryParametersConfigureMapState")
    }

    @Test
    fun freeburgModalOpensFromMapAndCloses() = openPage(browser) { page, recorder ->
        page.navigate("${server.baseUrl}/map")
        waitForMapReady(page)

        page.locator(".freeburg-city-hotspot").click()
        page.waitForSelector(".freeburg-modal-backdrop.open .freeburg-modal-body svg")

        page.keyboard().press("Escape")
        page.waitForFunction("() => !document.querySelector('.freeburg-modal-backdrop').classList.contains('open')")

        page.locator(".freeburg-city-hotspot").click()
        page.waitForSelector(".freeburg-modal-backdrop.open")
        page.locator(".freeburg-modal-close").click()
        page.waitForFunction("() => !document.querySelector('.freeburg-modal-backdrop').classList.contains('open')")
        recorder.assertNoErrors("freeburgModalOpensFromMapAndCloses")
    }

    @Test
    fun clientSideNavigationMountUnmountRemountHasNoErrors() {
        openPage(browser, PageOptions(allowAbortedRequests = true)) { page, recorder ->
            page.navigate("${server.baseUrl}/")
            page.locator("a[href='/map']").first().click()
            waitForMapReady(page)

            page.goBack()
            page.waitForFunction(
                "() => !document.getElementById('map-fullscreen-style') && window.__veldekarMapCleanup === undefined"
            )

            page.navigate("${server.baseUrl}/places")
            page.locator("a[href^='/map?country=']").first().click()
            waitForMapReady(page)
            page.goBack()
            page.locator("a[href^='/map?city=']").first().waitFor()

            page.locator("a[href^='/map?city=']").first().click()
            waitForMapReady(page)
            page.goBack()
            page.locator("h1").waitFor()

            page.locator("a[href='/map']").first().click()
            waitForMapReady(page)
            page.locator(".leaflet-control-close-btn a").click()
            page.waitForFunction("() => window.location.pathname === '/'")
            recorder.assertNoErrors("clientSideNavigationMountUnmountRemountHasNoErrors")
        }

        openPage(browser, PageOptions(allowAbortedRequests = true)) { page, recorder ->
            page.navigate("${server.baseUrl}/places")
            page.locator("a[href='/map']").first().click()
            page.waitForSelector("#map")
            page.goBack()
            page.waitForTimeout(500.0)
            recorder.assertNoErrors("rapidUnmountDuringSvgFetch")
        }
    }

    @Test
    fun mobileViewportRendersAndInteractsCleanly() =
        openPage(browser, PageOptions(width = 390, height = 844, hasTouch = true)) { page, recorder ->
            page.navigate("${server.baseUrl}/map")
            waitForMapReady(page)

            expandLayersControl(page, isTouch = true)
            page.locator(".leaflet-control-layers-base label", hasText("Hand-drawn")).locator("input").click()
            page.waitForTimeout(150.0)

            page.locator(".country-select-button").click()
            page.waitForSelector(".country-select-dropdown.show")
            page.locator(".country-select-dropdown .country-option").first().click()

            page.locator(".leaflet-control-zoom-in").click()
            page.locator(".leaflet-control-zoom-out").click()
            page.waitForTimeout(200.0)
            recorder.assertNoErrors("mobileViewportRendersAndInteractsCleanly")
        }

    @Test
    fun fullZoomRangeAndEdgePanningHaveNoTile404sOrErrors() = openPage(browser) { page, recorder ->
        page.navigate("${server.baseUrl}/map")
        waitForMapReady(page)

        repeat(2) { page.locator(".leaflet-control-zoom-out").click() }
        page.waitForTimeout(150.0)
        repeat(7) { page.locator(".leaflet-control-zoom-in").click() }
        page.waitForTimeout(250.0)

        val mapBox = assertNotNull(page.locator("#map").boundingBox())
        dragMap(page, mapBox, dx = 300.0, dy = 200.0)
        dragMap(page, mapBox, dx = -300.0, dy = -200.0)
        page.waitForTimeout(200.0)

        expandLayersControl(page)
        page.locator(".leaflet-control-layers-base label", hasText("Hand-drawn")).locator("input").click()
        page.waitForTimeout(250.0)
        repeat(7) { page.locator(".leaflet-control-zoom-out").click() }
        page.waitForTimeout(250.0)
        dragMap(page, mapBox, dx = 250.0, dy = 180.0)
        page.waitForTimeout(250.0)
        recorder.assertNoErrors("fullZoomRangeAndEdgePanningHaveNoTile404sOrErrors")
    }

    @Test
    fun countryHighlightFadesAndCleansUrlAndBlocksMapClick() = openPage(browser) { page, recorder ->
        page.navigate("${server.baseUrl}/map?country=Asil")
        waitForMapReady(page)
        assertEquals("Asil", page.locator(".country-select-button span").innerText().trim())

        page.waitForFunction(
            """
            () => window.location.search === '' &&
                document.querySelector('.country-select-button span')?.textContent?.trim() === 'Country'
            """.trimIndent()
        )

        page.evaluate(
            """
            () => {
                window.__mapClickCount = 0;
                document.getElementById('map').addEventListener('click', (e) => {
                    if (!e.target.closest('.country-select-container')) {
                        window.__mapClickCount += 1;
                    }
                });
            }
            """.trimIndent()
        )
        page.locator(".country-select-button").click()
        page.waitForSelector(".country-select-dropdown.show")
        page.locator(".country-select-dropdown .country-option[data-value='Asil']").click()
        page.waitForTimeout(150.0)
        val mapClicks = (page.evaluate("() => window.__mapClickCount") as Number).toInt()
        assertEquals(0, mapClicks, "Country dropdown click leaked onto #map")
        recorder.assertNoErrors("countryHighlightFadesAndCleansUrlAndBlocksMapClick")
    }

    private fun hasText(text: String) =
        com.microsoft.playwright.Page.LocatorOptions().setHasText(text)

    private fun dragMap(page: com.microsoft.playwright.Page, box: BoundingBox, dx: Double, dy: Double) {
        val startX = box.x + box.width * 0.5
        val startY = box.y + box.height * 0.5
        page.mouse().move(startX, startY)
        page.mouse().down()
        page.mouse().move(startX + dx, startY + dy, com.microsoft.playwright.Mouse.MoveOptions().setSteps(8))
        page.mouse().up()
    }
}
