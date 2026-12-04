package de.oswaldpitscheider.hivedirector.feature.rearing

import de.oswaldpitscheider.hivedirector.core.model.validation.MatingStationInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.model.validation.WeeklyOpeningInput
import de.oswaldpitscheider.hivedirector.core.testing.FakeMatingStationRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.DayOfWeek
import java.time.LocalTime
import java.util.Locale
import java.util.UUID

// RS-23 to RS-26: the list, the page and the form of the mating stations.
class MatingStationViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val stations = FakeMatingStationRepository()
    private val settings = FakeSettingsRepository()
    private val me = UUID(0, 42)

    init {
        settings.myPerson.value = me
    }

    private fun edit(id: UUID? = null) = MatingStationEditViewModel(id, stations, settings, TEXTS)

    private fun page(id: UUID) = MatingStationViewModel(id, stations, TEST_CLOCK, TEST_ZONE)

    private fun MatingStationEditViewModel.change(change: MatingStationInput.() -> MatingStationInput) = update(state.value.form.change())

    @Test
    fun `RS-23 the list shows the stations by name with number, drone colony and season`() {
        val second = saturdayStation("Tal")
        val first = saturdayStation("Alm", seasonEnd = TODAY).copy(number = "AT 7")
        stations.stations.value = listOf(second, first)

        val state = MatingStationListViewModel(stations).state.value

        assertFalse(state.loading)
        assertEquals(listOf(first, second), state.stations)
    }

    @Test
    fun `RS-25 a station whose last day is past says that the season is to be updated`() {
        val past = saturdayStation(seasonEnd = TODAY.minusDays(1))
        val running = saturdayStation(seasonEnd = TODAY)
        val open = saturdayStation()
        stations.stations.value = listOf(past, running, open)

        assertEquals(listOf(true, false, false), listOf(past, running, open).map { page(it.meta.id).state.value.outdated })
        assertEquals(past, page(past.meta.id).state.value.station)
    }

    @Test
    fun `RS-23 saving a new station creates it`() {
        val viewModel = edit()
        viewModel.change { copy(name = "Hochtal", fee = "8") }
        viewModel.addOpening()
        viewModel.change { copy(openings = listOf(WeeklyOpeningInput(DayOfWeek.SATURDAY, LocalTime.of(8, 0), LocalTime.of(12, 0)))) }
        viewModel.save()

        assertTrue(viewModel.state.value.closed)
        val saved = stations.stations.value.single()
        assertEquals(800, saved.feeCents)
        assertEquals(1, saved.openings.size)
    }

    @Test
    fun `RS-23 no more than 4 weekly times and 20 single dates are offered`() {
        val viewModel = edit()
        repeat(6) { viewModel.addOpening() }
        repeat(22) { viewModel.addOpeningDate() }

        assertEquals(4, viewModel.state.value.form.openings.size)
        assertEquals(20, viewModel.state.value.form.openingDates.size)

        viewModel.removeOpening(0)
        viewModel.removeOpeningDate(0)
        assertEquals(3, viewModel.state.value.form.openings.size)
        assertEquals(19, viewModel.state.value.form.openingDates.size)
    }

    @Test
    fun `RS-24 a rejected input names the field, an opening time at its row`() {
        val viewModel = edit()
        viewModel.change { copy(seasonStart = TODAY, seasonEnd = TODAY.minusDays(1)) }
        viewModel.addOpening()
        viewModel.addOpening()
        viewModel.addOpeningDate()
        viewModel.change {
            copy(openings = listOf(WeeklyOpeningInput(DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(9, 0)), WeeklyOpeningInput(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(9, 0))))
        }
        viewModel.save()

        val state = viewModel.state.value
        assertFalse(state.closed)
        assertEquals(
            mapOf(StationField.NAME to ValidationError.STATION_NAME_MISSING, StationField.SEASON to ValidationError.STATION_SEASON_END_BEFORE_START),
            state.errors,
        )
        assertEquals(mapOf(1 to ValidationError.STATION_OPENING_END_NOT_AFTER), state.openingErrors)
        assertEquals(mapOf(0 to ValidationError.STATION_OPENING_DATE_INCOMPLETE), state.dateErrors)
        assertEquals(emptyList<Any>(), stations.stations.value)
    }

    @Test
    fun `RS-26 a saved station is changed in the same record, and the app says how many tasks of series moved`() {
        val station = saturdayStation()
        stations.stations.value = listOf(station)
        stations.changedTasks = 3
        Locale.setDefault(Locale.GERMANY)
        val viewModel = edit(station.meta.id)

        assertEquals("8", viewModel.state.value.form.fee)
        viewModel.change { copy(name = "Neu") }
        viewModel.save()

        assertEquals(3, viewModel.state.value.changedTasks)
        assertEquals(me, stations.requests.single().personId)
        assertEquals(station.meta.id, stations.stations.value.single().meta.id)

        viewModel.acknowledgeChanges()
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `RS-26 a station is deleted after a confirmation, and its page closes`() {
        val station = saturdayStation()
        stations.stations.value = listOf(station)
        val page = page(station.meta.id)
        val viewModel = edit(station.meta.id)

        viewModel.requestDelete()
        assertTrue(viewModel.state.value.confirmingDelete)
        assertEquals(1, stations.stations.value.size)
        viewModel.confirmDelete()

        assertEquals(emptyList<Any>(), stations.stations.value)
        assertTrue(viewModel.state.value.closed)
        assertTrue(page.state.value.closed)
        assertNull(page.state.value.station)
    }
}
