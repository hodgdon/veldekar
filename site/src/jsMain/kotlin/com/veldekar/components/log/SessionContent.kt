package com.veldekar.components.log

import androidx.compose.runtime.Composable
import com.varabyte.kobweb.core.PageContext
import com.veldekar.components.layouts.SessionPageLayout
import com.veldekar.components.widgets.LocalizedSessionDate
import com.veldekar.components.widgets.RichBlocks
import com.veldekar.components.widgets.SessionDayHeader
import com.veldekar.components.widgets.SessionMediaItem
import com.veldekar.data.LogData
import com.veldekar.model.SessionData

@Composable
fun SessionDetailPage(ctx: PageContext, sessionIndex: Int) {
    val session = LogData.sessions[sessionIndex]
    SessionPageLayout(
        ctx = ctx,
        title = session.displayTitle,
        ogTitle = session.displayTitle,
        date = session.date,
        ogDescription = session.ogDescription,
        ogImage = session.ogImage,
        ogImageWidth = session.ogImageWidth,
        ogImageHeight = session.ogImageHeight,
        ogImageAlt = session.ogImageAlt,
        aiHint = session.aiHint,
    ) {
        SessionBodyContent(session = session, includeDate = false)
    }
}

@Composable
fun SessionBodyContent(session: SessionData, includeDate: Boolean = false) {
    if (includeDate) {
        LocalizedSessionDate(session.date)
    }
    session.days.forEach { day ->
        SessionDayHeader(
            dayId = day.anchorId,
            dateString = day.dateLabel,
            cardImageSrc = day.cardImageSrc,
            width = day.cardImageWidth,
            height = day.cardImageHeight,
        )
        RichBlocks(LogData.dayBlocks(day.dayIndex))
    }
    session.media.forEach { media ->
        SessionMediaItem(
            image = media.image,
            linkImage = media.linkImage,
            video = media.video,
            invertForDarkMode = media.invertForDarkMode,
            ocrText = media.ocrText,
            description = media.description,
            width = media.width,
            height = media.height,
        )
    }
}
