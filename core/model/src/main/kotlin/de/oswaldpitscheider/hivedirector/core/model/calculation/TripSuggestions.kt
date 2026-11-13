package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Trip
import java.util.UUID

/** VL-04, VL-05: what the trip form offers from the trips so far. */
object TripSuggestions {
    private val NEWEST_FIRST = compareByDescending<Trip> { it.date }.thenByDescending { it.meta.updatedAt }

    /** The end reading of the latest trip of [vehicle] that has one. */
    fun startReading(trips: List<Trip>, vehicle: UUID): Int? =
        trips.filter { it.vehicleId == vehicle && it.endKm != null }.minWithOrNull(NEWEST_FIRST)?.endKm

    /** The last [count] different purposes, newest first; the same text in other case counts once. */
    fun purposes(trips: List<Trip>, count: Int = 5): List<String> =
        trips.sortedWith(NEWEST_FIRST).mapNotNull { it.purpose }.distinctBy { it.lowercase() }.take(count)
}
