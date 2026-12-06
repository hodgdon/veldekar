package com.veldekar.buildlogic.lore

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class Alignment {
    @SerialName("good")
    GOOD,

    @SerialName("evil")
    EVIL,

    @SerialName("neutral")
    NEUTRAL;

    fun displayText(): String = when (this) {
        GOOD -> "Good"
        EVIL -> "Evil"
        NEUTRAL -> "Neutral"
    }
}

enum class GuildType {
    @SerialName("magic")
    MAGIC,

    @SerialName("fighter")
    FIGHTER,

    @SerialName("thief")
    THIEF,

    @SerialName("trade")
    TRADE;

    fun displayText(): String = when (this) {
        MAGIC -> "Magic"
        FIGHTER -> "Fighter"
        THIEF -> "Thief"
        TRADE -> "Trade"
    }
}

enum class MagicType {
    @SerialName("abjurors")
    ABJURORS,

    @SerialName("conjurors")
    CONJURORS,

    @SerialName("diviners")
    DIVINERS,

    @SerialName("enchanters")
    ENCHANTERS,

    @SerialName("illusionists")
    ILLUSIONISTS,

    @SerialName("invokers")
    INVOKERS,

    @SerialName("mages")
    MAGES,

    @SerialName("necromancers")
    NECROMANCERS,

    @SerialName("transmuters")
    TRANSMUTERS,

    @SerialName("assassins")
    ASSASSINS,

    @SerialName("scouts_spies")
    SCOUTS_SPIES,

    @SerialName("thieves")
    THIEVES;

    fun displayText(): String = when (this) {
        ABJURORS -> "Abjurors"
        CONJURORS -> "Conjurors"
        DIVINERS -> "Diviners"
        ENCHANTERS -> "Enchanters"
        ILLUSIONISTS -> "Illusionists"
        INVOKERS -> "Invokers"
        MAGES -> "Mages"
        NECROMANCERS -> "Necromancers"
        TRANSMUTERS -> "Transmuters"
        ASSASSINS -> "Assassins"
        SCOUTS_SPIES -> "Scouts/Spies"
        THIEVES -> "Thieves"
    }
}

@Serializable
data class HistoryEntry(
    val title: String,
    val description: String,
)

@Serializable
data class God(
    val alignment: Alignment,
    val name: String,
    val title: String,
)

@Serializable
data class Guild(
    val guildType: GuildType,
    val magicType: MagicType? = null,
    val name: String,
    val headquarters: String,
)
