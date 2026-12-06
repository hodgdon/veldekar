package com.veldekar.buildlogic.log

import com.veldekar.buildlogic.calendar.VeldekarDate
import kotlinx.serialization.Serializable

@Serializable
data class JsonBookmarkCategory(
    val icon: String,
    val title: String,
    val items: List<JsonBookmarkItem>
)

@Serializable
data class JsonBookmarkItem(
    val icon: String? = null,
    val title: String,
    @Serializable(with = VeldekarDateSerializer::class) val start: VeldekarDate,
    @Serializable(with = VeldekarDateSerializer::class) val end: VeldekarDate? = null
)
