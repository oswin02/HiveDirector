package de.oswaldpitscheider.hivedirector.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HiveTest {

    @Test
    fun `HM-15 the display name is the name`() {
        val hive = Hive(meta = testMeta(), number = HiveNumber("V-014"), name = "Big blue")

        assertEquals("Big blue", hive.displayName)
    }

    @Test
    fun `HM-15 without a name the display name is the number`() {
        val hive = Hive(meta = testMeta(), number = HiveNumber("V-014"), name = null)

        assertEquals("V-014", hive.displayName)
    }

    @Test
    fun `HM-15 a blank name counts as no name`() {
        val hive = Hive(meta = testMeta(), number = HiveNumber("V-014"), name = "  ")

        assertEquals("V-014", hive.displayName)
    }
}
