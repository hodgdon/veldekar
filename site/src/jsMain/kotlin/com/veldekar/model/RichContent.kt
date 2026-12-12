package com.veldekar.model

import androidx.compose.runtime.Immutable

@Immutable
sealed interface RichBlock {
    data class Paragraph(val inlines: List<RichInline>) : RichBlock
    data class InlineGroup(val inlines: List<RichInline>) : RichBlock
    data class Heading(val level: Int, val id: String, val inlines: List<RichInline>) : RichBlock
    data class BulletList(val items: List<RichListItem>) : RichBlock
    data class OrderedList(val start: Int, val items: List<RichListItem>) : RichBlock
    data class Blockquote(val blocks: List<RichBlock>) : RichBlock
    data class Callout(val typeId: String, val label: String?, val blocks: List<RichBlock>) : RichBlock
    data class CodeBlock(val code: String) : RichBlock
    data class Table(
        val alignments: List<String>,
        val headers: List<List<RichInline>>,
        val rows: List<List<List<RichInline>>>,
    ) : RichBlock
    data object HorizontalRule : RichBlock
}

@Immutable
sealed interface RichListItem {
    data class Inlines(val inlines: List<RichInline>) : RichListItem
    data class Blocks(val blocks: List<RichBlock>) : RichListItem
}

@Immutable
sealed interface RichInline {
    data class Text(val value: String) : RichInline
    data class Bold(val children: List<RichInline>) : RichInline
    data class Emphasis(val children: List<RichInline>) : RichInline
    data class Code(val value: String) : RichInline
    data class Link(val href: String, val children: List<RichInline>) : RichInline
    data object LineBreak : RichInline
    data class Image(val src: String, val alt: String) : RichInline
}

@Suppress("UnsafeCast")
object RichContentDecoder {
    fun decodeBlocks(json: String): List<RichBlock> {
        val raw = JSON.parse<Array<dynamic>>(json)
        return decodeBlockList(raw)
    }

    private fun decodeBlockList(arr: Array<dynamic>): List<RichBlock> =
        List(arr.size) { index -> decodeBlock(arr[index]) }

    private fun decodeBlock(raw: dynamic): RichBlock {
        if (raw is String) {
            return RichBlock.Paragraph(listOf(RichInline.Text(raw)))
        }
        val arr = raw as Array<dynamic>
        return when (arr[0] as String) {
            "p" -> RichBlock.Paragraph(decodeInlines(arr[1]))
            "ig" -> RichBlock.InlineGroup(decodeInlines(arr[1]))
            "h" -> RichBlock.Heading(
                level = (arr[1] as Number).toInt(),
                id = arr[2] as String,
                inlines = decodeInlines(arr[3]),
            )
            "ul" -> RichBlock.BulletList(decodeListItems(arr[1] as Array<dynamic>))
            "ol" -> RichBlock.OrderedList(
                start = (arr[1] as Number).toInt(),
                items = decodeListItems(arr[2] as Array<dynamic>),
            )
            "bq" -> RichBlock.Blockquote(decodeBlockList(arr[1] as Array<dynamic>))
            "callout" -> RichBlock.Callout(
                typeId = arr[1] as String,
                label = arr[2] as String?,
                blocks = decodeBlockList(arr[3] as Array<dynamic>),
            )
            "code" -> RichBlock.CodeBlock(arr[1] as String)
            "table" -> decodeTable(arr)
            "hr" -> RichBlock.HorizontalRule
            else -> error("Unknown RichBlock tag: ${arr[0]}")
        }
    }

    private fun decodeListItems(arr: Array<dynamic>): List<RichListItem> =
        List(arr.size) { index ->
            val raw = arr[index]
            if (raw is String) {
                RichListItem.Inlines(listOf(RichInline.Text(raw)))
            } else {
                val itemArr = raw as Array<dynamic>
                when (itemArr[0] as String) {
                    "i" -> RichListItem.Inlines(decodeInlines(itemArr[1]))
                    "b" -> RichListItem.Blocks(decodeBlockList(itemArr[1] as Array<dynamic>))
                    else -> error("Unknown RichListItem tag: ${itemArr[0]}")
                }
            }
        }

    private fun decodeTable(arr: Array<dynamic>): RichBlock.Table {
        val rawAlignments = arr[1] as Array<dynamic>
        val alignments = List(rawAlignments.size) { index -> rawAlignments[index] as String }
        val rawHeaders = arr[2] as Array<dynamic>
        val headers = List(rawHeaders.size) { index -> decodeInlines(rawHeaders[index]) }
        val rawRows = arr[3] as Array<dynamic>
        val rows = List(rawRows.size) { rowIndex ->
            val rawRow = rawRows[rowIndex] as Array<dynamic>
            List(rawRow.size) { cellIndex -> decodeInlines(rawRow[cellIndex]) }
        }
        return RichBlock.Table(alignments = alignments, headers = headers, rows = rows)
    }

    private fun decodeInlines(raw: dynamic): List<RichInline> {
        if (raw is String) {
            val text = raw as String
            return if (text.isEmpty()) emptyList() else listOf(RichInline.Text(text))
        }
        val arr = raw as Array<dynamic>
        return List(arr.size) { index -> decodeInline(arr[index]) }
    }

    private fun decodeInline(raw: dynamic): RichInline {
        if (raw is String) {
            return RichInline.Text(raw)
        }
        val arr = raw as Array<dynamic>
        return when (arr[0] as String) {
            "b" -> RichInline.Bold(decodeInlines(arr[1]))
            "em" -> RichInline.Emphasis(decodeInlines(arr[1]))
            "code" -> RichInline.Code(arr[1] as String)
            "a" -> RichInline.Link(href = arr[1] as String, children = decodeInlines(arr[2]))
            "br" -> RichInline.LineBreak
            "img" -> RichInline.Image(src = arr[1] as String, alt = arr[2] as String)
            else -> error("Unknown RichInline tag: ${arr[0]}")
        }
    }
}
