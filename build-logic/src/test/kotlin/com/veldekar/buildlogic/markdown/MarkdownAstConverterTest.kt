package com.veldekar.buildlogic.markdown

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MarkdownAstConverterTest {
    private val json = Json

    @Test
    fun `encodes plain paragraph as bare string and formatted paragraph with inline tags`() {
        val encoded = MarkdownAstConverter.convertToJson(
            """
            Plain paragraph text.

            Hello **bold**, *italic*, `code`, and [link](https://veldekar.com).
            """.trimIndent()
        )
        val blocks = json.parseToJsonElement(encoded).jsonArray
        assertEquals(2, blocks.size)
        assertEquals("Plain paragraph text.", blocks[0].jsonPrimitive.content)

        val second = blocks[1].jsonArray
        assertEquals("p", second[0].jsonPrimitive.content)
        val inlines = second[1].jsonArray
        assertEquals("Hello ", inlines[0].jsonPrimitive.content)
        assertEquals("b", inlines[1].jsonArray[0].jsonPrimitive.content)
        assertEquals("em", inlines[3].jsonArray[0].jsonPrimitive.content)
        assertEquals("code", inlines[5].jsonArray[0].jsonPrimitive.content)
        assertEquals("a", inlines[7].jsonArray[0].jsonPrimitive.content)
        assertEquals("https://veldekar.com", inlines[7].jsonArray[1].jsonPrimitive.content)
    }

    @Test
    fun `encodes headings with slug ids and fenced code blocks`() {
        val encoded = MarkdownAstConverter.convertToJson(
            """
            ## Animated Object Statistics

            ```
            🗡️ Sword
            ```
            """.trimIndent()
        )
        val blocks = json.parseToJsonElement(encoded).jsonArray
        assertEquals(2, blocks.size)

        val heading = blocks[0].jsonArray
        assertEquals("h", heading[0].jsonPrimitive.content)
        assertEquals("2", heading[1].jsonPrimitive.content)
        assertEquals("animated-object-statistics", heading[2].jsonPrimitive.content)

        val code = blocks[1].jsonArray
        assertEquals("code", code[0].jsonPrimitive.content)
        assertTrue(code[1].jsonPrimitive.content.contains("Sword"))
    }

    @Test
    fun `encodes tight, loose, nested, and ordered lists`() {
        val encoded = MarkdownAstConverter.convertToJson(
            """
            - Plain item
            - **Bold** item
            - Parent
              - Nested child

            3. Third

            4. Fourth loose
            """.trimIndent()
        )
        val blocks = json.parseToJsonElement(encoded).jsonArray
        assertEquals(2, blocks.size)

        val ul = blocks[0].jsonArray
        assertEquals("ul", ul[0].jsonPrimitive.content)
        val ulItems = ul[1].jsonArray
        assertEquals("Plain item", ulItems[0].jsonPrimitive.content)
        assertEquals("i", ulItems[1].jsonArray[0].jsonPrimitive.content)
        assertEquals("b", ulItems[2].jsonArray[0].jsonPrimitive.content)
        assertEquals("ig", ulItems[2].jsonArray[1].jsonArray[0].jsonArray[0].jsonPrimitive.content)
        assertEquals("ul", ulItems[2].jsonArray[1].jsonArray[1].jsonArray[0].jsonPrimitive.content)

        val ol = blocks[1].jsonArray
        assertEquals("ol", ol[0].jsonPrimitive.content)
        assertEquals("3", ol[1].jsonPrimitive.content)
    }

    @Test
    fun `encodes tables with column alignments and inline links`() {
        val encoded = MarkdownAstConverter.convertToJson(
            """
            | Source | Item | Who |
            | :--- | :---: | ---: |
            | Tressa | [Holy Avenger](https://example.com) Long Sword | Annette |
            """.trimIndent()
        )
        val blocks = json.parseToJsonElement(encoded).jsonArray
        val table = blocks[0].jsonArray
        assertEquals("table", table[0].jsonPrimitive.content)
        val alignments = table[1].jsonArray.map { elem -> elem.jsonPrimitive.content }
        assertEquals(listOf("left", "center", "right"), alignments)
        val headers = table[2].jsonArray.map { elem -> elem.jsonPrimitive.content }
        assertEquals(listOf("Source", "Item", "Who"), headers)
        val row0 = table[3].jsonArray[0].jsonArray
        assertEquals("Tressa", row0[0].jsonPrimitive.content)
        assertEquals("a", row0[1].jsonArray[0].jsonArray[0].jsonPrimitive.content)
        assertEquals("Annette", row0[2].jsonPrimitive.content)
    }

    @Test
    fun `encodes blockquotes, NOTE, QUOTE, and custom DND callouts`() {
        val encoded = MarkdownAstConverter.convertToJson(
            """
            > Plain quote

            > [!NOTE]
            > A note body.

            > [!QUOTE]
            > Spoken words.

            > [!DND "D&D Mechanics: Troll Regeneration"]
            > **One-Tap Model**: Fire stops regen.
            """.trimIndent()
        )
        val blocks = json.parseToJsonElement(encoded).jsonArray
        assertEquals(4, blocks.size)

        assertEquals("bq", blocks[0].jsonArray[0].jsonPrimitive.content)

        val note = blocks[1].jsonArray
        assertEquals("callout", note[0].jsonPrimitive.content)
        assertEquals("NOTE", note[1].jsonPrimitive.content)
        assertEquals("A note body.", note[3].jsonArray[0].jsonPrimitive.content)

        val quote = blocks[2].jsonArray
        assertEquals("callout", quote[0].jsonPrimitive.content)
        assertEquals("QUOTE", quote[1].jsonPrimitive.content)

        val dnd = blocks[3].jsonArray
        assertEquals("callout", dnd[0].jsonPrimitive.content)
        assertEquals("DND", dnd[1].jsonPrimitive.content)
        assertEquals("D&D Mechanics: Troll Regeneration", dnd[2].jsonPrimitive.content)
        assertEquals("p", dnd[3].jsonArray[0].jsonArray[0].jsonPrimitive.content)
    }
}
