package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.Vehicle
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.TripInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.VehicleInput
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

// VL-01, VL-02, VL-06, VL-07: vehicles and trips in the database.
@RunWith(AndroidJUnit4::class)
class RoomLogbookRepositoryTest : DatabaseTest() {

    private val vehicles by lazy { RoomVehicleRepository(db, clock, ids, devices) }
    private val trips by lazy { RoomTripRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val hans = UUID.fromString("00000000-0000-4000-8000-000000000011")
    private val today = LocalDate.of(2026, 6, 15)

    private suspend fun vehicle(name: String = "Pickup"): Vehicle = (vehicles.create(VehicleInput(name, "BZ 1")) as WriteResult.Saved).value

    private suspend fun trip(vehicle: Vehicle, date: LocalDate, km: Int = 10): Trip =
        (trips.create(hans, TripInput(date = date, vehicleId = vehicle.meta.id, distanceKm = km)) as WriteResult.Saved).value

    @Test
    fun `VL-01 vehicles are listed by name and can be renamed and made inactive`() = runTest {
        val van = vehicle("Van")
        val pickup = vehicle("Pickup")

        assertEquals(listOf("Pickup", "Van"), vehicles.observeAll().first().map { it.name })

        later()
        val renamed = (vehicles.update(van.meta.id, VehicleInput("Kleinbus", null)) as WriteResult.Saved).value
        assertEquals("Kleinbus", renamed.name)
        assertEquals(2, renamed.meta.version)

        val inactive = (vehicles.setActive(pickup.meta.id, false) as WriteResult.Saved).value
        assertFalse(inactive.active)
        assertFalse(vehicles.observe(pickup.meta.id).first()!!.active)
    }

    @Test
    fun `VL-01 an invalid vehicle is rejected`() = runTest {
        assertEquals(WriteResult.Rejected(setOf(ValidationError.NAME_MISSING)), vehicles.create(VehicleInput("  ")))
        assertEquals(WriteResult.NotFound, vehicles.update(UUID.randomUUID(), VehicleInput("X")))
    }

    @Test
    fun `VL-02 a trip is saved for the person, with the device and the time of the change`() = runTest {
        val saved = trip(vehicle(), today, 25)

        assertEquals(hans, saved.personId)
        assertEquals(25, saved.distanceKm)
        assertEquals(device, saved.meta.updatedBy)
        assertEquals(saved, trips.observe(saved.meta.id).first())
    }

    @Test
    fun `VL-02 an invalid trip is rejected and nothing is saved`() = runTest {
        val pickup = vehicle()

        assertEquals(WriteResult.Rejected(setOf(ValidationError.DISTANCE_INVALID)), trips.create(hans, TripInput(today, pickup.meta.id, 0)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), trips.create(hans, TripInput(today.plusDays(1), pickup.meta.id, 5)))
        assertTrue(trips.observeAll().first().isEmpty())
    }

    @Test
    fun `VL-06 the trips of a period are listed newest first, the limits included`() = runTest {
        val pickup = vehicle()
        trip(pickup, LocalDate.of(2026, 1, 1))
        trip(pickup, LocalDate.of(2026, 12, 31).minusDays(300))
        trip(pickup, LocalDate.of(2025, 12, 31))
        trip(pickup, LocalDate.of(2026, 6, 1))

        val year = trips.observeBetween(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)).first()

        assertEquals(listOf(LocalDate.of(2026, 6, 1), LocalDate.of(2026, 3, 6), LocalDate.of(2026, 1, 1)), year.map { it.date })
        assertEquals(4, trips.observeAll().first().size)
    }

    @Test
    fun `VL-07 a trip remembers the device that made it, and a change does not move it`() = runTest {
        val saved = trip(vehicle(), today, 10)
        assertEquals(device, saved.createdBy)
        later()

        val changed = (trips.update(saved.meta.id, TripInput(today, saved.vehicleId, 12)) as WriteResult.Saved).value

        assertEquals(device, changed.createdBy)
        assertEquals(device, trips.observe(saved.meta.id).first()?.createdBy)
    }

    @Test
    fun `VL-07 a trip can be changed, its person stays, and deleted as a tombstone`() = runTest {
        val saved = trip(vehicle(), today, 10)
        later()

        val changed = (trips.update(saved.meta.id, TripInput(today, saved.vehicleId, 12, purpose = "Markt")) as WriteResult.Saved).value
        assertEquals(12, changed.distanceKm)
        assertEquals(hans, changed.personId)
        assertEquals(2, changed.meta.version)

        assertEquals(WriteResult.Saved(Unit), trips.delete(saved.meta.id))
        assertNull(trips.observe(saved.meta.id).first())
        assertEquals(now, db.syncDao().allTrips().single().meta.deletedAt)
        assertEquals(WriteResult.NotFound, trips.delete(saved.meta.id))
    }
}
