package com.veldekar.pages

import androidx.compose.runtime.Composable
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.data.add
import com.varabyte.kobweb.core.init.InitRoute
import com.varabyte.kobweb.core.init.InitRouteContext
import com.varabyte.kobweb.core.layout.Layout
import com.veldekar.components.layouts.PageLayoutData
import com.veldekar.data.LoreData
import org.jetbrains.compose.web.dom.Table
import org.jetbrains.compose.web.dom.Tbody
import org.jetbrains.compose.web.dom.Td
import org.jetbrains.compose.web.dom.Text
import org.jetbrains.compose.web.dom.Th
import org.jetbrains.compose.web.dom.Thead
import org.jetbrains.compose.web.dom.Tr

@InitRoute
fun initGodsPage(ctx: InitRouteContext) {
    ctx.data.add(
        PageLayoutData(
            title = "Gods",
            ogTitle = "Veldekar - Pantheon of Gods",
            ogDescription = "Explore the pantheon of deities and alignments worshipped across the world of Veldekar.",
            ogImage = "ai/gods-preview.webp",
            ogImageWidth = 1200,
            ogImageHeight = 630,
            ogImageAlt = "Mythic illustration of the pantheon of Veldekar's gods across good, neutral, and evil alignments",
        )
    )
}

@Page
@Layout(".components.layouts.LoreMarkdownLayout")
@Composable
fun GodsPage() {
    Table {
        Thead {
            Tr {
                Th { Text("Alignment") }
                Th { Text("Name") }
                Th { Text("Title") }
            }
        }
        Tbody {
            LoreData.godRows.forEach { god ->
                Tr {
                    Td { Text(god.alignment) }
                    Td { Text(god.name) }
                    Td { Text(god.title) }
                }
            }
        }
    }
}
