package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestCleaningRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate

// HQ-13: the cleanings by year, newest first.
class CleaningListViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val cleanings = FakeHarvestCleaningRepository()

    private fun cleaning(date: String, agent: String? = "Spülmittel") =
        HarvestCleaning(testMeta(), LocalDate.parse(date), if (agent == null) emptySet() else setOf(CleaningItem.ROOM), setOf(CleaningCheck.LIDS), agent, null)

    @Test
    fun `HQ-13 the cleanings are grouped by year, newest year and newest cleaning first`() {
        val a = cleaning("2025-08-01")
        val b = cleaning("2026-07-10")
        val c = cleaning("2026-07-20")
        cleanings.cleanings.value = listOf(a, b, c)

        val state = CleaningListViewModel(cleanings).state.value

        assertFalse(state.loading)
        assertEquals(listOf(2026, 2025), state.years.map { it.year })
        assertEquals(listOf(c.meta.id, b.meta.id), state.years.first().rows.map { it.id })
        assertEquals(listOf(a.meta.id), state.years.last().rows.map { it.id })
        assertEquals(listOf(setOf(CleaningItem.ROOM), setOf(CleaningCheck.LIDS), "Spülmittel"), state.years.last().rows.single().let { listOf(it.cleaned, it.checked, it.agent) })
    }

    @Test
    fun `HQ-13 no cleanings shows the empty list`() {
        val state = CleaningListViewModel(cleanings).state.value

        assertFalse(state.loading)
        assertTrue(state.years.isEmpty())
    }
}
