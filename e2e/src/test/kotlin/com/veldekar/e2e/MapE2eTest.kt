package com.veldekar.e2e

import com.microsoft.playwright.Browser
import com.microsoft.playwright.BrowserType
import com.microsoft.playwright.Locator
import com.microsoft.playwright.Playwright
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.BoundingBox
import com.microsoft.playwright.options.WaitForSelectorState
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import java.nio.file.Path
import java.util.regex.Pattern
import kotlin.math.abs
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

        assertThat(page.locator("#map")).hasCSS("background-color", "rgb(194, 224, 255)")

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

        // Verify modern web map corner layout and removal of legacy detached controls
        assertEquals(0, page.locator(".leaflet-control-close-btn").count())
        assertEquals(0, page.locator(".country-select-container").count())
        assertEquals(0, page.locator("#country-select").count())

        val searchBar = page.locator(".leaflet-top.leaflet-left .map-search-bar")
        assertTrue(searchBar.isVisible())
        val searchBarBox = assertNotNull(searchBar.boundingBox())
        assertTrue(abs(searchBarBox.height - 40.0) <= 1.0, "Expected .map-search-bar height ~40px, got ${searchBarBox.height}")

        val homeLink = searchBar.locator("a.map-home-link[aria-label='Back to Veldekar home page'][title='Back to Veldekar']")
        assertTrue(homeLink.isVisible())
        val emblemLoaded = page.evaluate(
            """
            () => {
                const img = document.querySelector('a.map-home-link img.map-home-emblem');
                return Boolean(img && img.src.includes('favicon.svg') && img.complete && img.naturalWidth > 0);
            }
            """.trimIndent()
        ) as Boolean
        assertTrue(emblemLoaded, "Expected loaded favicon.svg emblem inside home link")
        assertEquals(
            "Search places & countries...",
            searchBar.locator("#place-search-input").getAttribute("placeholder")
        )

        val layersControl = page.locator(".leaflet-top.leaflet-right .leaflet-control-layers")
        assertTrue(layersControl.isVisible())
        val layersBox = assertNotNull(layersControl.boundingBox())
        assertTrue(abs(layersBox.height - 40.0) <= 1.0, "Expected collapsed layers control height ~40px, got ${layersBox.height}")
        assertFalse(layersControl.locator(".layers-active-badge").isVisible())

        val zoomControl = page.locator(".leaflet-bottom.leaflet-right .leaflet-control-zoom")
        val attribution = page.locator(".leaflet-bottom.leaflet-right .leaflet-control-attribution")
        assertTrue(zoomControl.isVisible())
        assertTrue(attribution.isVisible())
        val zoomBox = assertNotNull(zoomControl.boundingBox())
        val attrBox = assertNotNull(attribution.boundingBox())
        assertTrue(
            zoomBox.y + zoomBox.height <= attrBox.y + 1.0,
            "Expected bottom-right zoom stacked above attribution (zoomBottom=${zoomBox.y + zoomBox.height}, attrTop=${attrBox.y})"
        )
        assertTrue(attribution.innerText().contains("Veldekar"))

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
        assertThat(zoneLabel).containsClass("leaflet-control-layers-disabled")
        assertTrue(zoneLabel.locator("input").isDisabled)

        page.locator(".leaflet-control-layers-base label", hasText("Hand-drawn")).locator("input").click()
        page.waitForFunction(
            """
            () => Array.from(document.querySelectorAll('#map img.leaflet-tile'))
                .some(img => img.src.includes('/worldTiles/') && img.complete && img.naturalWidth > 0)
            """.trimIndent()
        )
        assertThat(page.locator("#map")).not().hasCSS("background-color", "rgb(194, 224, 255)")

        page.locator(".leaflet-control-layers-base label", hasText("Vector")).locator("input").click()
        assertThat(page.locator("#map")).hasCSS("background-color", "rgb(194, 224, 255)")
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
        page.locator(".veldekar-waypoint-icon").nth(1).waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.ATTACHED))

        // Collapse layers control by clicking map and verify active optional overlays badge shows "2"
        page.locator("#map").click(Locator.ClickOptions().setPosition(100.0, 200.0))
        val layersBadge = page.locator(".leaflet-control-layers .layers-active-badge")
        layersBadge.waitFor()
        assertThat(layersBadge).hasText("2")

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
        assertThat(zoneLabel).not().containsClass("leaflet-control-layers-disabled")

        assertThat(page.locator("#map .leaflet-overlay-pane svg").first()).hasCSS("opacity", "0")

        zoneLabel.locator("input").click()
        assertThat(page.locator("#map .leaflet-overlay-pane svg").first()).hasCSS("opacity", "1")

        page.locator(".leaflet-control-zoom-out").click()
        page.locator(".leaflet-control-zoom-out").click()
        page.waitForTimeout(250.0)

        val mapBox = assertNotNull(page.locator("#map").boundingBox())
        dragMap(page, mapBox, dx = 180.0, dy = 120.0)
        page.waitForTimeout(200.0)

        val svgBox = assertNotNull(page.locator("#map .leaflet-overlay-pane svg").first().boundingBox())
        assertTrue(svgBox.width > 0.0)
        recorder.assertNoErrors("zoomAndPanUpdateZoneTilesAndVectorVisibility")
    }

    @Test
    fun countryDropdownSelectsAndHighlightsCountry() = openPage(browser) { page, recorder ->
        page.navigate("${server.baseUrl}/map")
        waitForMapReady(page)

        val searchInput = page.locator("#place-search-input")
        val chevronBtn = page.locator(".place-search-chevron")
        val clearBtn = page.locator("button[aria-label='Clear search']")
        assertTrue(chevronBtn.isVisible())
        assertFalse(clearBtn.isVisible())

        searchInput.focus()
        page.waitForSelector("#place-search-listbox.show")
        assertThat(page.locator("#place-search-listbox .place-search-section-header")).hasText("COUNTRIES")
        val options = page.locator("#place-search-listbox .place-search-country-option")
        assertEquals(28, options.count())

        val firstBox = assertNotNull(options.nth(0).boundingBox())
        val secondBox = assertNotNull(options.nth(1).boundingBox())
        assertTrue(
            abs(firstBox.y - secondBox.y) <= 2.0 && secondBox.x > firstBox.x,
            "Expected 2-column grid for COUNTRIES dropdown (first=$firstBox, second=$secondBox)"
        )

        val asilOption = page.locator("#place-search-listbox .place-search-country-option[data-country='Asil']")
        assertThat(asilOption.locator(".country-option-flag")).hasCSS("background-image", Pattern.compile("asil\\.svg"))

        asilOption.click()
        assertThat(page.locator("#place-search-listbox")).not().containsClass("show")
        val isStillFocused = page.evaluate(
            "() => Boolean(document.activeElement && document.activeElement.id === 'place-search-input')"
        ) as Boolean
        assertFalse(isStillFocused, "Expected search input to blur after selecting a country")
        assertEquals("Asil", searchInput.inputValue())
        assertTrue(clearBtn.isVisible())
        assertFalse(chevronBtn.isVisible())
        page.waitForSelector("#map .leaflet-overlay-pane path.leaflet-interactive:not(.freeburg-city-hotspot)")

        clearBtn.click()
        assertEquals("", searchInput.inputValue())
        assertTrue(chevronBtn.isVisible())
        assertFalse(clearBtn.isVisible())
        page.waitForSelector("#place-search-listbox.show .place-search-section-header")
        assertThat(page).hasURL("${server.baseUrl}/map")
        recorder.assertNoErrors("countryDropdownSelectsAndHighlightsCountry")
    }

    @Test
    fun urlQueryParametersConfigureMapState() = openPage(browser) { page, recorder ->
        page.navigate("${server.baseUrl}/map?country=Bondovriar")
        waitForMapReady(page)
        assertEquals("Bondōvriar", page.locator("#place-search-input").inputValue())
        page.waitForSelector("#map .leaflet-overlay-pane path.leaflet-interactive:not(.freeburg-city-hotspot)")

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
        page.locator(".veldekar-waypoint-icon").nth(1).waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.ATTACHED))
        assertThat(page.locator(".leaflet-control-layers .layers-active-badge")).hasText("2")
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
        assertThat(mousePos).hasText(Pattern.compile("^x: \\d+, y: \\d+$"))

        page.navigate("${server.baseUrl}/map?freeburg=1")
        waitForMapReady(page)
        page.waitForSelector(".freeburg-modal-backdrop.open .freeburg-modal-body svg")

        page.navigate("${server.baseUrl}/map?place=Gideon%20Forest")
        waitForMapReady(page)
        assertEquals("Gideon Forest", page.locator("#place-search-input").inputValue())
        page.waitForSelector("#map .leaflet-overlay-pane path.leaflet-interactive:not(.freeburg-city-hotspot)")
        assertThat(page).hasURL("${server.baseUrl}/map")
        recorder.assertNoErrors("urlQueryParametersConfigureMapState")
    }

    @Test
    fun freeburgModalOpensFromMapAndCloses() = openPage(browser) { page, recorder ->
        page.navigate("${server.baseUrl}/map")
        waitForMapReady(page)

        page.locator(".freeburg-city-hotspot").click()
        page.waitForSelector(".freeburg-modal-backdrop.open .freeburg-modal-body svg")

        page.keyboard().press("Escape")
        assertThat(page.locator(".freeburg-modal-backdrop")).not().containsClass("open")

        page.locator(".freeburg-city-hotspot").click()
        page.waitForSelector(".freeburg-modal-backdrop.open")
        page.locator(".freeburg-modal-close").click()
        assertThat(page.locator(".freeburg-modal-backdrop")).not().containsClass("open")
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
            page.locator("a.map-home-link").click()
            assertThat(page).hasURL("${server.baseUrl}/")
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

            val barBox = assertNotNull(page.locator(".map-search-bar").boundingBox())
            val layersBox = assertNotNull(page.locator(".leaflet-control-layers").boundingBox())
            assertTrue(
                barBox.x + barBox.width + 8.0 <= layersBox.x,
                "Expected mobile search bar to avoid colliding with layers control (bar=$barBox, layers=$layersBox)"
            )
            assertTrue(
                abs(barBox.y - layersBox.y) <= 1.0,
                "Expected mobile search bar and layers control aligned on top row (bar=$barBox, layers=$layersBox)"
            )

            expandLayersControl(page, isTouch = true)
            page.locator(".leaflet-control-layers-base label", hasText("Hand-drawn")).locator("input").click()
            page.waitForTimeout(150.0)

            val searchInput = page.locator("#place-search-input")
            searchInput.tap()
            page.waitForSelector("#place-search-listbox.show .place-search-country-option")
            page.locator("#place-search-listbox .place-search-country-option").first().tap()
            assertThat(page.locator("#place-search-listbox")).not().containsClass("show")

            page.locator("button[aria-label='Clear search']").tap()
            searchInput.fill("asil")
            page.waitForSelector("#place-search-listbox.show")
            page.locator("#place-search-listbox .place-search-option", hasText("Asil")).first().tap()
            assertThat(page.locator("#place-search-listbox")).not().containsClass("show")
            assertEquals("Asil", searchInput.inputValue())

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
        val searchInput = page.locator("#place-search-input")
        assertEquals("Asil", searchInput.inputValue())

        assertThat(page).hasURL("${server.baseUrl}/map")

        page.evaluate(
            """
            () => {
                window.__mapClickCount = 0;
                document.getElementById('map').addEventListener('click', (e) => {
                    if (!e.target.closest('.place-search-container')) {
                        window.__mapClickCount += 1;
                    }
                });
            }
            """.trimIndent()
        )
        page.locator("button[aria-label='Clear search']").click()
        page.waitForSelector("#place-search-listbox.show .place-search-country-option")
        page.locator("#place-search-listbox .place-search-country-option[data-country='Asil']").click()
        page.waitForTimeout(150.0)
        val mapClicks = (page.evaluate("() => window.__mapClickCount") as Number).toInt()
        assertEquals(0, mapClicks, "Country dropdown click leaked onto #map")
        recorder.assertNoErrors("countryHighlightFadesAndCleansUrlAndBlocksMapClick")
    }

    @Test
    fun placeSearchFindsHighlightsAndIsolatesMapEvents() = openPage(browser) { page, recorder ->
        page.navigate("${server.baseUrl}/map")
        waitForMapReady(page)

        val searchInput = page.locator("#place-search-input")
        searchInput.fill("bondov")
        page.waitForSelector("#place-search-listbox.show")
        val bondovOptions = page.locator("#place-search-listbox .place-search-option", hasText("Bondōvriar"))
        assertEquals(1, bondovOptions.count(), "Expected deduplicated Free City entry for Bondōvriar")
        assertThat(bondovOptions.first().locator(".place-search-type-badge")).hasText("Free City")

        searchInput.press("ArrowDown")
        searchInput.press("Enter")
        assertThat(page.locator("#place-search-listbox")).not().containsClass("show")
        assertEquals("Bondōvriar", searchInput.inputValue())
        page.waitForSelector("#map .leaflet-overlay-pane path.leaflet-interactive:not(.freeburg-city-hotspot)")

        page.locator("button[aria-label='Clear search']").click()
        assertEquals("", searchInput.inputValue())

        page.evaluate(
            """
            () => {
                window.__placeSearchMapClicks = 0;
                document.getElementById('map').addEventListener('click', (e) => {
                    if (!e.target.closest('.place-search-container')) {
                        window.__placeSearchMapClicks += 1;
                    }
                });
            }
            """.trimIndent()
        )
        searchInput.fill("lake ennison")
        page.waitForSelector("#place-search-listbox.show")
        val ennisonOpt = page.locator("#place-search-listbox .place-search-option", hasText("L. Ennison"))
        assertThat(ennisonOpt.first().locator(".place-search-type-badge")).hasText("Lake")
        ennisonOpt.first().click()
        assertEquals("L. Ennison", searchInput.inputValue())
        page.waitForSelector("#map .leaflet-overlay-pane path.leaflet-interactive:not(.freeburg-city-hotspot)")
        val mapClicks = (page.evaluate("() => window.__placeSearchMapClicks") as Number).toInt()
        assertEquals(0, mapClicks, "Place search result click leaked onto #map")

        searchInput.fill("sea of stars")
        page.waitForSelector("#place-search-listbox.show")
        val seaOpt = page.locator("#place-search-listbox .place-search-option", hasText("Sea of Stars"))
        assertEquals(1, seaOpt.count())
        assertThat(seaOpt.first().locator(".place-search-type-badge")).hasText("Ocean")
        seaOpt.first().click()
        assertEquals("Sea of Stars", searchInput.inputValue())

        searchInput.fill("zzzznotaplace")
        page.waitForSelector("#place-search-listbox.show .place-search-empty")
        assertThat(page.locator("#place-search-listbox .place-search-empty")).hasText("No matching places found")
        recorder.assertNoErrors("placeSearchFindsHighlightsAndIsolatesMapEvents")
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
