package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Trip
import java.util.UUID

/** VL-08: the trips of a year as CSV, oldest first. */
object TripCsv {
    /** [home] is the word for home (VL-10). [header] names the columns date, person, vehicle, from, to, purpose, both readings and kilometres. */
    fun of(
        header: List<String>,
        trips: List<Trip>,
        person: (UUID) -> String,
        vehicle: (UUID) -> String,
        apiary: (UUID) -> String,
        home: String,
    ): String = buildString {
        appendLine(header.joinToString(",") { Csv.field(it) })
        trips.sortedBy { it.date }.forEach { trip ->
            val columns = listOf(
                trip.date.toString(),
                Csv.field(person(trip.personId)),
                Csv.field(vehicle(trip.vehicleId)),
                Csv.field(place(trip.fromHome, home, trip.fromApiaryId, trip.fromText, apiary)),
                Csv.field(place(trip.toHome, home, trip.toApiaryId, trip.toText, apiary)),
                Csv.field(trip.purpose.orEmpty()),
                trip.startKm?.toString().orEmpty(),
                trip.endKm?.toString().orEmpty(),
                trip.distanceKm.toString(),
            )
            appendLine(columns.joinToString(","))
        }
    }

    /** The word for home (VL-10), the name of the chosen apiary, otherwise the free text. */
    fun place(atHome: Boolean, home: String, apiaryId: UUID?, text: String?, apiary: (UUID) -> String): String =
        if (atHome) home else apiaryId?.let(apiary) ?: text.orEmpty()
}
