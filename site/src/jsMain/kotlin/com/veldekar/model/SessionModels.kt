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
    val dayIndex: Int,
    val cardImageSrc: String? = null,
    val cardImageSize: ImageSize = ImageSize.Unspecified,
) {
    val anchorId: String get() = dateLabel.lowercase().replace(' ', '-')
}

@Immutable
data class SessionMediaData(
    val image: String? = null,
    val linkImage: String? = null,
    val size: ImageSize = ImageSize.Unspecified,
    val description: String? = null,
    val invertForDarkMode: Boolean = false,
    val ocrText: String? = null,
    val video: String? = null,
)

@Immutable
data class SessionData(
    val date: LocalDate,
    val title: String,
    val description: String,
    val ogImage: String,
    val days: List<SessionDayData> = emptyList(),
    val isAiImage: Boolean = false,
    val isAiText: Boolean = false,
    val aiHint: String? = null,
    val customOgImageAlt: String? = null,
    val media: List<SessionMediaData> = emptyList(),
    val additionalImages: List<SessionImageLink> = emptyList(),
    val ogImageSize: ImageSize = ImageSize.StandardOg,
    val cardImageSize: ImageSize = ImageSize.StandardCard,
) {
    val path: String get() = "/$date"
    val cardImage: String
        get() {
            val dotIndex = ogImage.lastIndexOf('.')
            return if (dotIndex != -1) {
                "${ogImage.substring(0, dotIndex)}-small${ogImage.substring(dotIndex)}"
            } else {
                "$ogImage-small"
            }
        }
    val ogImageAlt: String
        get() = customOgImageAlt ?: "Illustration for Veldekar session: $title"
    val veldekarDates: List<String> = days.map { day -> day.anchorId }.distinct()
}
