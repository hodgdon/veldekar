package com.veldekar.model

import androidx.compose.runtime.Immutable

enum class SpellComponent(val initial: String, val displayName: String, val definition: String) {
    VERBAL(
        initial = "V",
        displayName = "Verbal",
        definition = "A verbal component is a spoken incantation. To provide a verbal component, " +
            "a character must be able to speak in a strong voice.",
    ),
    SOMATIC(
        initial = "S",
        displayName = "Somatic",
        definition = "A somatic component is a measured and precise movement of the hand or some other part of the body. " +
            "To provide a somatic component, a caster must have at least one hand free.",
    ),
    MATERIAL(
        initial = "M",
        displayName = "Material",
        definition = "A material component is a particular object consumed or transformed by the spell's casting, " +
            "or a focus used to channel the magic. The spell description specifies the required materials.",
    ),
}

@Immutable
data class SpellScalingEntry(
    val level: String,
    val dice: String,
)

@Immutable
data class SpellImageLink(
    val label: String,
    val url: String,
)

@Immutable
data class SpellData(
    val index: String,
    val name: String,
    val subtitle: String,
    val veldekar: String,
    val spellOrdinal: Int,
    val image: String,
    val additionalImages: List<SpellImageLink> = emptyList(),
    val isAiImage: Boolean = false,
    val castingTime: String,
    val range: String,
    val components: List<SpellComponent>,
    val material: String? = null,
    val duration: String,
    val damageBase: String? = null,
    val damageScaling: List<SpellScalingEntry> = emptyList(),
    val savingThrow: String? = null,
    val aoe: String? = null,
    val concentration: Boolean = false,
    val damageLabel: String = "Damage",
) {
    val cardImage: String
        get() {
            val dotIndex = image.lastIndexOf('.')
            return if (dotIndex != -1) {
                "${image.substring(0, dotIndex)}-small${image.substring(dotIndex)}"
            } else {
                "$image-small"
            }
        }
}
