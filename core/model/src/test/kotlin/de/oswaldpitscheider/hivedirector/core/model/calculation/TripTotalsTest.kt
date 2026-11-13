package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// VL-04, VL-05, VL-06: totals and suggestions.
class TripTotalsTest {

    private val hans = UUID.fromString("00000000-0000-4000-8000-000000000011")
    private val eva = UUID.fromString("00000000-0000-4000-8000-000000000012")
    private val pickup = UUID.fromString("00000000-0000-4000-8000-0000000000b1")
    private val van = UUID.fromString("00000000-0000-4000-8000-0000000000b2")

    private fun trip(day: Int, km: Int, vehicle: UUID = pickup, person: UUID = hans, start: Int? = null, end: Int? = null, purpose: String? = null) =
        Trip(testMeta(), person, vehicle, LocalDate.of(2026, 8, day), km, start, end, purpose = purpose)

    @Test
    fun `VL-06 the totals are the kilometres in all, per vehicle and per person, the biggest first`() {
        val totals = TripTotals.of(listOf(trip(1, 10), trip(2, 40, van), trip(3, 5, person = eva)))

        assertEquals(55, totals.km)
        assertEquals(listOf(van to 40, pickup to 15), totals.byVehicle.toList())
        assertEquals(listOf(hans to 50, eva to 5), totals.byPerson.toList())
    }

    @Test
    fun `VL-06 no trips make a total of 0`() {
        assertEquals(0, TripTotals.of(emptyList()).km)
    }

    @Test
    fun `VL-04 the start reading is the end reading of the latest trip of the vehicle`() {
        val trips = listOf(
            trip(1, 10, start = 100, end = 110),
            trip(5, 20, start = 110, end = 130),
            trip(3, 7, van, start = 900, end = 907),
            trip(6, 4),
        )

        assertEquals(130, TripSuggestions.startReading(trips, pickup))
        assertEquals(907, TripSuggestions.startReading(trips, van))
        assertEquals(null, TripSuggestions.startReading(trips, UUID.randomUUID()))
    }

    @Test
    fun `VL-05 the last five purposes are offered, newest first and without repeats`() {
        val trips = listOf(
            trip(1, 1, purpose = "Honig"), trip(2, 1, purpose = "Futter"), trip(3, 1, purpose = "honig"),
            trip(4, 1, purpose = "Wachs"), trip(5, 1, purpose = null), trip(6, 1, purpose = "Treffen"),
            trip(7, 1, purpose = "Markt"), trip(8, 1, purpose = "Schwarm"),
        )

        assertEquals(listOf("Schwarm", "Markt", "Treffen", "Wachs", "honig"), TripSuggestions.purposes(trips))
    }
}
