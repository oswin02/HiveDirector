package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// WA-14: the apiary where a colony's hive stood on a date.
class ApiaryOnDateTest {

    private val colony = SyncFixtures.colony.meta.id
    private val placement = SyncFixtures.placement // from 2026-05-01, open
    private val stay = SyncFixtures.stay // from 2026-04-01, open
    private val apiary = SyncFixtures.apiary

    @Test
    fun `WA-14 the apiary of the hive on the date is named`() {
        val onDate = ApiaryOnDate(listOf(placement), listOf(stay), listOf(apiary))

        assertEquals("Linde", onDate.of(colony, LocalDate.of(2026, 6, 1)))
    }

    @Test
    fun `WA-14 before the colony had a hive, for an unknown colony or a deleted apiary there is no name`() {
        val onDate = ApiaryOnDate(listOf(placement), listOf(stay), listOf(apiary))

        assertNull(onDate.of(colony, LocalDate.of(2026, 4, 30)))
        assertNull(onDate.of(UUID.randomUUID(), LocalDate.of(2026, 6, 1)))
        assertNull(ApiaryOnDate(listOf(placement), listOf(stay), emptyList()).of(colony, LocalDate.of(2026, 6, 1)))
    }

    @Test
    fun `WA-14 observed, it follows the flows`() = runBlocking {
        val onDate = ApiaryOnDate.observe(flowOf(listOf(placement)), flowOf(listOf(stay)), flowOf(listOf(apiary))).first()

        assertEquals("Linde", onDate.of(colony, LocalDate.of(2026, 6, 1)))
    }
}
