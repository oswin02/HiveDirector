package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Trip
import java.util.UUID

/** VL-06: the kilometres of some trips, in all and per vehicle and person, the biggest first. */
data class TripTotals(val km: Int, val byVehicle: Map<UUID, Int>, val byPerson: Map<UUID, Int>) {
    companion object {
        fun of(trips: List<Trip>): TripTotals =
            TripTotals(trips.sumOf { it.distanceKm }, sum(trips) { it.vehicleId }, sum(trips) { it.personId })

        private fun sum(trips: List<Trip>, key: (Trip) -> UUID): Map<UUID, Int> {
            val sums = LinkedHashMap<UUID, Int>()
            trips.forEach { sums[key(it)] = (sums[key(it)] ?: 0) + it.distanceKm }
            return sums.entries.sortedByDescending { it.value }.associate { it.key to it.value }
        }
    }
}
