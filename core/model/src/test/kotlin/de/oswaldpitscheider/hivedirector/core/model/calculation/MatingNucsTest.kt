package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// RS-15, RS-33: which running series use a hive as a mating nuc.
class MatingNucsTest {

    private val today = LocalDate.of(2027, 7, 1)
    private val hive = UUID(0, 2)

    private fun series(name: String, graft: LocalDate, cancelled: LocalDate? = null) = RearingSeries(testMeta(), name, graft, cancelledDate = cancelled)

    private fun nuc(series: RearingSeries, hiveId: UUID? = hive) = RearingCell(testMeta(), series.meta.id, hiveId = hiveId, label = "7".takeIf { hiveId == null })

    @Test
    fun `RS-15 RS-33 a hive is in the running series that list it, newest first`() {
        val running = series("2027-1", today.minusDays(28))
        val newer = series("2027-2", today.minusDays(3))
        val over = series("2027-0", today.minusDays(29))
        val cancelled = series("2027-3", today, cancelled = today)

        val found = MatingNucs.runningByHive(listOf(over, running, newer, cancelled), listOf(over, running, newer, cancelled).map { nuc(it) } + nuc(running, null), emptySet(), today)

        assertEquals(mapOf(hive to listOf(NucSeries(newer.meta.id, "2027-2"), NucSeries(running.meta.id, "2027-1"))), found)
    }

    @Test
    fun `RS-15 a series with an open task still runs`() {
        val over = series("2027-0", today.minusDays(60))

        val found = MatingNucs.runningByHive(listOf(over), listOf(nuc(over)), setOf(over.meta.id), today)

        assertEquals(listOf("2027-0"), found[hive]?.map { it.name })
    }
}
