package de.oswaldpitscheider.hivedirector.feature.map

import de.oswaldpitscheider.hivedirector.core.model.PositionResult
import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.model.map.MapCamera
import de.oswaldpitscheider.hivedirector.core.model.map.MapEngine
import de.oswaldpitscheider.hivedirector.core.model.map.MapStart
import de.oswaldpitscheider.hivedirector.core.model.map.PickedPosition
import de.oswaldpitscheider.hivedirector.core.model.map.TileState
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// Criteria AM-01, AM-02, AM-10 and AM-11 of docs/02-features/apiary-map.md.
class PickPositionViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val fakes = MapFakes()
    private val positions = LastPosition()
    private val picked = PickedPosition()

    private fun viewModel(start: GeoPoint? = null) = PickPositionViewModel(start, positions, fakes.session(), picked)

    @Test
    fun `AM-01 the map opens at the apiary with its marker, and nothing is chosen`() = runTest {
        positions.found = PositionResult.Found(1.0, 2.0, true)
        val vm = viewModel(GeoPoint(46.7, 11.6))
        advanceUntilIdle()

        assertEquals(MapCamera(GeoPoint(46.7, 11.6), MapStart.NEAR_ZOOM), vm.state.value.camera)
        assertEquals(GeoPoint(46.7, 11.6), vm.state.value.marker)
        assertNull(picked.position.value)
    }

    @Test
    fun `AM-01 without a position the map opens at the last known one without a marker, else on South Tyrol`() = runTest {
        positions.found = PositionResult.Found(46.5, 11.3, true)
        val near = viewModel()
        positions.found = null
        val region = viewModel()
        advanceUntilIdle()

        assertEquals(GeoPoint(46.5, 11.3), near.state.value.camera.center)
        assertNull(near.state.value.marker)
        assertEquals(MapStart.SOUTH_TYROL, region.state.value.camera.center)
    }

    @Test
    fun `AM-02 a tap places the marker, another tap moves it, and its coordinates are shown`() = runTest {
        val vm = viewModel()
        vm.tap(GeoPoint(46.1, 11.1))
        vm.tap(GeoPoint(46.71520123, 11.6))
        advanceUntilIdle()

        assertEquals("46.715201, 11.6", vm.state.value.markerText)
    }

    @Test
    fun `AM-02 using the position hands it over`() = runTest {
        val vm = viewModel()
        vm.tap(GeoPoint(46.1, 11.1))
        vm.use()

        assertEquals(GeoPoint(46.1, 11.1), picked.position.value)
    }

    @Test
    fun `AM-02 without using it nothing is handed over, and an old choice is dropped when the map opens`() = runTest {
        picked.pick(GeoPoint(1.0, 1.0))
        val vm = viewModel()
        vm.tap(GeoPoint(46.1, 11.1))

        assertNull(picked.position.value)
    }

    @Test
    fun `AM-10 opening the map starts the engine, watches the tiles and adds a step without the area`() = runTest {
        viewModel(GeoPoint(46.7, 11.6))

        assertTrue(fakes.engine.started)
        assertEquals(1, fakes.tiles.opened)
        assertEquals(listOf(Steps.MAP_OPENED), fakes.errors.steps.toList())
    }

    @Test
    fun `AM-10 without tiles the position can still be used`() = runTest {
        val vm = viewModel()
        fakes.tiles.state.value = TileState.UNAVAILABLE
        vm.tap(GeoPoint(46.1, 11.1))
        advanceUntilIdle()
        vm.use()

        assertEquals(TileState.UNAVAILABLE, vm.state.value.tiles)
        assertEquals(GeoPoint(46.1, 11.1), picked.position.value)
    }

    @Test
    fun `AM-10 a map library that does not start is logged and shown as unavailable`() = runTest {
        val broken = object : MapEngine {
            override fun ensure() = throw UnsatisfiedLinkError("no library")
        }
        val session = MapSession(broken, fakes.tiles, fakes.style, fakes.settings, fakes.errors)
        val vm = PickPositionViewModel(null, positions, session, picked)
        advanceUntilIdle()

        assertEquals(TileState.UNAVAILABLE, vm.state.value.tiles)
        assertEquals(false, vm.state.value.showSurface)
        assertEquals(ErrorArea.MAP, fakes.errors.errors.single().first)
    }

    @Test
    fun `AM-11 the note shows before the first map, no tile loads until it is read, and it does not come again`() = runTest {
        fakes.settings.mapNoteServer.value = null
        val vm = viewModel()
        advanceUntilIdle()
        assertTrue(vm.state.value.showNote)
        assertEquals(false, vm.state.value.showSurface)

        vm.noteRead()
        advanceUntilIdle()

        assertEquals(false, vm.state.value.showNote)
        assertEquals(true, vm.state.value.showSurface)
        assertEquals(fakes.style.serverId, fakes.settings.mapNoteServer.value)
    }

    @Test
    fun `AM-11 another tile server shows the note again`() = runTest {
        fakes.settings.mapNoteServer.value = "old.example"
        val vm = viewModel()
        advanceUntilIdle()

        assertTrue(vm.state.value.showNote)
    }
}
