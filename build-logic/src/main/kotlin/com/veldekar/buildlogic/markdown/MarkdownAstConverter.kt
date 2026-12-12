package com.veldekar.buildlogic.markdown

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import org.commonmark.ext.autolink.AutolinkExtension
import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TableBody
import org.commonmark.ext.gfm.tables.TableCell
import org.commonmark.ext.gfm.tables.TableHead
import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.node.AbstractVisitor
import org.commonmark.node.BlockQuote
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.Image
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text
import org.commonmark.node.ThematicBreak
import org.commonmark.parser.Parser
import org.intellij.lang.annotations.Language
import java.util.Locale

object MarkdownAstConverter {
    private val json = Json
    private val parser: Parser = Parser.builder()
        .extensions(listOf(AutolinkExtension.create(), TablesExtension.create()))
        .build()
    private val calloutRegex = Regex("""\[!([^ ]+)( "(.*)")?( \{(.*)})?]""")
    private val nonSlugRegex = Regex("""[^a-z0-9]+""")
    private val supportedCalloutTypes = setOf(
        "CAUTION",
        "IMPORTANT",
        "NOTE",
        "QUESTION",
        "QUOTE",
        "TIP",
        "WARNING",
        "DND",
    )

    fun convertToJson(@Language("Markdown") markdown: String): String {
        val document = parser.parse(markdown)
        document.accept(
            object : AbstractVisitor() {
                override fun visit(softLineBreak: SoftLineBreak) {
                    val space = Text(" ")
                    softLineBreak.insertBefore(space)
                    softLineBreak.unlink()
                }
            }
        )
        document.accept(
            object : AbstractVisitor() {
                override fun visit(text: Text) {
                    var next = text.next
                    while (next is Text) {
                        val after = next.next
                        text.literal += next.literal
                        next.unlink()
                        next = after
                    }
                }
            }
        )
        return json.encodeToString(JsonArray.serializer(), encodeBlocks(document.firstChild))
    }

    private fun encodeBlocks(firstChild: Node?): JsonArray = buildJsonArray {
        var child = firstChild
        while (child != null) {
            encodeBlock(child)?.let { encoded -> add(encoded) }
            child = child.next
        }
    }

    private fun encodeBlock(node: Node): JsonElement? = when (node) {
        is Paragraph -> encodeParagraph(node, inlineGroupTag = "p")
        is Heading -> buildJsonArray {
            add(JsonPrimitive("h"))
            add(JsonPrimitive(node.level))
            val slug = extractPlainText(node)
                .lowercase(Locale.ROOT)
                .replace(nonSlugRegex, "-")
                .trim('-')
            add(JsonPrimitive(slug))
            add(encodeInlines(node.firstChild))
        }
        is BulletList -> buildJsonArray {
            add(JsonPrimitive("ul"))
            add(encodeListItems(node.firstChild, node.isTight))
        }
        is OrderedList -> buildJsonArray {
            add(JsonPrimitive("ol"))
            add(JsonPrimitive(node.markerStartNumber ?: 1))
            add(encodeListItems(node.firstChild, node.isTight))
        }
        is BlockQuote -> encodeBlockQuote(node)
        is FencedCodeBlock -> buildJsonArray {
            add(JsonPrimitive("code"))
            add(JsonPrimitive(node.literal))
        }
        is IndentedCodeBlock -> buildJsonArray {
            add(JsonPrimitive("code"))
            add(JsonPrimitive(node.literal))
        }
        is TableBlock -> encodeTable(node)
        is ThematicBreak -> buildJsonArray {
            add(JsonPrimitive("hr"))
        }
        else -> null
    }

    private fun encodeParagraph(paragraph: Paragraph, inlineGroupTag: String): JsonElement {
        val first = paragraph.firstChild
        if (first is Text && first.next == null && inlineGroupTag == "p") {
            return JsonPrimitive(first.literal)
        }
        return buildJsonArray {
            add(JsonPrimitive(inlineGroupTag))
            add(encodeInlines(paragraph.firstChild))
        }
    }

    private fun encodeBlockQuote(blockQuote: BlockQuote): JsonElement {
        val firstParagraph = blockQuote.firstChild as? Paragraph
        val firstText = firstParagraph?.firstChild as? Text
        val typeMatch = firstText?.let { text -> calloutRegex.find(text.literal) }
        val typeId = typeMatch?.groupValues?.get(1)
        if (typeMatch != null && typeId != null && typeId in supportedCalloutTypes) {
            val isLabelSet = typeMatch.groupValues[2].isNotBlank()
            val label = typeMatch.groupValues[3].takeIf { isLabelSet }
            val remainder = firstText.literal.substringAfter(typeMatch.value).removePrefix(" ")
            firstText.literal = remainder
            if (remainder.isEmpty()) {
                if (firstText.next == null) {
                    firstParagraph.unlink()
                } else {
                    firstText.unlink()
                }
            }
            return buildJsonArray {
                add(JsonPrimitive("callout"))
                add(JsonPrimitive(typeId))
                add(if (label != null) JsonPrimitive(label) else JsonNull)
                add(encodeBlocks(blockQuote.firstChild))
            }
        }
        return buildJsonArray {
            add(JsonPrimitive("bq"))
            add(encodeBlocks(blockQuote.firstChild))
        }
    }

    private fun encodeListItems(firstChild: Node?, isTight: Boolean): JsonArray = buildJsonArray {
        var child = firstChild
        while (child != null) {
            if (child is ListItem) {
                val itemFirst = child.firstChild
                if (isTight && itemFirst is Paragraph && itemFirst.next == null) {
                    val textChild = itemFirst.firstChild
                    if (textChild is Text && textChild.next == null) {
                        add(JsonPrimitive(textChild.literal))
                    } else {
                        add(
                            buildJsonArray {
                                add(JsonPrimitive("i"))
                                add(encodeInlines(itemFirst.firstChild))
                            }
                        )
                    }
                } else {
                    val blocks = buildJsonArray {
                        var itemChild = child.firstChild
                        while (itemChild != null) {
                            if (isTight && itemChild is Paragraph) {
                                add(encodeParagraph(itemChild, inlineGroupTag = "ig"))
                            } else {
                                encodeBlock(itemChild)?.let { encoded -> add(encoded) }
                            }
                            itemChild = itemChild.next
                        }
                    }
                    add(
                        buildJsonArray {
                            add(JsonPrimitive("b"))
                            add(blocks)
                        }
                    )
                }
            }
            child = child.next
        }
    }

    private fun encodeTable(table: TableBlock): JsonElement {
        val alignments = mutableListOf<String>()
        val headers = mutableListOf<JsonElement>()
        val rows = mutableListOf<JsonArray>()
        var capturedAlignments = false

        var section = table.firstChild
        while (section != null) {
            var rowNode = section.firstChild
            while (rowNode != null) {
                if (rowNode is TableRow) {
                    val rowCells = buildJsonArray {
                        var cellNode = rowNode.firstChild
                        while (cellNode != null) {
                            if (cellNode is TableCell) {
                                if (!capturedAlignments) {
                                    alignments += when (cellNode.alignment) {
                                        TableCell.Alignment.LEFT -> "left"
                                        TableCell.Alignment.CENTER -> "center"
                                        TableCell.Alignment.RIGHT -> "right"
                                        null -> ""
                                    }
                                }
                                val cellValue = encodeTableCell(cellNode)
                                if (section is TableHead) {
                                    headers += cellValue
                                } else {
                                    add(cellValue)
                                }
                            }
                            cellNode = cellNode.next
                        }
                    }
                    capturedAlignments = true
                    if (section is TableBody) {
                        rows += rowCells
                    }
                }
                rowNode = rowNode.next
            }
            section = section.next
        }

        return buildJsonArray {
            add(JsonPrimitive("table"))
            add(buildJsonArray { alignments.forEach { align -> add(JsonPrimitive(align)) } })
            add(buildJsonArray { headers.forEach { cell -> add(cell) } })
            add(buildJsonArray { rows.forEach { row -> add(row) } })
        }
    }

    private fun encodeTableCell(cell: TableCell): JsonElement {
        val first = cell.firstChild
        if (first == null) return JsonPrimitive("")
        if (first is Text && first.next == null) return JsonPrimitive(first.literal)
        return encodeInlines(first)
    }

    private fun encodeInlines(firstChild: Node?): JsonArray = buildJsonArray {
        var child = firstChild
        while (child != null) {
            val encoded: JsonElement = when (child) {
                is Text -> JsonPrimitive(child.literal)
                is StrongEmphasis -> buildJsonArray {
                    add(JsonPrimitive("b"))
                    add(encodeInlines(child.firstChild))
                }
                is Emphasis -> buildJsonArray {
                    add(JsonPrimitive("em"))
                    add(encodeInlines(child.firstChild))
                }
                is Code -> buildJsonArray {
                    add(JsonPrimitive("code"))
                    add(JsonPrimitive(child.literal))
                }
                is Link -> buildJsonArray {
                    add(JsonPrimitive("a"))
                    add(JsonPrimitive(child.destination))
                    add(encodeInlines(child.firstChild))
                }
                is HardLineBreak -> buildJsonArray {
                    add(JsonPrimitive("br"))
                }
                is Image -> buildJsonArray {
                    add(JsonPrimitive("img"))
                    add(JsonPrimitive(child.destination))
                    add(JsonPrimitive(extractPlainText(child)))
                }
                else -> JsonPrimitive(extractPlainText(child))
            }
            add(encoded)
            child = child.next
        }
    }

    private fun extractPlainText(node: Node): String = buildString {
        node.accept(
            object : AbstractVisitor() {
                override fun visit(text: Text) {
                    append(text.literal)
                }

                override fun visit(code: Code) {
                    append(code.literal)
                }

                override fun visit(softLineBreak: SoftLineBreak) {
                    append(' ')
                }
            }
        )
    }
}
