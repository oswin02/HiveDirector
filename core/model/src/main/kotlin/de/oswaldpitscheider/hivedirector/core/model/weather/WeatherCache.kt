package de.oswaldpitscheider.hivedirector.core.model.weather

import de.oswaldpitscheider.hivedirector.core.model.GrowingDegreeSum
import de.oswaldpitscheider.hivedirector.core.model.GrowingDegreeSumResult
import java.time.Instant
import java.time.LocalDate

/**
 * What is held of one station and one year (GD-11, GD-15). Days are fetched in order from 1 January, so the fetched
 * days are the days up to [fetchedThrough]; a fetched day without a daily mean (GD-04) is not in [means] and is
 * not fetched again.
 */
data class StationYear(
    val means: Map<LocalDate, Double> = emptyMap(),
    val fetchedThrough: LocalDate? = null,
    /** When the fetching last ran to its end, for the pause of an hour (GD-13). */
    val checkedAt: Instant? = null,
)

/** The weather data on the device: the cache of GD-15 and the list of stations of GD-09. */
data class WeatherCache(
    val stations: List<WeatherStation> = emptyList(),
    val stationsFetchedAt: Instant? = null,
    /** Per station code and year. */
    val years: Map<String, Map<Int, StationYear>> = emptyMap(),
) {
    fun year(code: String, year: Int): StationYear = years[code]?.get(year) ?: StationYear()

    /** The sum of [year] of the days held of station [code] (GD-17); null while no day is held. */
    fun heldSum(code: String, year: Int): GrowingDegreeSumResult? {
        val held = year(code, year)
        val through = held.fetchedThrough ?: return null
        return GrowingDegreeSum.of(year, held.means, through.plusDays(1))
    }

    fun withYear(code: String, year: Int, value: StationYear): WeatherCache =
        copy(years = years + (code to ((years[code] ?: emptyMap()) + (year to value))))

    /** GD-15: keeps [currentYear] and the two before. */
    fun pruned(currentYear: Int): WeatherCache {
        val oldest = currentYear - KEPT_YEARS + 1
        return copy(
            years = years
                .mapValues { (_, byYear) -> byYear.filterKeys { it >= oldest } }
                .filterValues { it.isNotEmpty() },
        )
    }

    companion object {
        val EMPTY = WeatherCache()
        const val KEPT_YEARS = 3
    }
}

/** The file of the cache (GD-15, GD-16, ADR 0101). It is neither synced nor in the database. */
interface WeatherCacheStore {
    /** The cache; an unreadable file gives an empty cache. */
    suspend fun load(): WeatherCache

    suspend fun save(cache: WeatherCache)

    /** GD-16: deletes the whole file. */
    suspend fun clear()
}
