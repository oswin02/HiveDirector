package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant

// HM-13: hives that share a number after a sync.
class HiveNumbersTest {

    private fun hive(number: String) = Hive(testMeta(), HiveNumber(number))

    @Test
    fun `HM-13 hives with the same number, ignoring case, are all listed`() {
        val a = hive("V-1")
        val b = hive("v-1")
        val c = hive("V-2")

        assertEquals(setOf(a.meta.id, b.meta.id), HiveNumbers.shared(listOf(a, b, c)))
    }

    @Test
    fun `HM-13 a deleted hive does not share its number`() {
        val live = hive("V-1")
        val gone = hive("V-1").let { it.copy(meta = it.meta.copy(deletedAt = Instant.parse("2026-06-01T00:00:00Z"))) }

        assertEquals(emptySet<java.util.UUID>(), HiveNumbers.shared(listOf(live, gone)))
    }

    @Test
    fun `HM-13 distinct numbers share nothing`() {
        assertEquals(emptySet<java.util.UUID>(), HiveNumbers.shared(listOf(hive("V-1"), hive("V-2"))))
    }
}
