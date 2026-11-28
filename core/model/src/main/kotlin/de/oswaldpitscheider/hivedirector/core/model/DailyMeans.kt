package de.oswaldpitscheider.hivedirector.core.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One temperature measurement of a station (GD-04). */
data class Measurement(val time: Instant, val celsius: Double)

/** Daily means of measurements, see GD-04. */
object DailyMeans {
    private val ZONE: ZoneId = ZoneId.of("Europe/Rome")
    private const val SECONDS_PER_DAY = 86_400
    private const val MINIMUM_SHARE = 0.75

    /**
     * The mean of all measurements of each day in Rome time. A day counts only with at least 75 % of the
     * measurements expected for [periodSeconds] (144 for 10 minutes); other days are left out.
     */
    fun of(measurements: List<Measurement>, periodSeconds: Int): Map<LocalDate, Double> {
        val expected = SECONDS_PER_DAY / periodSeconds
        val needed = Math.ceil(expected * MINIMUM_SHARE).toInt()
        return measurements
            .groupBy { it.time.atZone(ZONE).toLocalDate() }
            .filterValues { it.size >= needed }
            .mapValues { (_, day) -> day.map { it.celsius }.average() }
    }
}
