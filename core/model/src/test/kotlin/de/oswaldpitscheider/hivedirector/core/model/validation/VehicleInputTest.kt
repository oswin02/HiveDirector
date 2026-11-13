package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NAME_MISSING
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NAME_TOO_LONG
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

// VL-01: a vehicle.
class VehicleInputTest {

    @Test
    fun `VL-01 a vehicle has a name of 1 to 60 characters and optionally a plate`() {
        val vehicle = VehicleInput(" Pickup ", " BZ 123 AB ").toEntity(testMeta(), active = true).valid()

        assertEquals("Pickup", vehicle.name)
        assertEquals("BZ 123 AB", vehicle.plate)
        assertNull(VehicleInput("Pickup", "  ").toEntity(testMeta(), active = true).valid().plate)
    }

    @Test
    fun `VL-01 an empty name or one over 60 characters is refused`() {
        VehicleInput("  ", null).toEntity(testMeta(), active = true).assertRejectedWithExactly(NAME_MISSING)
        VehicleInput("a".repeat(61), null).toEntity(testMeta(), active = true).assertRejectedWithExactly(NAME_TOO_LONG)
        VehicleInput("a".repeat(60), null).toEntity(testMeta(), active = true).valid()
    }

    @Test
    fun `VL-01 a vehicle can be marked inactive`() {
        assertFalse(VehicleInput("Pickup", null).toEntity(testMeta(), active = false).valid().active)
    }
}
