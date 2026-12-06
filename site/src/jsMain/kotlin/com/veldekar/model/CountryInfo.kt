package com.veldekar.model

data class CountryNote(
    val label: String,
    val value: String,
)

data class CountryInfo(
    val id: String,
    val name: String,
    val flagPath: String,
    val flagWidth: Int,
    val flagHeight: Int,
    val capital: String? = null,
    val notableCities: List<String> = emptyList(),
    val notes: List<CountryNote> = emptyList(),
)
