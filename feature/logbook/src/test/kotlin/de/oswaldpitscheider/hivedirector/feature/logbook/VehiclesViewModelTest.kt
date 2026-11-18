package de.oswaldpitscheider.hivedirector.feature.logbook

import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeVehicleRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.vehicle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// VL-01: the vehicles.
class VehiclesViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val vehicles = FakeVehicleRepository()
    private val viewModel by lazy { VehiclesViewModel(vehicles) }

    @Test
    fun `VL-01 vehicles are listed by name with their state`() {
        vehicles.vehicles.value = listOf(vehicle("Van", active = false), vehicle("Pickup"))

        assertEquals(listOf("Pickup", "Van"), viewModel.state.value.vehicles.map { it.name })
        assertEquals(listOf(true, false), viewModel.state.value.vehicles.map { it.active })
    }

    @Test
    fun `VL-01 a vehicle is added with name and plate, and the dialog closes`() {
        viewModel.startAdding()
        assertTrue(viewModel.state.value.editing != null)

        viewModel.save(null, "Pickup", "BZ 1")

        assertEquals("Pickup", vehicles.vehicles.value.single().name)
        assertEquals("BZ 1", vehicles.vehicles.value.single().plate)
        assertNull(viewModel.state.value.editing)
        assertNull(viewModel.state.value.error)
    }

    @Test
    fun `VL-01 an empty or too long name is refused with its message`() {
        viewModel.startAdding()

        viewModel.save(null, " ", null)
        assertEquals(ValidationError.NAME_MISSING, viewModel.state.value.error)
        viewModel.save(null, "a".repeat(61), null)
        assertEquals(ValidationError.NAME_TOO_LONG, viewModel.state.value.error)

        assertTrue(vehicles.vehicles.value.isEmpty())
        assertTrue(viewModel.state.value.editing != null)
    }

    @Test
    fun `VL-01 a vehicle is renamed`() {
        val pickup = vehicle("Pickup")
        vehicles.vehicles.value = listOf(pickup)

        viewModel.startEditing(pickup.meta.id)
        viewModel.save(pickup.meta.id, "Kleinbus", null)

        assertEquals("Kleinbus", vehicles.vehicles.value.single().name)
        assertNull(viewModel.state.value.editing)
    }

    @Test
    fun `VL-01 LF-23 a vehicle is marked inactive and active again in its dialog, not in the list`() {
        val pickup = vehicle("Pickup")
        vehicles.vehicles.value = listOf(pickup)

        viewModel.startEditing(pickup.meta.id)
        assertTrue(viewModel.state.value.editing!!.active)
        viewModel.save(pickup.meta.id, "Pickup", null, active = false)
        assertFalse(vehicles.vehicles.value.single().active)

        viewModel.startEditing(pickup.meta.id)
        assertFalse(viewModel.state.value.editing!!.active)
        viewModel.save(pickup.meta.id, "Pickup", null, active = true)
        assertTrue(vehicles.vehicles.value.single().active)
    }

    @Test
    fun `VL-01 closing the dialog drops the error`() {
        viewModel.startAdding()
        viewModel.save(null, "", null)

        viewModel.cancelEditing()

        assertNull(viewModel.state.value.editing)
        assertNull(viewModel.state.value.error)
    }
}
