package com.veldekar.e2e

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.microsoft.playwright.Browser
import com.microsoft.playwright.BrowserType
import com.microsoft.playwright.CDPSession
import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.Playwright
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.MouseButton
import com.microsoft.playwright.options.WaitForSelectorState
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import java.nio.file.Path
import java.util.regex.Pattern
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ImageContextMenuE2eTest {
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
    fun desktopHomeRightClickOpensFloatingMenuAndCopiesUrl() = openPage(browser) { page, recorder ->
        page.context().grantPermissions(listOf("clipboard-read", "clipboard-write"))
        page.navigate("${server.baseUrl}/")
        val firstThumb = page.locator("main img").first()
        firstThumb.waitFor()

        firstThumb.click(Locator.ClickOptions().setButton(MouseButton.RIGHT))
        val menu = page.locator("[role='menu']")
        menu.waitFor()
        assertTrue(menu.innerText().contains("Full Sized Image"))

        val copyBtn = menu.locator("button[aria-label^='Copy URL']").first()
        copyBtn.click()
        menu.locator("button:has-text('Copied')").first().waitFor()

        page.locator("[role='menu']").waitFor(
            Locator.WaitForOptions().setState(WaitForSelectorState.DETACHED)
        )

        firstThumb.click(Locator.ClickOptions().setButton(MouseButton.RIGHT))
        menu.waitFor()
        page.keyboard().press("Escape")
        menu.waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.DETACHED))

        firstThumb.click(
            Locator.ClickOptions()
                .setButton(MouseButton.RIGHT)
                .setModifiers(listOf(com.microsoft.playwright.options.KeyboardModifier.SHIFT))
        )
        page.waitForTimeout(150.0)
        assertEquals(0, page.locator("[role='menu']").count())
        recorder.assertNoErrors("desktopHomeRightClickOpensFloatingMenuAndCopiesUrl")
    }

    @Test
    fun mobileHomeLongPressOpensBottomSheetWithoutNavigating() =
        openPage(browser, PageOptions(width = 390, height = 844, hasTouch = true)) { page, recorder ->
            page.context().grantPermissions(listOf("clipboard-read", "clipboard-write"))
            page.navigate("${server.baseUrl}/")
            val firstThumb = page.locator("main img").first()
            firstThumb.waitFor()
            firstThumb.scrollIntoViewIfNeeded()

            val box = assertNotNull(firstThumb.boundingBox())
            val cx = box.x + box.width / 2.0
            val cy = box.y + box.height / 2.0
            val cdp = page.context().newCDPSession(page)
            try {
                dispatchTouch(cdp, "touchStart", cx, cy)
                page.waitForTimeout(550.0)

                val dialog = page.locator("[role='dialog'][aria-label='Image actions']")
                dialog.waitFor()
                val dialogBox = assertNotNull(dialog.boundingBox())
                assertTrue(
                    dialogBox.y + dialogBox.height >= 835.0,
                    "Expected bottom sheet docked at bottom of 844px viewport, got $dialogBox"
                )
                assertTrue(dialog.innerText().contains("Full Sized Image"))

                dispatchTouch(cdp, "touchEnd", cx, cy)
                page.waitForTimeout(200.0)

                assertTrue(dialog.isVisible(), "Bottom sheet closed prematurely on finger lift")
                assertThat(page).hasURL("${server.baseUrl}/")

                dialog.locator("button[aria-label='Close image menu']").click()
                dialog.waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.DETACHED))

                dispatchTouch(cdp, "touchStart", cx, cy)
                page.waitForTimeout(550.0)
                dialog.waitFor()
                dispatchTouch(cdp, "touchEnd", cx, cy)

                val copyBtn = dialog.locator("button[aria-label^='Copy URL']").first()
                copyBtn.click()
                dialog.locator("button:has-text('Copied')").first().waitFor()
                dialog.waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.DETACHED))
            } finally {
                cdp.detach()
            }
            recorder.assertNoErrors("mobileHomeLongPressOpensBottomSheetWithoutNavigating")
        }

    @Test
    fun mobileHomeShortTapNavigatesAndVerticalDragDoesNotOpenMenu() =
        openPage(browser, PageOptions(width = 390, height = 844, hasTouch = true)) { page, recorder ->
            page.navigate("${server.baseUrl}/")
            val firstThumb = page.locator("main img").first()
            firstThumb.waitFor()
            firstThumb.scrollIntoViewIfNeeded()

            val box = assertNotNull(firstThumb.boundingBox())
            val cx = box.x + box.width / 2.0
            val cy = box.y + box.height / 2.0
            val cdp = page.context().newCDPSession(page)
            try {
                dispatchTouch(cdp, "touchStart", cx, cy)
                page.waitForTimeout(150.0)
                dispatchTouch(cdp, "touchMove", cx, cy - 25.0)
                page.waitForTimeout(400.0)
                dispatchTouch(cdp, "touchEnd", cx, cy - 25.0)
                page.waitForTimeout(100.0)

                assertEquals(0, page.locator("[role='dialog'][aria-label='Image actions']").count())
                assertThat(page).hasURL("${server.baseUrl}/")

                firstThumb.scrollIntoViewIfNeeded()
                val tapBox = assertNotNull(firstThumb.boundingBox())
                val tx = tapBox.x + tapBox.width / 2.0
                val ty = tapBox.y + tapBox.height / 2.0
                dispatchTouch(cdp, "touchStart", tx, ty)
                page.waitForTimeout(60.0)
                dispatchTouch(cdp, "touchEnd", tx, ty)

                val baseUrlRegex = server.baseUrl.replace(".", "\\.")
                assertThat(page).hasURL(Pattern.compile("^$baseUrlRegex/\\d{4}-\\d{2}-\\d{2}$"))
            } finally {
                cdp.detach()
            }
            recorder.assertNoErrors("mobileHomeShortTapNavigatesAndVerticalDragDoesNotOpenMenu")
        }

    @Test
    fun mobileSpellsLongPressOpensBottomSheetWithoutNavigating() =
        openPage(browser, PageOptions(width = 390, height = 844, hasTouch = true)) { page, recorder ->
            page.navigate("${server.baseUrl}/spells")
            val firstThumb = page.locator("main img").first()
            firstThumb.waitFor()
            firstThumb.scrollIntoViewIfNeeded()

            assertFalse(page.locator("text=Casting Time").first().isVisible())

            val box = assertNotNull(firstThumb.boundingBox())
            val cx = box.x + box.width / 2.0
            val cy = box.y + box.height / 2.0
            val cdp = page.context().newCDPSession(page)
            try {
                dispatchTouch(cdp, "touchStart", cx, cy)
                page.waitForTimeout(550.0)

                val dialog = page.locator("[role='dialog'][aria-label='Image actions']")
                dialog.waitFor()
                assertTrue(dialog.innerText().contains("Full Sized Image"))
                dispatchTouch(cdp, "touchEnd", cx, cy)
                page.waitForTimeout(200.0)

                assertTrue(dialog.isVisible(), "Bottom sheet closed on finger lift")
                assertThat(page).hasURL("${server.baseUrl}/spells")
                assertEquals(0, page.locator("text=Casting Time").count(), "Long press accidentally expanded spell")

                dialog.locator("button[aria-label='Close image menu']").click()
                dialog.waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.DETACHED))

                dispatchTouch(cdp, "touchStart", cx, cy)
                page.waitForTimeout(60.0)
                dispatchTouch(cdp, "touchEnd", cx, cy)
                val baseUrlRegex = server.baseUrl.replace(".", "\\.")
                assertThat(page).hasURL(Pattern.compile("^$baseUrlRegex/spell-[a-z0-9-]+$"))
                page.locator("text=Casting Time").first().waitFor()
            } finally {
                cdp.detach()
            }
            recorder.assertNoErrors("mobileSpellsLongPressOpensBottomSheetWithoutNavigating")
        }

    @Test
    fun mobileSpellDetailPageLongPressOpensBottomSheet() =
        openPage(browser, PageOptions(width = 390, height = 844, hasTouch = true)) { page, recorder ->
            page.navigate("${server.baseUrl}/spells")
            val firstSpellLink = page.locator("main a[href^='/spell-']").first()
            firstSpellLink.waitFor()
            val spellHref = assertNotNull(firstSpellLink.getAttribute("href"))

            page.navigate("${server.baseUrl}$spellHref")
            val heroThumb = page.locator("main img").first()
            heroThumb.waitFor()
            heroThumb.scrollIntoViewIfNeeded()

            val box = assertNotNull(heroThumb.boundingBox())
            val cx = box.x + box.width / 2.0
            val cy = box.y + box.height / 2.0
            val cdp = page.context().newCDPSession(page)
            try {
                dispatchTouch(cdp, "touchStart", cx, cy)
                page.waitForTimeout(550.0)

                val dialog = page.locator("[role='dialog'][aria-label='Image actions']")
                dialog.waitFor()
                assertTrue(dialog.innerText().contains("Full Sized Image"))
                dispatchTouch(cdp, "touchEnd", cx, cy)
                page.waitForTimeout(200.0)
                assertTrue(dialog.isVisible())
            } finally {
                cdp.detach()
            }
            recorder.assertNoErrors("mobileSpellDetailPageLongPressOpensBottomSheet")
        }

    private fun dispatchTouch(cdp: CDPSession, type: String, x: Double, y: Double) {
        val touchPoints = JsonArray()
        if (type != "touchEnd" && type != "touchCancel") {
            touchPoints.add(
                JsonObject().apply {
                    addProperty("x", x)
                    addProperty("y", y)
                    addProperty("id", 0)
                }
            )
        }
        val params = JsonObject().apply {
            addProperty("type", type)
            add("touchPoints", touchPoints)
        }
        cdp.send("Input.dispatchTouchEvent", params)
    }
}
