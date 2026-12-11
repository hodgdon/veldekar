package com.veldekar.components.widgets

import androidx.compose.runtime.Composable
import com.varabyte.kobweb.compose.dom.GenericTag
import com.varabyte.kobweb.silk.components.display.Callout
import com.varabyte.kobweb.silk.components.display.CalloutDefaults
import com.varabyte.kobweb.silk.components.display.CalloutType
import com.varabyte.kobweb.silk.components.navigation.Link
import com.veldekar.model.RichBlock
import com.veldekar.model.RichInline
import com.veldekar.model.RichListItem
import org.jetbrains.compose.web.dom.B
import org.jetbrains.compose.web.dom.Br
import org.jetbrains.compose.web.dom.Code
import org.jetbrains.compose.web.dom.Em
import org.jetbrains.compose.web.dom.H1
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.H3
import org.jetbrains.compose.web.dom.H4
import org.jetbrains.compose.web.dom.H5
import org.jetbrains.compose.web.dom.H6
import org.jetbrains.compose.web.dom.Hr
import org.jetbrains.compose.web.dom.Li
import org.jetbrains.compose.web.dom.Ol
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Pre
import org.jetbrains.compose.web.dom.Table
import org.jetbrains.compose.web.dom.Tbody
import org.jetbrains.compose.web.dom.Td
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Th
import org.jetbrains.compose.web.dom.Thead
import org.jetbrains.compose.web.dom.Tr
import org.jetbrains.compose.web.dom.Ul

@Composable
fun RichBlocks(blocks: List<RichBlock>) {
    blocks.forEach { block ->
        when (block) {
            is RichBlock.Paragraph -> P { RichInlines(block.inlines) }
            is RichBlock.InlineGroup -> RichInlines(block.inlines)
            is RichBlock.Heading -> RichHeading(block)
            is RichBlock.BulletList -> Ul {
                block.items.forEach { item -> RichListItemView(item) }
            }
            is RichBlock.OrderedList -> Ol(
                attrs = if (block.start != 1) {
                    { attr("start", block.start.toString()) }
                } else {
                    null
                }
            ) {
                block.items.forEach { item -> RichListItemView(item) }
            }
            is RichBlock.Blockquote -> GenericTag("blockquote") {
                RichBlocks(block.blocks)
            }
            is RichBlock.Callout -> Callout(
                type = resolveCalloutType(block.typeId),
                label = block.label,
                variant = CalloutDefaults.Variant,
            ) {
                RichBlocks(block.blocks)
            }
            is RichBlock.CodeBlock -> Pre {
                Code { Text(block.code) }
            }
            is RichBlock.Table -> RichTable(block)
            RichBlock.HorizontalRule -> Hr()
        }
    }
}

@Composable
private fun RichHeading(heading: RichBlock.Heading) {
    val headingAttrs: org.jetbrains.compose.web.attributes.AttrsScope<org.w3c.dom.HTMLHeadingElement>.() -> Unit = {
        if (heading.id.isNotEmpty()) id(heading.id)
    }
    when (heading.level) {
        1 -> H1(attrs = headingAttrs) { RichInlines(heading.inlines) }
        2 -> H2(attrs = headingAttrs) { RichInlines(heading.inlines) }
        3 -> H3(attrs = headingAttrs) { RichInlines(heading.inlines) }
        4 -> H4(attrs = headingAttrs) { RichInlines(heading.inlines) }
        5 -> H5(attrs = headingAttrs) { RichInlines(heading.inlines) }
        else -> H6(attrs = headingAttrs) { RichInlines(heading.inlines) }
    }
}

@Composable
private fun RichListItemView(item: RichListItem) {
    Li {
        when (item) {
            is RichListItem.Inlines -> RichInlines(item.inlines)
            is RichListItem.Blocks -> RichBlocks(item.blocks)
        }
    }
}

@Composable
private fun RichTable(table: RichBlock.Table) {
    Table {
        if (table.headers.isNotEmpty()) {
            Thead {
                Tr {
                    table.headers.forEachIndexed { colIndex, cellInlines ->
                        val align = table.alignments.getOrNull(colIndex).orEmpty()
                        Th(
                            attrs = if (align.isNotEmpty()) {
                                { style { property("text-align", align) } }
                            } else {
                                null
                            }
                        ) {
                            RichInlines(cellInlines)
                        }
                    }
                }
            }
        }
        if (table.rows.isNotEmpty()) {
            Tbody {
                table.rows.forEach { rowCells ->
                    Tr {
                        rowCells.forEachIndexed { colIndex, cellInlines ->
                            val align = table.alignments.getOrNull(colIndex).orEmpty()
                            Td(
                                attrs = if (align.isNotEmpty()) {
                                    { style { property("text-align", align) } }
                                } else {
                                    null
                                }
                            ) {
                                RichInlines(cellInlines)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RichInlines(inlines: List<RichInline>) {
    inlines.forEach { inline ->
        when (inline) {
            is RichInline.Text -> Text(inline.value)
            is RichInline.Bold -> B { RichInlines(inline.children) }
            is RichInline.Emphasis -> Em { RichInlines(inline.children) }
            is RichInline.Code -> Code { Text(inline.value) }
            is RichInline.Link -> Link(inline.href) { RichInlines(inline.children) }
            RichInline.LineBreak -> Br()
            is RichInline.Image -> LazyImg(src = inline.src, alt = inline.alt)
        }
    }
}

private fun resolveCalloutType(typeId: String): CalloutType = when (typeId) {
    "DND" -> DndCalloutType
    "CAUTION" -> CalloutType.CAUTION
    "IMPORTANT" -> CalloutType.IMPORTANT
    "NOTE" -> CalloutType.NOTE
    "QUESTION" -> CalloutType.QUESTION
    "QUOTE" -> CalloutType.QUOTE
    "TIP" -> CalloutType.TIP
    "WARNING" -> CalloutType.WARNING
    else -> CalloutType.NOTE
}
