package com.veldekar.e2e

import com.microsoft.playwright.Browser
import com.microsoft.playwright.BrowserType
import com.microsoft.playwright.Locator
import com.microsoft.playwright.Playwright
import com.microsoft.playwright.options.WaitForSelectorState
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
class SpellsE2eTest {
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
    fun mobileSpellsUseFocusNavigationAndAccessibleTargets() =
        openPage(browser, PageOptions(width = 390, height = 844, hasTouch = true)) { page, recorder ->
            page.navigate("${server.baseUrl}/spells")
            val firstSpellLink = page.locator("main a[href^='/spell-']").first()
            firstSpellLink.waitFor()
            val spellHref = assertNotNull(firstSpellLink.getAttribute("href"))
            val spellId = spellHref.removePrefix("/spell-")

            assertFalse(page.locator("button:has-text('Expand All')").isVisible())
            assertEquals(0, page.locator("button.spell-toggle-button").count())

            val blurb = page.locator("#$spellId > div").first().locator("span").last()
            blurb.scrollIntoViewIfNeeded()
            val blurbBox = assertNotNull(blurb.boundingBox())
            page.touchscreen().tap(blurbBox.x + blurbBox.width / 2.0, blurbBox.y + blurbBox.height / 2.0)

            page.waitForFunction("href => window.location.pathname === href", spellHref)

            val closeLink = page.locator("a[aria-label='Close and return to spells list']")
            closeLink.waitFor()
            assertTrue(closeLink.isVisible())
            val closeBox = assertNotNull(closeLink.boundingBox())
            assertTrue(closeBox.width >= 44.0, "Expected close link width >= 44px, got ${closeBox.width}")
            assertTrue(closeBox.height >= 44.0, "Expected close link height >= 44px, got ${closeBox.height}")

            val componentsButton = page.locator("button[aria-label^='Toggle component definitions']")
            componentsButton.waitFor()
            val componentsBox = assertNotNull(componentsButton.boundingBox())
            assertTrue(
                componentsBox.height >= 44.0,
                "Expected components toggle height >= 44px, got ${componentsBox.height}",
            )
            assertEquals("false", componentsButton.getAttribute("aria-expanded"))

            componentsButton.tap()
            val definitionLabel = page.locator("text=spoken incantation")
                .or(page.locator("text=measured and precise movement"))
                .or(page.locator("text=particular object consumed"))
                .first()
            definitionLabel.waitFor()
            assertEquals("true", componentsButton.getAttribute("aria-expanded"))
            assertTrue(definitionLabel.isVisible())

            closeLink.tap()
            page.waitForFunction(
                "id => window.location.pathname === '/spells' && window.location.hash === '#' + id",
                spellId,
            )
            recorder.assertNoErrors("mobileSpellsUseFocusNavigationAndAccessibleTargets")
        }

    @Test
    fun desktopSpellsExpandInlineWithoutToggleButton() =
        openPage(browser, PageOptions(width = 1280, height = 800)) { page, recorder ->
            page.navigate("${server.baseUrl}/spells")
            val expandAllButton = page.locator("button:has-text('Expand All')")
            expandAllButton.waitFor()
            assertTrue(expandAllButton.isVisible())
            assertEquals(0, page.locator("button.spell-toggle-button").count())

            val firstSpellLink = page.locator("main a[href^='/spell-']").first()
            val spellHref = assertNotNull(firstSpellLink.getAttribute("href"))
            val spellId = spellHref.removePrefix("/spell-")
            val blurb = page.locator("#$spellId > div").first().locator("span").last()

            blurb.click()
            val castingTime = page.locator("text=Casting Time").first()
            castingTime.waitFor()
            assertEquals("/spells", page.evaluate("() => window.location.pathname"))
            assertTrue(castingTime.isVisible())

            blurb.click()
            castingTime.waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.DETACHED))
            assertFalse(castingTime.isVisible())

            expandAllButton.click()
            val collapseAllButton = page.locator("button:has-text('Collapse All')")
            collapseAllButton.waitFor()
            castingTime.waitFor()
            assertTrue(castingTime.isVisible())

            collapseAllButton.click()
            expandAllButton.waitFor()
            castingTime.waitFor(Locator.WaitForOptions().setState(WaitForSelectorState.DETACHED))
            assertFalse(castingTime.isVisible())

            firstSpellLink.click()
            page.waitForFunction("href => window.location.pathname === href", spellHref)
            recorder.assertNoErrors("desktopSpellsExpandInlineWithoutToggleButton")
        }
}
