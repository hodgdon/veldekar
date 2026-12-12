package com.veldekar.pages

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import com.varabyte.kobweb.compose.ui.Modifier
import com.varabyte.kobweb.compose.ui.modifiers.fillMaxWidth
import com.varabyte.kobweb.compose.ui.styleModifier
import com.varabyte.kobweb.core.AppGlobals
import com.varabyte.kobweb.core.Page
import com.varabyte.kobweb.core.PageContext
import com.varabyte.kobweb.core.isExporting
import com.varabyte.kobweb.silk.style.CssStyle
import com.varabyte.kobweb.silk.style.base
import com.varabyte.kobweb.silk.style.toAttrs
import com.veldekar.components.layouts.AllSessionsContent
import com.veldekar.components.layouts.PageLayout
import com.veldekar.components.layouts.PageLayoutData
import com.veldekar.components.log.SessionBodyContent
import com.veldekar.data.LogData
import com.veldekar.model.SessionData
import kotlinx.browser.document
import kotlinx.browser.window
import org.jetbrains.compose.web.dom.Div
import org.jetbrains.compose.web.dom.Hr
import org.w3c.dom.events.Event

private const val INITIAL_CHRONICLE_SESSIONS = 12
private const val CHRONICLE_SESSIONS_PER_FRAME = 16

val ChronicleSessionStyle = CssStyle.base {
    Modifier
        .fillMaxWidth()
        .styleModifier {
            property("content-visibility", "auto")
            property("contain-intrinsic-size", "auto 600px")
        }
}

private fun shouldRenderAllChronicleImmediately(): Boolean =
    AppGlobals.isExporting || window.location.hash.isNotEmpty()

@Page
@Composable
fun Log(ctx: PageContext) {
    val pageData = remember {
        PageLayoutData(
            title = "Full Chronicle",
            ogTitle = "Veldekar - Full Chronicle",
            ogDescription = "Complete chronological log of all D&D campaign sessions in the world of Veldekar.",
            ogImage = "ai/log-preview.webp",
            ogImageWidth = 1200,
            ogImageHeight = 630,
            ogImageAlt = "A campaign chronicle book open on a tavern table with Tuesday Sunblossom counting coins",
        )
    }
    PageLayout(ctx, pageData) {
        AllSessionsContent("Full Chronicle") {
            ChronicleSessionList()
        }
    }
}

@Composable
private fun ChronicleSessionList() {
    val sessions = LogData.sessions
    val totalSessions = sessions.size
    var renderedCount by remember(totalSessions) {
        mutableStateOf(
            if (shouldRenderAllChronicleImmediately()) totalSessions else minOf(totalSessions, INITIAL_CHRONICLE_SESSIONS)
        )
    }
    var pendingAnchorScroll by remember {
        mutableStateOf(window.location.hash.removePrefix("#").takeIf { anchor -> anchor.isNotEmpty() })
    }

    LaunchedEffect(totalSessions) {
        while (renderedCount < totalSessions) {
            withFrameNanos { }
            renderedCount = minOf(totalSessions, renderedCount + CHRONICLE_SESSIONS_PER_FRAME)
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
            window.requestAnimationFrame {
                document.getElementById(anchor)?.scrollIntoView()
            }
            pendingAnchorScroll = null
        }
    }

    for (index in 0 until minOf(renderedCount, totalSessions)) {
        val session = sessions[index]
        key(session.path) {
            ChronicleSessionSection(
                session = session,
                showDivider = index < totalSessions - 1,
            )
        }
    }
}

@Composable
private fun ChronicleSessionSection(session: SessionData, showDivider: Boolean) {
    Div(ChronicleSessionStyle.toAttrs()) {
        SessionBodyContent(session = session, includeDate = true)
        if (showDivider) {
            Hr()
        }
    }
}
