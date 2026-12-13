package com.veldekar.components.layouts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.varabyte.kobweb.compose.css.FontWeight
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.fontSize
import com.varabyte.kobweb.compose.ui.modifiers.fontWeight
import com.varabyte.kobweb.compose.ui.modifiers.lineHeight
import com.varabyte.kobweb.compose.ui.modifiers.margin
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.core.PageContext
import com.veldekar.components.widgets.LocalizedSessionDate
import com.veldekar.model.SessionData
import org.jetbrains.compose.web.css.em
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.dom.H1

private const val SESSION_OG_IMAGE_WIDTH = 1200
private const val SESSION_OG_IMAGE_HEIGHT = 630

/**
 * A specialized layout for session log pages that wraps [PageLayout] and [LogPageContent].
 * This reduces boilerplate in generated session files.
 */
@Composable
fun SessionPageLayout(
    ctx: PageContext,
    session: SessionData,
    content: @Composable () -> Unit
) {
    val data = remember(session) {
        PageLayoutData(
            title = session.title,
            date = session.date,
            ogTitle = session.title,
            ogDescription = session.description,
            ogImage = session.ogImage,
            ogImageWidth = SESSION_OG_IMAGE_WIDTH,
            ogImageHeight = SESSION_OG_IMAGE_HEIGHT,
            ogImageAlt = session.ogImageAlt,
            aiHint = session.aiHint,
        )
    }

    PageLayout(ctx, data) {
        LogPageContent {
            H1(
                Modifier
                    .margin(0.px)
                    .fontSize(1.em)
                    .fontWeight(FontWeight.Normal)
                    .lineHeight(1.5)
                    .toAttrs()
            ) {
                LocalizedSessionDate(session.date)
            }
            content()
        }
    }
}
