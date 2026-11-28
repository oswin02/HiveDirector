package de.oswaldpitscheider.hivedirector.feature.map

import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import de.oswaldpitscheider.hivedirector.core.model.map.ApiaryMarker
import de.oswaldpitscheider.hivedirector.core.model.map.BoundingBox
import de.oswaldpitscheider.hivedirector.core.model.map.MarkerGroup
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeInspectionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// Criteria AM-04 to AM-06 of docs/02-features/apiary-map.md.
class ApiaryMapViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val fakes = MapFakes()
    private val orchard = apiary("Obstwiese").copy(latitude = 46.7, longitude = 11.6)
    private val neighbour = apiary("Nachbar").copy(latitude = 46.7002, longitude = 11.6002)
    private val valley = apiary("Tal").copy(latitude = 46.2, longitude = 11.0)
    private val unplaced = apiary("Ohne")
    private val box = hive("V-1", apiaryId = valley.meta.id)
    private val linde = colony("Linde")
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = listOf(orchard, neighbour, valley, unplaced) }
    private val hives = FakeHiveRepository().apply { hives.value = listOf(box) }
    private val colonies = FakeColonyRepository().apply {
        colonies.value = listOf(linde)
        placements.value = listOf(placement(linde, box, "2026-04-01"))
    }
    private val tasks = FakeTaskRepository().apply { tasks.value = listOf(task("Füttern", "2026-11-02", colony = linde)) }

    private fun viewModel() = ApiaryMapViewModel(
        apiaries, hives, colonies, FakeInspectionRepository(), FakeTreatmentRepository(), tasks, fakes.settings, fakes.session(), TEST_CLOCK, TEST_ZONE, Dispatchers.Main,
    )

    @Test
    fun `AM-04 the first view fits all markers, and apiaries without a position are listed`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()

        val state = vm.state.value
        val view = state.view as MapView.Bounds
        assertEquals(BoundingBox(46.2, 11.0, 46.7002, 11.6002), view.box)
        // Every marker brings its name, so the view leaves room for it.
        assertEquals(state.groups.sumOf { if (it is MarkerGroup.Cluster) it.markers.size else 1 }, view.labels.size)
        assertEquals(listOf("Ohne"), state.unplaced)
    }

    @Test
    fun `AM-05 markers close together merge, and zooming in separates them`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.zoomed(9.0)
        advanceUntilIdle()
        assertEquals(2, vm.state.value.groups.size)

        vm.zoomed(18.0)
        advanceUntilIdle()
        assertEquals(3, vm.state.value.groups.size)
    }

    @Test
    fun `AM-05 a tap on merged markers moves the map in until they open`() = runTest {
        val vm = viewModel()
        vm.zoomed(9.0)
        advanceUntilIdle()
        val index = vm.state.value.groups.indexOfFirst { it is MarkerGroup.Cluster }
        val cluster = vm.state.value.groups[index] as MarkerGroup.Cluster<ApiaryMarker>

        vm.tapGroup(index)
        advanceUntilIdle()

        assertEquals(cluster.expansionZoom, vm.state.value.move?.camera?.zoom)
        assertEquals(cluster.center, vm.state.value.move?.camera?.center)
        assertNull(vm.state.value.selected)
    }

    @Test
    fun `AM-06 a tap on a marker opens its card with what is open there and the link to navigate, a tap elsewhere closes it`() = runTest {
        val vm = viewModel()
        vm.zoomed(18.0)
        advanceUntilIdle()
        val index = vm.state.value.groups.indexOfFirst { (it as MarkerGroup.Single<ApiaryMarker>).marker.name == "Tal" }

        vm.tapGroup(index)
        advanceUntilIdle()

        val selected = checkNotNull(vm.state.value.selected)
        assertEquals(valley.meta.id, selected.marker.id)
        assertEquals(1, selected.marker.activeColonies)
        assertEquals(1, selected.marker.openTasks)
        assertTrue(selected.marker.flagged)
        assertEquals("geo:46.2,11?q=46.2,11(Tal)", selected.navigateLink)

        vm.tapMap(GeoPoint(46.0, 11.0))
        advanceUntilIdle()
        assertNull(vm.state.value.selected)
    }

    @Test
    fun `AM-04 without any apiary with a position the map shows South Tyrol`() = runTest {
        apiaries.apiaries.value = listOf(unplaced)
        val vm = viewModel()
        advanceUntilIdle()

        assertTrue(vm.state.value.view is MapView.Camera)
        assertTrue(vm.state.value.groups.isEmpty())
    }
}
