package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.entry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class BatchListViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val harvest = FakeHarvestRepository()

    @Test
    fun `HV-06 batches are listed newest first with the total of their entries`() {
        val july = batch("2026-07-A", "2026-07-10")
        val august = batch("2026-08-A", "2026-08-20")
        harvest.batches.value = listOf(july, august)
        harvest.entries.value = listOf(entry(july, 12_500, colony("Linde")), entry(july, 3_250), entry(august, 1_000))

        val rows = BatchListViewModel(harvest).state.value.rows

        assertEquals(listOf("2026-08-A", "2026-07-A"), rows.map { it.code })
        assertEquals(listOf(Grams(1_000), Grams(15_750)), rows.map { it.total })
    }

    @Test
    fun `no batches shows the empty list`() {
        val state = BatchListViewModel(harvest).state.value

        assertFalse(state.loading)
        assertTrue(state.rows.isEmpty())
    }
}
