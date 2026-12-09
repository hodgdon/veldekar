package com.veldekar.components.log

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.varabyte.kobweb.compose.foundation.layout.Column
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.silk.components.layout.HorizontalDivider
import com.veldekar.components.widgets.ImageContextMenu
import com.veldekar.components.widgets.ImageContextMenuState
import com.veldekar.components.widgets.ImageContextMenuTrigger
import com.veldekar.components.widgets.ImageMenuItem

/**
 * SessionListLinks renders a list of links to each session page.
 *
 * @param reverseChronological If true, sessions are sorted newest first (default).
 *                              If false, sessions are sorted oldest first.
 */
@Composable
fun SessionListLinks(reverseChronological: Boolean = true) {
    val orderedSessions = if (reverseChronological) {
        sessions.reversed()
    } else {
        sessions
    }
    var contextMenuState by remember { mutableStateOf<ImageContextMenuState?>(null) }

    Column(Modifier.fillMaxWidth()) {
        orderedSessions.forEachIndexed { index, session ->
            when (session) {
                is SessionListData.Simple -> {
                    SimpleSessionListItem(session.path, session.date, session.veldekarDates)
                }
                is SessionListData.Full -> {
                    val imageLinks = buildList {
                        if (session.fullImageUrl.isNotEmpty()) {
                            add(ImageMenuItem(label = "Full Sized Image", url = session.fullImageUrl))
                        }
                        session.additionalImages.forEach { additional ->
                            add(ImageMenuItem(label = additional.label, url = additional.url))
                        }
                    }
                    SessionListItem(
                        path = session.path,
                        title = session.title,
                        description = session.description,
                        imageUrl = session.imageUrl,
                        imageWidth = session.imageWidth,
                        imageHeight = session.imageHeight,
                        date = session.date,
                        veldekarDates = session.veldekarDates,
                        isAiText = session.isAiText,
                        isAiImage = session.isAiImage,
                        aiHint = session.aiHint,
                        eagerImage = index < 3,
                        highPriorityImage = index == 0,
                        onImageContextMenu = if (imageLinks.isNotEmpty()) {
                            { x, y, trigger -> contextMenuState = ImageContextMenuState(x, y, imageLinks, trigger) }
                        } else {
                            null
                        },
                    )
                }
            }
            if (index < orderedSessions.size - 1) {
                HorizontalDivider()
            }
        }
    }

    contextMenuState?.let { menuState ->
        ImageContextMenu(
            state = menuState,
            onClose = { contextMenuState = null },
        )
    }
}
