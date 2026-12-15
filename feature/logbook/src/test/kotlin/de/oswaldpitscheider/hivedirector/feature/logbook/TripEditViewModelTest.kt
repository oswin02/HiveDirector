package de.oswaldpitscheider.hivedirector.feature.logbook

import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.TEST_DEVICE
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTripRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeVehicleRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.core.testing.vehicle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

// VL-02 to VL-05, VL-07: the form of a trip.
class TripEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val trips = FakeTripRepository()
    private val vehicles = FakeVehicleRepository()
    private val apiaries = FakeApiaryRepository()
    private val settings = FakeSettingsRepository()
    private val persons = FakePersonRepository()
    private val hans = person("Hans")
    private val anna = person("Anna")
    private val pickup = vehicle("Pickup")
    private val old = vehicle("Old van", active = false)
    private val linde = apiary("Linde")

    init {
        vehicles.vehicles.value = listOf(pickup, old)
        apiaries.apiaries.value = listOf(linde)
        persons.persons.value = listOf(anna, hans)
        settings.myPerson.value = hans.meta.id
    }

    private fun new() = TripEditViewModel(null, trips, vehicles, apiaries, persons, settings, { TEST_DEVICE }, TEST_CLOCK, TEST_ZONE)

    private fun existing(trip: Trip) = TripEditViewModel(trip.meta.id, trips, vehicles, apiaries, persons, settings, { TEST_DEVICE }, TEST_CLOCK, TEST_ZONE)

    private fun trip(date: String = "2026-09-01", km: Int = 10, vehicle: UUID = pickup.meta.id, start: Int? = null, end: Int? = null, purpose: String? = null) =
        Trip(testMeta(), hans.meta.id, vehicle, LocalDate.parse(date), km, start, end, purpose = purpose)

    @Test
    fun `VL-02 a new trip starts today and offers the active vehicles and the apiaries`() {
        val viewModel = new()

        assertEquals(TODAY, viewModel.state.value.form.date)
        assertEquals(listOf(pickup.meta.id), viewModel.state.value.vehicles.map { it.first })
        assertEquals(listOf(linde.meta.id), viewModel.state.value.apiaries.map { it.first })
    }

    @Test
    fun `VL-02 a trip is saved for the device's person and the form closes`() {
        val viewModel = new()
        viewModel.update(viewModel.state.value.form.copy(vehicleId = pickup.meta.id, distance = "25", fromApiaryId = linde.meta.id, toText = "Markt", purpose = "Verkauf"))

        viewModel.save()

        val saved = trips.trips.value.single()
        assertEquals(hans.meta.id, saved.personId)
        assertEquals(25, saved.distanceKm)
        assertEquals(linde.meta.id, saved.fromApiaryId)
        assertEquals("Markt", saved.toText)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `VL-02 a new trip has the person of the device preselected, among the active persons`() {
        val inactive = person("Karl", active = false)
        persons.persons.value = listOf(anna, hans, inactive)

        val state = new().state.value

        assertEquals(hans.meta.id, state.form.personId)
        assertEquals(listOf(anna.meta.id to "Anna", hans.meta.id to "Hans"), state.personOptions)
    }

    @Test
    fun `VL-02 another person can be chosen, and the trip is saved for them`() {
        val viewModel = new()
        viewModel.update(viewModel.state.value.form.copy(personId = anna.meta.id, vehicleId = pickup.meta.id, distance = "5"))

        viewModel.save()

        assertEquals(anna.meta.id, trips.trips.value.single().personId)
    }

    @Test
    fun `VL-02 without a person on this device one is chosen, and without one nothing is saved`() {
        settings.myPerson.value = null
        val viewModel = new()
        viewModel.update(viewModel.state.value.form.copy(vehicleId = pickup.meta.id, distance = "5"))
        assertNull(viewModel.state.value.form.personId)

        viewModel.save()

        assertTrue(trips.trips.value.isEmpty())
        assertTrue(viewModel.state.value.personMissing)

        viewModel.update(viewModel.state.value.form.copy(personId = anna.meta.id))
        assertFalse(viewModel.state.value.personMissing)
        viewModel.save()

        assertEquals(anna.meta.id, trips.trips.value.single().personId)
    }

    @Test
    fun `VL-03 the distance may be given by the two readings`() {
        val viewModel = new()
        viewModel.update(viewModel.state.value.form.copy(vehicleId = pickup.meta.id, startKm = "12000", endKm = "12042"))

        viewModel.save()

        assertEquals(42, trips.trips.value.single().distanceKm)
    }

    @Test
    fun `VL-03 wrong values show their error at the field and save nothing`() {
        val viewModel = new()
        val form = viewModel.state.value.form.copy(vehicleId = pickup.meta.id)

        viewModel.update(form.copy(distance = "0"))
        viewModel.save()
        assertEquals(ValidationError.DISTANCE_INVALID, viewModel.state.value.errors[TripField.DISTANCE])

        viewModel.update(form.copy(startKm = "100"))
        viewModel.save()
        assertEquals(ValidationError.READINGS_INCOMPLETE, viewModel.state.value.errors[TripField.READINGS])

        viewModel.update(form.copy(startKm = "100", endKm = "90"))
        viewModel.save()
        assertEquals(ValidationError.END_BEFORE_START, viewModel.state.value.errors[TripField.READINGS])

        viewModel.update(form.copy(vehicleId = null, distance = "5"))
        viewModel.save()
        assertEquals(ValidationError.VEHICLE_MISSING, viewModel.state.value.errors[TripField.VEHICLE])

        viewModel.update(form.copy(distance = "5", date = TODAY.plusDays(1)))
        viewModel.save()
        assertEquals(ValidationError.DATE_IN_FUTURE, viewModel.state.value.errors[TripField.DATE])
        assertTrue(trips.trips.value.isEmpty())
        assertFalse(viewModel.state.value.closed)
    }

    @Test
    fun `VL-03 text that is no number is a wrong distance`() {
        val viewModel = new()
        viewModel.update(viewModel.state.value.form.copy(vehicleId = pickup.meta.id, distance = "12x"))

        viewModel.save()

        assertEquals(ValidationError.DISTANCE_INVALID, viewModel.state.value.errors[TripField.DISTANCE])
    }

    @Test
    fun `VL-04 choosing a vehicle suggests the start reading from its latest trip`() {
        trips.trips.value = listOf(trip("2026-08-01", 10, start = 100, end = 110), trip("2026-09-01", 30, start = 110, end = 140))
        val viewModel = new()

        viewModel.chooseVehicle(pickup.meta.id)

        assertEquals(pickup.meta.id, viewModel.state.value.form.vehicleId)
        assertEquals("140", viewModel.state.value.form.startKm)
    }

    @Test
    fun `VL-04 a start reading already typed is not replaced, and a vehicle without readings suggests none`() {
        trips.trips.value = listOf(trip(start = 100, end = 110))
        val viewModel = new()
        viewModel.update(viewModel.state.value.form.copy(startKm = "555"))

        viewModel.chooseVehicle(pickup.meta.id)

        assertEquals("555", viewModel.state.value.form.startKm)
        val other = new()
        other.chooseVehicle(UUID.randomUUID())
        assertEquals("", other.state.value.form.startKm)
    }

    @Test
    fun `VL-05 the last five purposes are offered`() {
        trips.trips.value = listOf(
            trip("2026-09-01", purpose = "Honig"), trip("2026-09-02", purpose = "Futter"), trip("2026-09-03", purpose = "Wachs"),
            trip("2026-09-04", purpose = "Treffen"), trip("2026-09-05", purpose = "Markt"), trip("2026-09-06", purpose = "Schwarm"),
        )

        assertEquals(listOf("Schwarm", "Markt", "Treffen", "Wachs", "Futter"), new().state.value.purposes)
    }

    @Test
    fun `VL-07 a trip is opened, changed and saved, and keeps its person`() {
        val saved = trip(km = 10, purpose = "Honig")
        trips.trips.value = listOf(saved)
        val viewModel = existing(saved)

        assertEquals("10", viewModel.state.value.form.distance)
        assertEquals("Honig", viewModel.state.value.form.purpose)
        viewModel.update(viewModel.state.value.form.copy(distance = "12"))
        viewModel.save()

        assertEquals(12, trips.trips.value.single().distanceKm)
        assertEquals(hans.meta.id, trips.trips.value.single().personId)
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `VL-07 the vehicle of an old trip is offered although it is inactive`() {
        val saved = trip(vehicle = old.meta.id)
        trips.trips.value = listOf(saved)

        assertEquals(setOf(pickup.meta.id, old.meta.id), existing(saved).state.value.vehicles.map { it.first }.toSet())
    }

    @Test
    fun `VL-07 a trip is deleted after the confirmation`() {
        val saved = trip()
        trips.trips.value = listOf(saved)
        val viewModel = existing(saved)

        viewModel.requestDelete()
        assertTrue(viewModel.state.value.confirmingDelete)
        viewModel.dismissDelete()
        assertTrue(trips.trips.value.isNotEmpty())
        viewModel.requestDelete()
        viewModel.confirmDelete()

        assertTrue(trips.trips.value.isEmpty())
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `VL-07 a trip that is gone closes the form`() {
        val gone = existing(trip())

        assertTrue(gone.state.value.closed)
    }

    @Test
    fun `VL-07 a trip of another person opens read-only and can be neither saved nor deleted`() {
        val foreign = trip().copy(personId = UUID.randomUUID())
        trips.trips.value = listOf(foreign)
        val viewModel = existing(foreign)

        assertTrue(viewModel.state.value.readOnly)
        viewModel.update(viewModel.state.value.form.copy(distance = "99"))
        viewModel.save()
        viewModel.confirmDelete()

        assertEquals(10, trips.trips.value.single().distanceKm)
        assertFalse(viewModel.state.value.closed)
    }

    @Test
    fun `VL-07 without a person on the device every existing trip is read-only, an own one is not`() {
        val own = trip()
        trips.trips.value = listOf(own)
        assertFalse(existing(own).state.value.readOnly)

        settings.myPerson.value = null

        assertTrue(existing(own).state.value.readOnly)
    }

    @Test
    fun `VL-07 a trip for another person opens editable on the device that made it, and read-only on any other`() {
        val made = trip().copy(personId = UUID.randomUUID(), createdBy = TEST_DEVICE)
        val other = trip().copy(personId = UUID.randomUUID(), createdBy = UUID.randomUUID())
        trips.trips.value = listOf(made, other)

        val viewModel = existing(made)
        assertFalse(viewModel.state.value.readOnly)
        viewModel.update(viewModel.state.value.form.copy(distance = "99"))
        viewModel.save()

        assertEquals(99, trips.trips.value.first { it.meta.id == made.meta.id }.distanceKm)
        assertTrue(existing(other).state.value.readOnly)
    }

    @Test
    fun `VL-10 home is chosen for start and destination and saved as such`() {
        val viewModel = new()
        viewModel.update(viewModel.state.value.form.copy(vehicleId = pickup.meta.id, distance = "5", fromText = "Wiese").chooseFrom(HOME_PLACE).chooseTo(HOME_PLACE))

        assertEquals(HOME_PLACE, viewModel.state.value.form.fromChoice)
        viewModel.save()

        val saved = trips.trips.value.single()
        assertEquals(listOf(true, true), listOf(saved.fromHome, saved.toHome))
        assertNull(saved.fromApiaryId)
        assertNull(saved.fromText)
    }

    @Test
    fun `VL-10 a saved trip from home opens with home chosen, and an apiary replaces it`() {
        val entry = trip().copy(fromHome = true)
        trips.trips.value = listOf(entry)

        val form = existing(entry).state.value.form

        assertEquals(HOME_PLACE, form.fromChoice)
        assertNull(form.toChoice)
        assertEquals(listOf(false, linde.meta.id), form.chooseFrom(linde.meta.id).let { listOf(it.fromHome, it.fromApiaryId) })
    }
}
