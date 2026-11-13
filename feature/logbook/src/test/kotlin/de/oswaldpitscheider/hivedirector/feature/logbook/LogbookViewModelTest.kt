package de.oswaldpitscheider.hivedirector.feature.logbook

import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.PersonFilter
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTripRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeVehicleRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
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

// VL-06, VL-08, VL-09: the trips of a year.
class LogbookViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val trips = FakeTripRepository()
    private val vehicles = FakeVehicleRepository()
    private val persons = FakePersonRepository()
    private val apiaries = FakeApiaryRepository()
    private val settings = FakeSettingsRepository()

    private class FakeExporter : TripExporter {
        val exported = mutableListOf<Triple<List<Trip>, Int, TripFormat>>()
        var address: String? = "content://logbook/trips.csv"

        override suspend fun export(trips: List<Trip>, year: Int, format: TripFormat): String? {
            exported += Triple(trips, year, format)
            return address
        }
    }

    private val exporter = FakeExporter()
    private val hans = person("Hans")
    private val anna = person("Anna")
    private val pickup = vehicle("Pickup")
    private val van = vehicle("Van")
    private val linde = apiary("Linde")
    private val viewModel by lazy { LogbookViewModel(trips, vehicles, persons, apiaries, settings, exporter, TEST_CLOCK, TEST_ZONE) }
    private val state get() = viewModel.state.value

    private fun trip(date: String, km: Int, vehicle: UUID = pickup.meta.id, who: UUID = hans.meta.id, from: UUID? = null, to: String? = null) =
        Trip(testMeta(), who, vehicle, LocalDate.parse(date), km, fromApiaryId = from, toText = to)

    private fun setUp() {
        persons.persons.value = listOf(hans, anna)
        vehicles.vehicles.value = listOf(pickup, van)
        apiaries.apiaries.value = listOf(linde)
        trips.trips.value = listOf(
            trip("2026-03-01", 20, from = linde.meta.id, to = "Markt"),
            trip("2026-09-10", 50, van.meta.id),
            trip("2026-09-11", 5, who = anna.meta.id),
            trip("2025-12-31", 99),
        )
    }

    @Test
    fun `VL-06 the list opens on the current year, newest first, with the names and the totals per vehicle`() {
        setUp()

        assertEquals(2026, state.year)
        assertEquals(listOf("2026-09-11", "2026-09-10", "2026-03-01").map(LocalDate::parse), state.rows.map { it.trip.date })
        assertEquals(listOf(null, null, "Linde"), state.rows.map { it.from })
        assertEquals("Markt", state.rows.last().to)
        assertEquals(75, state.totals.km)
        assertEquals(listOf(van.meta.id to 50, pickup.meta.id to 25), state.totals.byVehicle.toList())
        assertEquals(mapOf(van.meta.id to "Van", pickup.meta.id to "Pickup"), state.vehicleNames.filterKeys { it in state.totals.byVehicle })
    }

    @Test
    fun `VL-06 the year is changed back and forth, but not into the future`() {
        setUp()
        assertFalse(state.canGoNext)

        viewModel.previous()

        assertEquals(2025, state.year)
        assertEquals(99, state.totals.km)
        assertTrue(state.canGoNext)
        viewModel.next()
        assertEquals(2026, state.year)
    }

    @Test
    fun `VL-06 a filter chooses a vehicle, and the totals follow it`() {
        setUp()

        viewModel.filterVehicle(van.meta.id)

        assertEquals(1, state.rows.size)
        assertEquals(50, state.totals.km)
        viewModel.filterVehicle(null)
        assertEquals(3, state.rows.size)
    }

    @Test
    fun `VL-06 the filter by person is offered only for several persons, and chooses one`() {
        setUp()
        assertEquals(listOf(anna.meta.id, hans.meta.id), state.personOptions.map { it.first })

        viewModel.filter(PersonFilter.One(anna.meta.id))

        assertEquals(1, state.rows.size)
        assertEquals(5, state.totals.km)
    }

    @Test
    fun `VL-06 the list starts with the trips of the device's person and a filter shows everyone`() {
        setUp()
        settings.myPerson.value = hans.meta.id

        assertEquals(PersonFilter.Mine, state.personFilter)
        assertEquals(listOf(hans.meta.id), state.rows.map { it.trip.personId }.distinct())
        assertEquals(70, state.totals.km)

        viewModel.filter(PersonFilter.All)

        assertEquals(75, state.totals.km)
    }

    @Test
    fun `VL-06 without a person on the device the list starts with all trips`() {
        setUp()
        settings.myPerson.value = null

        assertEquals(75, state.totals.km)
    }

    @Test
    fun `VL-06 with the trips of one person there is no filter by person`() {
        setUp()
        trips.trips.value = trips.trips.value.filter { it.personId == hans.meta.id }

        assertTrue(state.personOptions.isEmpty())
    }

    @Test
    fun `VL-08 the trips shown are exported as CSV or PDF for the year`() {
        setUp()
        viewModel.filterVehicle(van.meta.id)

        viewModel.export(TripFormat.CSV)

        assertEquals(1, exporter.exported.single().first.size)
        assertEquals(2026, exporter.exported.single().second)
        assertEquals(TripFormat.CSV, exporter.exported.single().third)
        assertEquals("content://logbook/trips.csv", state.shareAddress)
        viewModel.shared()
        assertNull(state.shareAddress)
        viewModel.export(TripFormat.PDF)
        assertEquals(TripFormat.PDF, exporter.exported.last().third)
    }

    @Test
    fun `VL-08 a failed export is reported`() {
        setUp()
        exporter.address = null

        viewModel.export(TripFormat.PDF)

        assertTrue(state.exportFailed)
        assertNull(state.shareAddress)
    }

    @Test
    fun `VL-01 the logbook has no trips and no vehicles at first, and says so`() {
        assertTrue(state.rows.isEmpty())
        assertFalse(state.hasVehicles)
    }
}
