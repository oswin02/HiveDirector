package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ColonyNamesTest {
    private val hive = Hive(testMeta(), number = HiveNumber("V-734"), name = "Große Blaue")

    @Test
    fun `LO-08 a colony is shown by its name`() {
        assertEquals("Linde", ColonyNames.displayName(Colony(testMeta(), name = "Linde"), hive))
    }

    @Test
    fun `LO-08 without a name, a colony is shown by the number of its hive`() {
        assertEquals("V-734", ColonyNames.displayName(Colony(testMeta(), name = null), hive))
    }

    @Test
    fun `LO-08 without a name and a hive there is no display name, the screen says Colony without name`() {
        assertNull(ColonyNames.displayName(Colony(testMeta(), name = null), null))
    }

    @Test
    fun `LO-08 the display names of many colonies at once`() {
        val named = Colony(testMeta(), name = "Linde")
        val nameless = Colony(testMeta(), name = null)
        val homeless = Colony(testMeta(), name = null)
        val open = listOf(de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement(testMeta(), nameless.meta.id, hive.meta.id, java.time.LocalDate.parse("2026-04-01")))

        val names = ColonyNames.displayNames(listOf(named, nameless, homeless), open, mapOf(hive.meta.id to hive.number.value))

        assertEquals(mapOf(named.meta.id to "Linde", nameless.meta.id to "V-734"), names)
    }
}
