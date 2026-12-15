package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.DATE_IN_FUTURE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.DISTANCE_INVALID
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.END_BEFORE_START
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.READINGS_INCOMPLETE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.VEHICLE_MISSING
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// VL-02, VL-03: a trip.
class TripInputTest {

    private val today = LocalDate.of(2026, 11, 12)
    private val person = UUID.fromString("00000000-0000-4000-8000-000000000011")
    private val vehicle = UUID.fromString("00000000-0000-4000-8000-0000000000b1")
    private val apiary = UUID.fromString("00000000-0000-4000-8000-0000000000a1")
    private val input = TripInput(date = today, vehicleId = vehicle, distanceKm = 25)

    @Test
    fun `VL-02 a trip has person, vehicle, date, distance, start, destination and purpose`() {
        val trip = input.copy(fromApiaryId = apiary, toText = " Imkerverein ", purpose = " Treffen ").toEntity(testMeta(), person, today).valid()

        assertEquals(person, trip.personId)
        assertEquals(vehicle, trip.vehicleId)
        assertEquals(25, trip.distanceKm)
        assertEquals(apiary, trip.fromApiaryId)
        assertNull(trip.fromText)
        assertEquals("Imkerverein", trip.toText)
        assertEquals("Treffen", trip.purpose)
    }

    @Test
    fun `VL-02 an apiary replaces the free text of the same end`() {
        val trip = input.copy(fromApiaryId = apiary, fromText = "Wiese").toEntity(testMeta(), person, today).valid()

        assertNull(trip.fromText)
    }

    @Test
    fun `VL-02 a trip needs a vehicle and a date that is not in the future`() {
        input.copy(vehicleId = null).toEntity(testMeta(), person, today).assertRejectedWithExactly(VEHICLE_MISSING)
        input.copy(date = today.plusDays(1)).toEntity(testMeta(), person, today).assertRejectedWithExactly(DATE_IN_FUTURE)
    }

    @Test
    fun `VL-03 the distance is a whole number of kilometres of at least 1`() {
        input.copy(distanceKm = 0).toEntity(testMeta(), person, today).assertRejectedWithExactly(DISTANCE_INVALID)
        input.copy(distanceKm = null).toEntity(testMeta(), person, today).assertRejectedWithExactly(DISTANCE_INVALID)
        input.copy(distanceKm = 1).toEntity(testMeta(), person, today).valid()
    }

    @Test
    fun `VL-03 with both readings the distance is their difference`() {
        val trip = input.copy(distanceKm = null, startKm = 12000, endKm = 12042).toEntity(testMeta(), person, today).valid()

        assertEquals(42, trip.distanceKm)
        assertEquals(12000, trip.startKm)
        assertEquals(12042, trip.endKm)
    }

    @Test
    fun `VL-03 the readings are given both or none, and the end is not below the start`() {
        input.copy(startKm = 100).toEntity(testMeta(), person, today).assertRejectedWithExactly(READINGS_INCOMPLETE)
        input.copy(endKm = 100).toEntity(testMeta(), person, today).assertRejectedWithExactly(READINGS_INCOMPLETE)
        input.copy(startKm = 100, endKm = 90).toEntity(testMeta(), person, today).assertRejectedWithExactly(END_BEFORE_START)
    }

    @Test
    fun `VL-03 equal readings make a distance of 0, which is refused`() {
        input.copy(distanceKm = null, startKm = 100, endKm = 100).toEntity(testMeta(), person, today).assertRejectedWithExactly(DISTANCE_INVALID)
    }

    @Test
    fun `VL-10 home leaves no apiary and no text for that place`() {
        val trip = input.copy(fromHome = true, fromApiaryId = java.util.UUID.randomUUID(), fromText = "Wiese", toHome = true, toText = "Markt")
            .toEntity(testMeta(), person, today).valid()

        assertEquals(listOf(true, true), listOf(trip.fromHome, trip.toHome))
        assertNull(trip.fromApiaryId)
        assertNull(trip.fromText)
        assertNull(trip.toText)
    }
}
