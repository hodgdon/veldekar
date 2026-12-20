package com.veldekar.buildlogic.calendar

/**
 * In-world calendar date for Veldekar, expressed as a [season] and 1-based [dayOfSeason].
 *
 * Veldekar has two seasons: [Season.NEWGROWTH] (Fall analog) and [Season.SHIMMER] (Summer analog).
 * Real-world session play-date seasons are modeled separately by [RealWorldSeason].
 */
data class VeldekarDate(val season: Season, val dayOfSeason: Int) : Comparable<VeldekarDate> {
    enum class Season {
        /** Fall analog in the Veldekar calendar. */
        NEWGROWTH,

        /** Summer analog in the Veldekar calendar. */
        SHIMMER;

        fun displayText(): String = when (this) {
            NEWGROWTH -> "Newgrowth"
            SHIMMER -> "Shimmer"
        }
    }

    fun seasonText(): String = season.displayText()

    override fun compareTo(other: VeldekarDate): Int {
        if (this.season != other.season) {
            return this.season.ordinal.compareTo(other.season.ordinal)
        }
        return this.dayOfSeason.compareTo(other.dayOfSeason)
    }

    override fun toString(): String = "${seasonText()} $dayOfSeason"

    fun toAnchorId(): String = "${seasonText().lowercase()}-$dayOfSeason"
}
