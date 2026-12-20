package com.veldekar.pages

import androidx.compose.runtime.Composable
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.data.add
import com.varabyte.kobweb.core.init.InitRoute
import com.varabyte.kobweb.core.init.InitRouteContext
import com.varabyte.kobweb.core.layout.Layout
import com.veldekar.components.layouts.PageLayoutData
import com.veldekar.data.LoreData
import org.jetbrains.compose.web.dom.H2
import org.jetbrains.compose.web.dom.P
import org.jetbrains.compose.web.dom.Text

@InitRoute
fun initHistoryPage(ctx: InitRouteContext) {
    ctx.data.add(
        PageLayoutData(
            title = "History",
            ogTitle = "Veldekar - Story of the Ages",
            ogDescription = "Explore the history of the First, Second, and Third Ages of Veldekar " +
                "and the sundering of the Shield of Concar.",
            ogImage = "ai/history-preview.webp",
            ogImageWidth = 1200,
            ogImageHeight = 630,
            ogImageAlt = "Mythic mural depicting the history, kingdoms, " +
                "and Sundered Shield of Concar across the Three Ages of Veldekar",
        )
    )
}

@Page
@Layout(".components.layouts.LoreMarkdownLayout")
@Composable
fun HistoryPage() {
    LoreData.historySections.forEach { (val id, val title, val description) ->
        H2(attrs = { id(id) }) {
            Text(title)
        }
        P {
            Text(description)
        }
    }
}
