package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.COORDINATES_INCOMPLETE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.LATITUDE_OUT_OF_RANGE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.LONGITUDE_OUT_OF_RANGE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.NAME_MISSING
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.util.UUID

class ApiaryInputTest {

    private val input = ApiaryInput(name = "Home")

    @Test
    fun `HM-02 latitude without longitude is rejected`() {
        input.copy(latitude = 46.5).toEntity(testMeta()).assertRejectedWithExactly(COORDINATES_INCOMPLETE)
    }

    @Test
    fun `HM-02 longitude without latitude is rejected`() {
        input.copy(longitude = 11.3).toEntity(testMeta()).assertRejectedWithExactly(COORDINATES_INCOMPLETE)
    }

    @Test
    fun `HM-02 both coordinates or none are accepted`() {
        val located = input.copy(latitude = 46.5, longitude = 11.3).toEntity(testMeta()).valid()
        val unlocated = input.toEntity(testMeta()).valid()

        assertEquals(46.5, located.latitude)
        assertEquals(11.3, located.longitude)
        assertNull(unlocated.latitude)
        assertNull(unlocated.longitude)
    }

    @ParameterizedTest
    @ValueSource(doubles = [90.1, -90.1, 180.0])
    fun `HM-04 latitude outside -90 to 90 is rejected`(latitude: Double) {
        input.copy(latitude = latitude, longitude = 0.0).toEntity(testMeta())
            .assertRejectedWithExactly(LATITUDE_OUT_OF_RANGE)
    }

    @ParameterizedTest
    @ValueSource(doubles = [180.1, -180.1, 360.0])
    fun `HM-04 longitude outside -180 to 180 is rejected`(longitude: Double) {
        input.copy(latitude = 0.0, longitude = longitude).toEntity(testMeta())
            .assertRejectedWithExactly(LONGITUDE_OUT_OF_RANGE)
    }

    @Test
    fun `HM-04 boundary coordinates are accepted`() {
        input.copy(latitude = 90.0, longitude = 180.0).toEntity(testMeta()).valid()
        input.copy(latitude = -90.0, longitude = -180.0).toEntity(testMeta()).valid()
    }

    @Test
    fun `a blank name is rejected`() {
        ApiaryInput(name = "  ").toEntity(testMeta()).assertRejectedWithExactly(NAME_MISSING)
    }

    @Test
    fun `all problems are reported together`() {
        ApiaryInput(latitude = 100.0).toEntity(testMeta())
            .assertRejectedWithExactly(NAME_MISSING, COORDINATES_INCOMPLETE, LATITUDE_OUT_OF_RANGE)
    }

    @Test
    fun `text fields are trimmed and blank text becomes null`() {
        val apiary = ApiaryInput(name = " Home ", locationText = " Lana ", notes = " ").toEntity(testMeta()).valid()

        assertEquals("Home", apiary.name)
        assertEquals("Lana", apiary.locationText)
        assertNull(apiary.notes)
    }

    @Test
    fun `the given metadata is used`() {
        val meta = testMeta()

        assertEquals(meta, input.toEntity(meta).valid().meta)
    }

    @Test
    fun `AC-05 an apiary has at most one contact, and none by default`() {
        val contactId = UUID.fromString("00000000-0000-0000-0000-0000000000c1")

        assertNull(input.toEntity(testMeta()).valid().contactId)
        assertEquals(contactId, input.copy(contactId = contactId).toEntity(testMeta()).valid().contactId)
    }

    @Test
    fun `AC-06 two apiaries can share one contact`() {
        val contactId = UUID.fromString("00000000-0000-0000-0000-0000000000c1")

        val first = ApiaryInput(name = "Home", contactId = contactId).toEntity(testMeta()).valid()
        val second = ApiaryInput(name = "Meadow", contactId = contactId).toEntity(testMeta()).valid()

        assertEquals(first.contactId, second.contactId)
    }
}
