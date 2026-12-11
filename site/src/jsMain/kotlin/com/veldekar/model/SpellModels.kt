package com.veldekar.model

enum class SpellComponent(val initial: String, val definition: String) {
    VERBAL(
        "V",
        "A verbal component is a spoken incantation. To provide a verbal component, " +
            "a character must be able to speak in a strong voice.",
    ),
    SOMATIC(
        "S",
        "A somatic component is a measured and precise movement of the hand or some other part of the body. " +
            "To provide a somatic component, a caster must have at least one hand free.",
    ),
    MATERIAL(
        "M",
        "A material component is a particular object consumed or transformed by the spell's casting, " +
            "or a focus used to channel the magic. The spell description specifies the required materials.",
    ),
}

data class SpellScalingEntry(
    val level: String,
    val dice: String,
)

data class SpellData(
    val index: String,
    val name: String,
    val subtitle: String,
    val veldekar: String,
    val spellOrdinal: Int,
    val image: String = "",
    val fullImage: String = "",
    val imageWidth: Int? = null,
    val imageHeight: Int? = null,
    val ogImage: String? = null,
    val ogImageWidth: Int? = null,
    val ogImageHeight: Int? = null,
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
)
