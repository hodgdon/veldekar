package com.veldekar.pages

import androidx.compose.runtime.Composable
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.PageContext
import com.veldekar.components.layouts.AllSessionsContent
import com.veldekar.components.layouts.PageLayout
import com.veldekar.components.layouts.PageLayoutData
import com.veldekar.components.log.SessionBodyContent
import com.veldekar.data.LogData
import org.jetbrains.compose.web.dom.Hr

@Page
@Composable
fun Log(ctx: PageContext) {
    val pageData = PageLayoutData(
        title = "Full Chronicle",
        ogTitle = "Veldekar - Full Chronicle",
        ogDescription = "Complete chronological log of all D&D campaign sessions in the world of Veldekar.",
        ogImage = "ai/log-preview.webp",
        ogImageWidth = 1200,
        ogImageHeight = 630,
        ogImageAlt = "A campaign chronicle book open on a tavern table with Tuesday Sunblossom counting coins",
    )
    PageLayout(ctx, pageData) {
        AllSessionsContent("Full Chronicle") {
            val sessions = LogData.sessions
            sessions.forEachIndexed { index, session ->
                SessionBodyContent(session = session, includeDate = true)
                if (index < sessions.size - 1) {
                    Hr()
                }
            }
        }
    }
}
