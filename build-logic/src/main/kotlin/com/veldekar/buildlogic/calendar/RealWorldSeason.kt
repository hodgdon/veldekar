package com.veldekar.buildlogic.calendar

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

/**
 * Real-world astronomical seasons used to bucket campaign play dates for
 * `/session-chart` and `/session-heatmap` (via [com.veldekar.buildlogic.log.ChartDataGenerator]).
 *
 * Distinct from the in-world two-season Veldekar calendar modeled by
 * [VeldekarDate.Season] (`NEWGROWTH` / `SHIMMER`).
 */
enum class RealWorldSeason {
    WINTER,
    SPRING,
    SUMMER,
    FALL,
}

infix fun RealWorldSeason.of(year: Int): SeasonYear = SeasonYear(this, year)

/** Late December considered [RealWorldSeason.WINTER] of the following year. */
data class SeasonYear(val season: RealWorldSeason, val year: Int) : Comparable<SeasonYear> {
    override fun compareTo(
        other: SeasonYear
    ) = when (val yearCompare = year.compareTo(other.year)) {
        0 -> season.compareTo(other.season)
        else -> yearCompare
    }

    operator fun plus(value: Int): SeasonYear {
        require(value >= 0)
        return (1..value).fold(this) { acc, _ ->
            when (acc.season) {
                RealWorldSeason.WINTER -> acc.copy(season = RealWorldSeason.SPRING)
                RealWorldSeason.SPRING -> acc.copy(season = RealWorldSeason.SUMMER)
                RealWorldSeason.SUMMER -> acc.copy(season = RealWorldSeason.FALL)
                RealWorldSeason.FALL -> SeasonYear(RealWorldSeason.WINTER, acc.year + 1)
            }
        }
    }
}

fun LocalDate.seasonYear(): SeasonYear {
    // March 20, June 21, September 23, and December 21
    val year = year
    val startOfThisSpring = LocalDate(year, Month.MARCH, 20)
    val startOfThisSummer = LocalDate(year, Month.JUNE, 21)
    val startOfThisFall = LocalDate(year, Month.SEPTEMBER, 23)
    val startOfThisWinter = LocalDate(year, Month.DECEMBER, 21)
    val startOfLastWinter = LocalDate(year - 1, Month.DECEMBER, 21)
    return when {
        this > startOfThisWinter -> SeasonYear(RealWorldSeason.WINTER, year + 1)
        this > startOfThisFall -> SeasonYear(RealWorldSeason.FALL, year)
        this > startOfThisSummer -> SeasonYear(RealWorldSeason.SUMMER, year)
        this > startOfThisSpring -> SeasonYear(RealWorldSeason.SPRING, year)
        this > startOfLastWinter -> SeasonYear(RealWorldSeason.WINTER, year)
        else -> error("$this")
    }
}
