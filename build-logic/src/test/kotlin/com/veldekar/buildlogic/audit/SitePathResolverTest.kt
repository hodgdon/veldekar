package com.veldekar.buildlogic.audit

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SitePathResolverTest {

    private val exportedFiles = setOf(
        "index.html",
        "2024-07-05.html",
        "veldekar.js",
        "ai/2023-01-14.webp",
        "flags/Freeburg.svg",
        "leaflet/countries.js",
        "leaflet/Leaflet.CountrySelect.js",
        "docs/index.html",
        "images/my image.webp",
    )

    private val resolver = SitePathResolver("https://veldekar.com", exportedFiles)

    @Test
    fun `resolves clean URLs, anchors, and cache-busted queries`() {
        assertEquals(SitePathResolver.ResolveResult.Matched("index.html"), resolver.resolve("/", "2024-07-05.html"))
        assertEquals(SitePathResolver.ResolveResult.Matched("2024-07-05.html"), resolver.resolve("/2024-07-05", "index.html"))
        assertEquals(
            SitePathResolver.ResolveResult.Matched("2024-07-05.html"),
            resolver.resolve("/2024-07-05#newgrowth-8", "index.html"),
        )
        assertEquals(
            SitePathResolver.ResolveResult.Matched("veldekar.js"),
            resolver.resolve("/veldekar.js?v=19c18851", "index.html"),
        )
        assertEquals(
            SitePathResolver.ResolveResult.Matched("docs/index.html"),
            resolver.resolve("/docs/", "index.html"),
        )
    }

    @Test
    fun `resolves local origin URLs and ignores external or non-http URLs`() {
        assertEquals(
            SitePathResolver.ResolveResult.Matched("ai/2023-01-14.webp"),
            resolver.resolve("https://veldekar.com/ai/2023-01-14.webp", "index.html"),
        )
        assertEquals(
            SitePathResolver.ResolveResult.Matched("index.html"),
            resolver.resolve("https://veldekar.com", "2024-07-05.html"),
        )
        assertEquals(
            SitePathResolver.ResolveResult.Ignored,
            resolver.resolve("https://example.com/external.css", "map.html"),
        )
        assertEquals(SitePathResolver.ResolveResult.Ignored, resolver.resolve("data:image/svg+xml,foo", "index.html"))
        assertEquals(SitePathResolver.ResolveResult.Ignored, resolver.resolve("mailto:dm@veldekar.com", "index.html"))
        assertEquals(SitePathResolver.ResolveResult.Ignored, resolver.resolve("#section", "index.html"))
    }

    @Test
    fun `resolves relative paths from subdirectories and decodes percent escapes`() {
        assertEquals(
            SitePathResolver.ResolveResult.Matched("flags/Freeburg.svg"),
            resolver.resolve("../flags/Freeburg.svg", "leaflet/countries.js"),
        )
        assertEquals(
            SitePathResolver.ResolveResult.Matched("leaflet/Leaflet.CountrySelect.js"),
            resolver.resolve("Leaflet.CountrySelect.js", "leaflet/countries.js"),
        )
        assertEquals(
            SitePathResolver.ResolveResult.Matched("images/my image.webp"),
            resolver.resolve("/images/my%20image.webp", "index.html"),
        )
        assertEquals(
            SitePathResolver.ResolveResult.Dangling("images/missing.webp"),
            resolver.resolve("/images/missing.webp", "index.html"),
        )
    }

    @Test
    fun `matches glob patterns with star, double star, and question mark`() {
        assertTrue(SitePathResolver.globMatches("CNAME", "CNAME"))
        assertFalse(SitePathResolver.globMatches("CNAME", "sub/CNAME"))
        assertTrue(SitePathResolver.globMatches("flags/*.svg", "flags/Freeburg.svg"))
        assertFalse(SitePathResolver.globMatches("flags/*.svg", "flags/sub/Freeburg.svg"))
        assertTrue(SitePathResolver.globMatches("worldTiles/**/*.webp", "worldTiles/-3/0/0.webp"))
        assertTrue(SitePathResolver.globMatches("worldTiles/**/*.webp", "worldTiles/0.webp"))
        assertTrue(SitePathResolver.globMatches("a?c.webp", "abc.webp"))
        assertFalse(SitePathResolver.globMatches("a?c.webp", "abbc.webp"))
    }
}
