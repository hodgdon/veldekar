package com.veldekar.model

data class HistorySection(
    val id: String,
    val title: String,
    val description: String,
)

data class GodRow(
    val alignment: String,
    val name: String,
    val title: String,
)

data class GuildHqSegment(
    val text: String,
    val mapHref: String? = null,
)

data class GuildRow(
    val name: String,
    val headquarters: List<GuildHqSegment>,
    val specialty: String? = null,
)

data class GuildSection(
    val id: String,
    val heading: String,
    val specialtyHeader: String? = null,
    val guilds: List<GuildRow>,
)
