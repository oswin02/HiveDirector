package de.oswaldpitscheider.hivedirector.feature.map

import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import de.oswaldpitscheider.hivedirector.core.model.map.BoundingBox
import de.oswaldpitscheider.hivedirector.core.model.map.MarkerGroup
import de.oswaldpitscheider.hivedirector.core.model.map.StationMarker
import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStation
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherCache
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// Criteria AM-13 to AM-17 of docs/02-features/apiary-map.md.
class StationMapViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val fakes = StationMapFakes()
    private val settings = fakes.map.settings

    private fun TestScope.openMap(language: String = "de"): StationMapViewModel {
        val vm = fakes.viewModel(language)
        vm.zoomed(18.0)
        advanceUntilIdle()
        return vm
    }

    private fun TestScope.tap(vm: StationMapViewModel, code: String) {
        val index = vm.state.value.groups.indexOfFirst { (it as? MarkerGroup.Single<StationMarker>)?.marker?.station?.code == code }
        assertTrue(index >= 0, "no marker of $code")
        vm.tapGroup(index)
        advanceUntilIdle()
    }

    @Test
    fun `AM-13 every station of the list has a marker, and the first view holds the apiaries and the nearest station of each`() = runTest {
        val vm = openMap()

        assertFalse(vm.state.value.loading)
        assertEquals(6, vm.state.value.groups.size)
        val view = vm.state.value.view as MapView.Bounds
        assertEquals(BoundingBox(46.50, 11.35, 46.52, 11.35), view.box)
        assertEquals(listOf("Bergwiese"), view.labels)
    }

    @Test
    fun `AM-13 without an apiary with coordinates the first view holds all stations`() = runTest {
        fakes.apiaries.apiaries.value = emptyList()
        val vm = openMap()

        assertEquals(BoundingBox(46.50, 10.77, 46.89, 11.65), (vm.state.value.view as MapView.Bounds).box)
    }

    @Test
    fun `AM-14 the chosen stations are flagged and the apiaries with coordinates are shown with their names`() = runTest {
        settings.chosenWeatherStations.value = listOf(ChosenStation("S2", "Lana"))
        val vm = openMap()

        assertEquals(listOf("S2"), vm.state.value.groups.filter { it.flagged }.map { (it as MarkerGroup.Single<StationMarker>).marker.station.code })
        assertEquals(listOf(ApiaryPlace("Bergwiese", GeoPoint(46.52, 11.35))), vm.state.value.apiaries)
    }

    @Test
    fun `AM-14 stations close together merge, and a tap on them moves the map in`() = runTest {
        val vm = openMap()
        vm.zoomed(6.0)
        advanceUntilIdle()
        val index = vm.state.value.groups.indexOfFirst { it is MarkerGroup.Cluster }
        assertTrue(index >= 0)
        val cluster = vm.state.value.groups[index] as MarkerGroup.Cluster<StationMarker>

        vm.tapGroup(index)
        advanceUntilIdle()

        assertEquals(cluster.expansionZoom, vm.state.value.move?.camera?.zoom)
        assertNull(vm.state.value.selected)
    }

    @Test
    fun `AM-15 the card has the name in the app language, the distance to the nearest apiary and the sum held`() = runTest {
        val vm = openMap("it")
        tap(vm, "S1")

        val card = checkNotNull(vm.state.value.selected)
        assertEquals("Bolzano", card.name)
        assertEquals(2, card.kilometres)
        assertEquals(2026, card.year)
        assertNotNull(card.sum)
        assertFalse(card.chosen)
        assertTrue(card.canChoose)

        vm.tapMap(GeoPoint(46.0, 11.0))
        advanceUntilIdle()
        assertNull(vm.state.value.selected)
    }

    @Test
    fun `AM-15 without days of this year on the device and without an apiary the card has neither sum nor distance`() = runTest {
        fakes.apiaries.apiaries.value = emptyList()
        val vm = openMap()
        tap(vm, "S2")

        assertNull(vm.state.value.selected?.sum)
        assertNull(vm.state.value.selected?.kilometres)
    }

    @Test
    fun `AM-15 choosing from the card adds the station with its shown name and marks it`() = runTest {
        val vm = openMap("it")
        tap(vm, "S4")

        vm.choose("S4")
        advanceUntilIdle()

        assertEquals(listOf(ChosenStation("S4", "Bressanone")), settings.chosenWeatherStations.value)
        assertEquals(true, vm.state.value.selected?.chosen)
        assertTrue(vm.state.value.groups.single { it.flagged }.flagged)
    }

    @Test
    fun `AM-15 with 5 stations chosen no sixth can be chosen`() = runTest {
        settings.chosenWeatherStations.value = listOf("S1", "S2", "S3", "S4", "S5").map { ChosenStation(it, it) }
        val vm = openMap()
        tap(vm, "S6")
        assertEquals(false, vm.state.value.selected?.canChoose)

        vm.choose("S6")
        advanceUntilIdle()

        assertEquals(5, settings.chosenWeatherStations.value.size)
    }

    @Test
    fun `AM-15 removing takes the station out and Undo puts it back at its place, once`() = runTest {
        val before = listOf("S1", "S2", "S3").map { ChosenStation(it, it) }
        settings.chosenWeatherStations.value = before
        val vm = openMap()
        tap(vm, "S2")

        vm.remove("S2")
        advanceUntilIdle()
        assertEquals(listOf("S1", "S3"), settings.chosenWeatherStations.value.map { it.code })
        assertEquals(false, vm.state.value.selected?.chosen)

        vm.undoRemove()
        advanceUntilIdle()
        assertEquals(before, settings.chosenWeatherStations.value)

        vm.remove("S1")
        advanceUntilIdle()
        vm.undoRemove()
        vm.undoRemove()
        advanceUntilIdle()
        assertEquals(before, settings.chosenWeatherStations.value)
    }

    @Test
    fun `AM-16 opening the map, tapping, choosing and removing fetch no weather data`() = runTest {
        val vm = openMap()
        tap(vm, "S1")
        tap(vm, "S2")
        vm.choose("S2")
        advanceUntilIdle()
        vm.remove("S2")
        advanceUntilIdle()

        assertNotNull(vm.state.value.selected)
        assertEquals(0, fakes.source.calls)
    }

    @Test
    fun `AM-16 without a list on the device nothing is fetched either`() = runTest {
        fakes.store.cache = WeatherCache.EMPTY
        val vm = openMap()

        assertTrue(vm.state.value.groups.isEmpty())
        assertEquals(0, fakes.source.calls)
    }

    @Test
    fun `AM-17 the note comes before the first map and the open map is counted once`() = runTest {
        settings.mapNoteServer.value = null
        val vm = openMap()
        assertTrue(vm.state.value.frame.showNote)
        assertFalse(vm.state.value.frame.showSurface)

        vm.noteRead()
        advanceUntilIdle()

        assertTrue(vm.state.value.frame.showSurface)
        assertEquals(1, fakes.map.tiles.opened)
    }
}
