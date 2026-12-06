package com.veldekar.buildlogic.log

import kotlinx.serialization.Serializable

@Serializable
data class JsonImage(
    val image: String,
    val description: String? = null,
    val ocrText: String? = null,
    val invertForDarkMode: Boolean = false,
    val altImages: List<String> = emptyList()
)
