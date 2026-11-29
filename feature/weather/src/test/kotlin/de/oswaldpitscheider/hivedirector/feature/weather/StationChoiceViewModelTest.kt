package de.oswaldpitscheider.hivedirector.feature.weather

import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStation
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherDownloader
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherResult
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeCacheStore
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeWeatherSource
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.Instant

// Criteria GD-07, GD-08 and GD-09 of docs/02-features/growing-degree-sum.md.
class StationChoiceViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val clock = MutableClock(Instant.parse("2026-06-10T10:00:00Z"))
    private val source = FakeWeatherSource()
    private val store = FakeCacheStore()
    private val settings = FakeSettingsRepository()
    private val apiaries = FakeApiaryRepository()
    private var language = "de"

    private val stations = listOf(
        station("S1", de = "Bozen", it = "Bolzano", en = "Bolzano", lat = 46.50, lon = 11.35),
        station("S2", de = "Lana", it = "Lana", en = "Lana", lat = 46.60, lon = 11.15),
        station("S3", de = "Sterzing", it = "Vipiteno", en = "Sterzing", lat = 46.89, lon = 11.43),
        station("S4", de = "Brixen", it = "Bressanone", en = "Brixen", lat = 46.72, lon = 11.65),
        station("S5", de = "Schlanders", it = "Silandro", en = "Silandro", lat = 46.63, lon = 10.77),
    )

    private fun viewModel(): StationChoiceViewModel {
        val downloader = WeatherDownloader(source, store, clock, FakeErrorLog()) {}
        return StationChoiceViewModel(downloader, settings, apiaries) { language }
    }

    private fun answerWithStations() {
        source.stationAnswer = WeatherResult.Success(stations)
    }

    @Test
    fun `GD-07 the list has the names in the app language, sorted, and is searchable by name`() = runTest {
        answerWithStations()
        language = "it"
        apiaries.apiaries.value = emptyList()
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(listOf("Bolzano", "Bressanone", "Lana", "Silandro", "Vipiteno"), vm.state.value.stations.map { it.name })

        vm.search("ssan")
        assertEquals(listOf("Bressanone"), vm.state.value.stations.map { it.name })
        vm.search("LANA")
        assertEquals(listOf("Lana"), vm.state.value.stations.map { it.name })
    }

    @Test
    fun `GD-07 near an apiary with coordinates the list starts with its three nearest stations and the distance`() = runTest {
        answerWithStations()
        apiaries.apiaries.value = listOf(
            apiary("Bergwiese").copy(latitude = 46.50, longitude = 11.35),
            apiary("Ohne Position"),
        )
        val vm = viewModel()
        advanceUntilIdle()

        val near = vm.state.value.near
        assertEquals(1, near.size)
        assertEquals("Bergwiese", near.single().apiaryName)
        assertEquals(listOf("Bozen", "Lana", "Brixen"), near.single().stations.map { it.name })
        assertEquals(0, near.single().stations.first().kilometres)
        assertTrue(near.single().stations.all { it.kilometres != null })

        // Searching leaves the section out.
        vm.search("lana")
        assertTrue(vm.state.value.near.isEmpty())
    }

    @Test
    fun `GD-07 no coordinates leave the phone, only the list of stations is asked`() = runTest {
        answerWithStations()
        apiaries.apiaries.value = listOf(apiary("Bergwiese").copy(latitude = 46.50, longitude = 11.35))
        viewModel()
        advanceUntilIdle()

        assertEquals(1, source.stationCalls)
        assertTrue(source.calls.isEmpty())
    }

    @Test
    fun `GD-09 the list is fetched when the choice opens and not again within 30 days`() = runTest {
        answerWithStations()
        apiaries.apiaries.value = emptyList()
        viewModel()
        advanceUntilIdle()
        assertEquals(1, source.stationCalls)

        clock.now = Instant.parse("2026-07-01T10:00:00Z")
        val second = viewModel()
        advanceUntilIdle()
        assertEquals(1, source.stationCalls)
        assertEquals(5, second.state.value.stations.size)
        assertEquals(ListNote.None, second.state.value.note)
    }

    @Test
    fun `GD-09 without a connection and without a list the screen says so, and reload tries again`() = runTest {
        source.stationAnswer = WeatherResult.NoConnection("no connection")
        apiaries.apiaries.value = emptyList()
        val vm = viewModel()
        advanceUntilIdle()

        assertFalse(vm.state.value.loading)
        assertEquals(ListNote.NoConnectionNoList, vm.state.value.note)
        assertTrue(vm.state.value.stations.isEmpty())

        answerWithStations()
        vm.reload()
        advanceUntilIdle()
        assertEquals(ListNote.None, vm.state.value.note)
        assertEquals(5, vm.state.value.stations.size)
    }

    @Test
    fun `GD-09 another failure without a list is told apart from a missing connection`() = runTest {
        source.stationAnswer = WeatherResult.Failed("answer cannot be read")
        apiaries.apiaries.value = emptyList()
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(ListNote.FailedNoList, vm.state.value.note)
    }

    @Test
    fun `GD-09 with an old list the screen shows the list and a note that it is old`() = runTest {
        answerWithStations()
        apiaries.apiaries.value = emptyList()
        viewModel()
        advanceUntilIdle()

        clock.now = Instant.parse("2026-08-01T10:00:00Z")
        source.stationAnswer = WeatherResult.NoConnection("no connection")
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(5, vm.state.value.stations.size)
        assertEquals(ListNote.OldList(Instant.parse("2026-06-10T10:00:00Z")), vm.state.value.note)
    }

    @Test
    fun `GD-08 choosing adds a station to the setting, up to five, never twice`() = runTest {
        answerWithStations()
        source.stationAnswer = WeatherResult.Success(stations + station("S6", de = "Meran"))
        apiaries.apiaries.value = emptyList()
        val vm = viewModel()
        advanceUntilIdle()

        stations.forEach { vm.choose(it.code) }
        vm.choose("S1")
        vm.choose("S6")
        advanceUntilIdle()

        assertEquals(listOf("S1", "S2", "S3", "S4", "S5"), settings.chosenWeatherStations.value.map { it.code })
        assertEquals("Bozen", settings.chosenWeatherStations.value.first().name)
        assertTrue(vm.state.value.atLimit)
        assertTrue(vm.state.value.stations.filter { it.chosen }.size == 5)
    }

    @Test
    fun `GD-08 a chosen station is marked in the list`() = runTest {
        answerWithStations()
        apiaries.apiaries.value = emptyList()
        settings.chosenWeatherStations.value = listOf(ChosenStation("S2", "Lana"))
        val vm = viewModel()
        advanceUntilIdle()

        assertEquals(listOf("Lana"), vm.state.value.stations.filter { it.chosen }.map { it.name })
        assertNull(vm.state.value.stations.firstOrNull { it.code == "S1" }?.takeIf { it.chosen })
    }
}
