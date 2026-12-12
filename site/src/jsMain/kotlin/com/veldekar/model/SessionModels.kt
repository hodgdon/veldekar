package com.veldekar.model

import androidx.compose.runtime.Immutable
import kotlinx.datetime.LocalDate

/**
 * Represents a labeled image URL surfaced in the session image context menu.
 */
@Immutable
data class SessionImageLink(
    val label: String,
    val url: String,
)

@Immutable
data class SessionDayData(
    val dateLabel: String,
    val anchorId: String,
    val dayIndex: Int,
    val cardImageSrc: String? = null,
    val cardImageWidth: Int? = null,
    val cardImageHeight: Int? = null,
)

@Immutable
data class SessionMediaData(
    val image: String? = null,
    val linkImage: String? = null,
    val video: String? = null,
    val invertForDarkMode: Boolean = false,
    val ocrText: String? = null,
    val description: String? = null,
    val width: Int? = null,
    val height: Int? = null,
)

@Immutable
data class SessionData(
    val date: LocalDate,
    val title: String = "",
    val ogDescription: String? = null,
    val cardDescription: String = ogDescription.orEmpty(),
    val ogImage: String? = null,
    val ogImageWidth: Int? = null,
    val ogImageHeight: Int? = null,
    val customOgImageAlt: String? = null,
    val cardImageUrl: String = "",
    val cardImageWidth: Int? = null,
    val cardImageHeight: Int? = null,
    val additionalImages: List<SessionImageLink> = emptyList(),
    val isAiText: Boolean = false,
    val isAiImage: Boolean = false,
    val aiHint: String? = null,
    val days: List<SessionDayData> = emptyList(),
    val media: List<SessionMediaData> = emptyList(),
) {
    val path: String get() = "/$date"
    val displayTitle: String get() = title.ifEmpty { date.toString() }
    val hasCardContent: Boolean get() = title.isNotEmpty() || cardDescription.isNotEmpty()
    val ogImageAlt: String?
        get() = if (ogImage == null) {
            null
        } else {
            customOgImageAlt ?: "Illustration for Veldekar session: $displayTitle"
        }
    val veldekarDates: List<String> = days.map { day -> day.anchorId }.distinct()
}
