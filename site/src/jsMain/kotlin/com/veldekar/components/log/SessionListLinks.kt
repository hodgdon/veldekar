package com.veldekar.components.log

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import com.varabyte.kobweb.compose.dom.refScope
import com.varabyte.kobweb.compose.foundation.layout.Column
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.toAttrs
import com.varabyte.kobweb.core.AppGlobals
import com.varabyte.kobweb.core.isExporting
import com.varabyte.kobweb.silk.style.toModifier
import com.veldekar.components.widgets.ImageContextMenu
import com.veldekar.components.widgets.ImageContextMenuState
import com.veldekar.components.widgets.ImageContextMenuTrigger
import com.veldekar.components.widgets.ImageMenuItem
import com.veldekar.data.LogData
import com.veldekar.model.SessionData
import kotlinx.browser.document
import kotlinx.browser.window
import org.jetbrains.compose.web.dom.Div
import org.w3c.dom.Element
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event

private const val INITIAL_HOME_SESSIONS = 20
private const val HOME_SESSIONS_PER_FRAME = 25
private const val EAGER_IMAGE_COUNT = 3
private const val ORDER_INDEX_ATTR = "data-order-index"

@Immutable
private class StableSessionList(val items: List<SessionData>)

private fun shouldRenderAllImmediately(): Boolean =
    AppGlobals.isExporting || window.location.hash.isNotEmpty()

private fun buildSessionImageMenuItems(session: SessionData): List<ImageMenuItem> = buildList {
    val fullImageUrl = session.ogImage.orEmpty()
    if (fullImageUrl.isNotEmpty()) {
        add(ImageMenuItem(label = "Full Sized Image", url = fullImageUrl))
    }
    session.additionalImages.forEach { additional ->
        add(ImageMenuItem(label = additional.label, url = additional.url))
    }
}

private fun syncColumnDomOrder(container: HTMLElement, reverseChronological: Boolean) {
    val children = container.children
    val count = children.length
    if (count <= 1) return

    val firstIndex = children.item(0)?.getAttribute(ORDER_INDEX_ATTR)?.toIntOrNull() ?: return
    val secondIndex = children.item(1)?.getAttribute(ORDER_INDEX_ATTR)?.toIntOrNull() ?: return
    val isCurrentlyNewestFirst = firstIndex < secondIndex
    if (isCurrentlyNewestFirst == reverseChronological) return

    val ordered = ArrayList<Element>(count)
    for (i in 0 until count) {
        children.item(i)?.let { child -> ordered.add(child) }
    }
    if (reverseChronological) {
        ordered.sortBy { element -> element.getAttribute(ORDER_INDEX_ATTR)?.toIntOrNull() ?: 0 }
    } else {
        ordered.sortByDescending { element -> element.getAttribute(ORDER_INDEX_ATTR)?.toIntOrNull() ?: 0 }
    }
    ordered.forEach { element ->
        container.appendChild(element)
    }
}

/**
 * SessionListLinks renders a list of links to each session page.
 *
 * @param reverseChronological If true, sessions are sorted newest first (default).
 *                              If false, sessions are sorted oldest first.
 */
@Composable
fun SessionListLinks(reverseChronological: Boolean = true) {
    val chronologicalSessions = LogData.sessions
    val newestFirstSessions = remember(chronologicalSessions) { StableSessionList(chronologicalSessions.reversed()) }
    val totalSessions = newestFirstSessions.items.size
    var contextMenuState by remember { mutableStateOf<ImageContextMenuState?>(null) }

    var renderedCount by remember(totalSessions) {
        mutableStateOf(
            if (shouldRenderAllImmediately()) totalSessions else minOf(totalSessions, INITIAL_HOME_SESSIONS)
        )
    }
    if (!reverseChronological && renderedCount < totalSessions) {
        renderedCount = totalSessions
    }

    var pendingAnchorScroll by remember {
        mutableStateOf(window.location.hash.removePrefix("#").takeIf { anchor -> anchor.isNotEmpty() })
    }
    var columnElement by remember { mutableStateOf<HTMLElement?>(null) }

    LaunchedEffect(totalSessions) {
        while (renderedCount < totalSessions) {
            withFrameNanos { }
            renderedCount = minOf(totalSessions, renderedCount + HOME_SESSIONS_PER_FRAME)
        }
    }

    DisposableEffect(totalSessions) {
        val onHashChange: (Event) -> Unit = { _ ->
            val anchor = window.location.hash.removePrefix("#")
            if (anchor.isNotEmpty()) {
                if (renderedCount < totalSessions) {
                    renderedCount = totalSessions
                }
                pendingAnchorScroll = anchor
            }
        }
        window.addEventListener("hashchange", onHashChange)
        onDispose {
            window.removeEventListener("hashchange", onHashChange)
        }
    }

    LaunchedEffect(pendingAnchorScroll, renderedCount) {
        val anchor = pendingAnchorScroll ?: return@LaunchedEffect
        if (renderedCount >= totalSessions) {
            withFrameNanos { }
            document.getElementById(anchor)?.scrollIntoView()
            pendingAnchorScroll = null
        }
    }

    val visibleCount = if (reverseChronological) minOf(renderedCount, totalSessions) else totalSessions

    DisposableEffect(columnElement, reverseChronological, visibleCount) {
        columnElement?.let { container ->
            syncColumnDomOrder(container, reverseChronological)
        }
        onDispose {}
    }

    val onColumnElement = remember {
        { element: HTMLElement -> columnElement = element }
    }
    val handleOpenContextMenu = remember {
        { x: Double, y: Double, trigger: ImageContextMenuTrigger, items: List<ImageMenuItem> ->
            contextMenuState = ImageContextMenuState(x, y, items, trigger)
        }
    }

    CanonicalSessionColumn(
        sessions = newestFirstSessions,
        visibleCount = visibleCount,
        onColumnElement = onColumnElement,
        onOpenContextMenu = handleOpenContextMenu,
    )

    contextMenuState?.let { menuState ->
        ImageContextMenu(
            state = menuState,
            onClose = { contextMenuState = null },
        )
    }
}

@Composable
private fun CanonicalSessionColumn(
    sessions: StableSessionList,
    visibleCount: Int,
    onColumnElement: (HTMLElement) -> Unit,
    onOpenContextMenu: (Double, Double, ImageContextMenuTrigger, List<ImageMenuItem>) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        ref = refScope {
            ref { element ->
                onColumnElement(element)
            }
        },
    ) {
        for (index in 0 until visibleCount) {
            val session = sessions.items[index]
            SessionListRow(
                session = session,
                orderIndex = index,
                eagerImage = index < EAGER_IMAGE_COUNT,
                highPriorityImage = index == 0,
                onOpenContextMenu = onOpenContextMenu,
            )
        }
    }
}

@Composable
private fun SessionListRow(
    session: SessionData,
    orderIndex: Int,
    eagerImage: Boolean,
    highPriorityImage: Boolean,
    onOpenContextMenu: (Double, Double, ImageContextMenuTrigger, List<ImageMenuItem>) -> Unit,
) {
    Div(
        SessionListRowStyle.toModifier().toAttrs {
            attr(ORDER_INDEX_ATTR, orderIndex.toString())
        }
    ) {
        if (!session.hasCardContent) {
            SimpleSessionListItem(session.path, session.date, session.veldekarDates)
        } else {
            val imageLinks = remember(session) { buildSessionImageMenuItems(session) }
            val onImageContextMenu = remember(imageLinks, onOpenContextMenu) {
                if (imageLinks.isNotEmpty()) {
                    { x: Double, y: Double, trigger: ImageContextMenuTrigger ->
                        onOpenContextMenu(x, y, trigger, imageLinks)
                    }
                } else {
                    null
                }
            }
            SessionListItem(
                path = session.path,
                title = session.title,
                description = session.cardDescription,
                imageUrl = session.cardImageUrl,
                imageWidth = session.cardImageWidth,
                imageHeight = session.cardImageHeight,
                date = session.date,
                veldekarDates = session.veldekarDates,
                isAiText = session.isAiText,
                isAiImage = session.isAiImage,
                aiHint = session.aiHint,
                eagerImage = eagerImage,
                highPriorityImage = highPriorityImage,
                onImageContextMenu = onImageContextMenu,
            )
        }
    }
}
