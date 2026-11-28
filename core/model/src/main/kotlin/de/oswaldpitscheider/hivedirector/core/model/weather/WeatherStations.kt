package de.oswaldpitscheider.hivedirector.core.model.weather

import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** A station the beekeeper chose (GD-08): its code and the name as it was shown when chosen. */
data class ChosenStation(val code: String, val name: String) {
    companion object {
        /** GD-08: up to 5 stations. */
        const val MAX = 5
    }
}

/** A station with its distance from a place in kilometres, rounded (GD-07). */
data class NearStation(val station: WeatherStation, val kilometres: Int)

val WeatherStation.position: GeoPoint get() = GeoPoint(latitude, longitude)

/** The name of a station in the app's [language] ("de", "it", "en"); German, then any name, then the code. */
fun WeatherStation.name(language: String): String {
    val wanted = when (language) {
        "it" -> nameIt
        "en" -> nameEn
        else -> nameDe
    }
    return listOf(wanted, nameDe, nameEn, nameIt, code).first { it.isNotBlank() }
}

object WeatherStations {
    private const val EARTH_RADIUS_KM = 6371.0
    private const val NEAR_COUNT = 3

    /** The great-circle distance in kilometres (haversine). */
    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val p1 = Math.toRadians(lat1)
        val p2 = Math.toRadians(lat2)
        val dp = p2 - p1
        val dl = Math.toRadians(lon2 - lon1)
        val a = sin(dp / 2) * sin(dp / 2) + cos(p1) * cos(p2) * sin(dl / 2) * sin(dl / 2)
        return 2 * EARTH_RADIUS_KM * asin(sqrt(a))
    }

    /** GD-07: the three stations nearest to the place, nearest first. The place never leaves the phone. */
    fun nearest(stations: List<WeatherStation>, latitude: Double, longitude: Double): List<NearStation> =
        stations
            .map { it to distanceKm(latitude, longitude, it.latitude, it.longitude) }
            .sortedBy { it.second }
            .take(NEAR_COUNT)
            .map { NearStation(it.first, it.second.roundToInt()) }

    /** AM-15: the distance to the nearest of the [places] in kilometres, rounded; null without a place. */
    fun kilometresToNearest(station: WeatherStation, places: List<GeoPoint>): Int? =
        places.minOfOrNull { distanceKm(it.latitude, it.longitude, station.latitude, station.longitude) }?.roundToInt()
}

/**
 * GD-18: the lines of several years of the course share one axis of 366 slots, by month and day, counted as in a leap
 * year. 29 February has its own slot, which stays empty in a year without it.
 */
object YearSlots {
    const val COUNT = 366
    private const val LEAP_YEAR = 2024

    fun slotOf(date: java.time.LocalDate): Int = java.time.LocalDate.of(LEAP_YEAR, date.monthValue, date.dayOfMonth).dayOfYear - 1

    /** The day of [year] in [slot], or null for 29 February in a year without it or a slot out of range. */
    fun dateOf(year: Int, slot: Int): java.time.LocalDate? {
        if (slot !in 0 until COUNT) return null
        val day = java.time.LocalDate.ofYearDay(LEAP_YEAR, slot + 1)
        return if (day.monthValue == 2 && day.dayOfMonth == 29 && !java.time.Year.isLeap(year.toLong())) {
            null
        } else {
            java.time.LocalDate.of(year, day.monthValue, day.dayOfMonth)
        }
    }
}
