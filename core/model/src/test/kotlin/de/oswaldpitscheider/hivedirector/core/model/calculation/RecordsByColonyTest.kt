package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.UUID

// LO-01: the records of each colony, grouped once.
class RecordsByColonyTest {

    private val akazie = SyncFixtures.colony.meta.id
    private val other = UUID.randomUUID()
    private val inspection = SyncFixtures.inspection
    private val placement = SyncFixtures.placement
    private val treatment = SyncFixtures.treatment

    @Test
    fun `LO-01 each colony gets only its own inspections, placements and treatments`() {
        val records = RecordsByColony(
            listOf(inspection, inspection.copy(colonyId = other)),
            listOf(placement.copy(colonyId = other), placement),
            listOf(treatment, treatment.copy(colonyId = other)),
        )

        assertEquals(listOf(inspection), records.inspections(akazie))
        assertEquals(listOf(placement), records.placements(akazie))
        assertEquals(listOf(treatment), records.treatments(akazie))
        assertEquals(1, records.inspections(other).size)
    }

    @Test
    fun `LO-01 a colony without records gets empty lists`() {
        val records = RecordsByColony(listOf(inspection), emptyList(), emptyList())

        assertEquals(emptyList<Any>(), records.inspections(other))
        assertEquals(emptyList<Any>(), records.placements(akazie))
        assertEquals(emptyList<Any>(), records.treatments(akazie))
    }
}
