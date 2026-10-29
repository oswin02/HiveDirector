package de.oswaldpitscheider.hivedirector.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

// Invariants from docs/03-domain/data-model.md. User-facing validation with messages is separate (issue #3).
class ValueTypesTest {

    @Test
    fun `a hive number keeps its value`() {
        assertEquals("V-2026-014", HiveNumber("V-2026-014").value)
    }

    @Test
    fun `a hive number may have 1 to 32 characters`() {
        assertDoesNotThrow { HiveNumber("1") }
        assertDoesNotThrow { HiveNumber("x".repeat(32)) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "V|1", " V-1", "V-1 "])
    fun `an invalid hive number cannot be created`(value: String) {
        assertThrows<IllegalArgumentException> { HiveNumber(value) }
    }

    @Test
    fun `a hive number longer than 32 characters cannot be created`() {
        assertThrows<IllegalArgumentException> { HiveNumber("x".repeat(33)) }
    }

    @ParameterizedTest
    @ValueSource(ints = [1, 2, 3, 4, 5])
    fun `a scale accepts 1 to 5`(value: Int) {
        assertEquals(value, Scale1to5(value).value)
    }

    @ParameterizedTest
    @ValueSource(ints = [0, 6, -1])
    fun `a scale outside 1 to 5 cannot be created`(value: Int) {
        assertThrows<IllegalArgumentException> { Scale1to5(value) }
    }

    @Test
    fun `grams accept zero and more`() {
        assertEquals(0, Grams(0).value)
        assertEquals(12_500, Grams(12_500).value)
    }

    @Test
    fun `negative grams cannot be created`() {
        assertThrows<IllegalArgumentException> { Grams(-1) }
    }
}
