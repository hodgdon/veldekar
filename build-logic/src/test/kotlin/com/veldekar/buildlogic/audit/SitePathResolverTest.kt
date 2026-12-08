package com.veldekar.buildlogic.audit

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.Test
import kotlin.test.assertEquals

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

    @ParameterizedTest
    @CsvSource(
        "/, 2024-07-05.html, index.html",
        "/2024-07-05, index.html, 2024-07-05.html",
        "/2024-07-05#newgrowth-8, index.html, 2024-07-05.html",
        "/veldekar.js?v=19c18851, index.html, veldekar.js",
        "/docs/, index.html, docs/index.html",
        "https://veldekar.com/ai/2023-01-14.webp, index.html, ai/2023-01-14.webp",
        "https://veldekar.com, 2024-07-05.html, index.html",
        "../flags/Freeburg.svg, leaflet/countries.js, flags/Freeburg.svg",
        "Leaflet.CountrySelect.js, leaflet/countries.js, leaflet/Leaflet.CountrySelect.js",
        "/images/my%20image.webp, index.html, images/my image.webp",
    )
    fun `resolves matching local URLs, anchors, queries, relative paths, and percent escapes`(
        rawRef: String,
        fromFile: String,
        expectedPath: String,
    ) {
        assertEquals(SitePathResolver.ResolveResult.Matched(expectedPath), resolver.resolve(rawRef, fromFile))
    }

    @ParameterizedTest
    @CsvSource(
        delimiter = '|',
        value = [
            "https://example.com/external.css | map.html",
            "data:image/svg+xml,foo | index.html",
            "mailto:dm@veldekar.com | index.html",
            "#section | index.html",
        ],
    )
    fun `ignores external and non-http references`(rawRef: String, fromFile: String) {
        assertEquals(SitePathResolver.ResolveResult.Ignored, resolver.resolve(rawRef, fromFile))
    }

    @Test
    fun `reports dangling local reference when target does not exist`() {
        assertEquals(
            SitePathResolver.ResolveResult.Dangling("images/missing.webp"),
            resolver.resolve("/images/missing.webp", "index.html"),
        )
    }

    @ParameterizedTest
    @CsvSource(
        "CNAME, CNAME, true",
        "CNAME, sub/CNAME, false",
        "flags/*.svg, flags/Freeburg.svg, true",
        "flags/*.svg, flags/sub/Freeburg.svg, false",
        "worldTiles/**/*.webp, worldTiles/-3/0/0.webp, true",
        "worldTiles/**/*.webp, worldTiles/0.webp, true",
        "a?c.webp, abc.webp, true",
        "a?c.webp, abbc.webp, false",
    )
    fun `matches glob patterns with star, double star, and question mark`(
        pattern: String,
        path: String,
        expected: Boolean,
    ) {
        assertEquals(expected, SitePathResolver.globMatches(pattern, path))
    }
}
