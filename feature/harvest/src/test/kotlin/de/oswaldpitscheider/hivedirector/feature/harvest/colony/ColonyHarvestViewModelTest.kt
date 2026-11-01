package de.oswaldpitscheider.hivedirector.feature.harvest.colony

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.entry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class ColonyHarvestViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val harvest = FakeHarvestRepository()
    private val linde = colony("Linde")

    @Test
    fun `HV-07 the colony shows its harvest per batch, newest first, and per year`() {
        val may25 = batch("2025-05-A", "2025-05-20")
        val june = batch("2026-06-A", "2026-06-10")
        val july = batch("2026-07-A", "2026-07-15")
        harvest.batches.value = listOf(may25, june, july)
        harvest.entries.value = listOf(
            entry(may25, 9_000, linde),
            entry(june, 10_000, linde),
            entry(june, 2_500, linde),
            entry(july, 8_000, linde),
            entry(july, 20_000),
            entry(july, 5_000, colony("Akazie")),
        )

        val state = ColonyHarvestViewModel(linde.meta.id, harvest).state.value

        assertEquals(listOf("2026-07-A", "2026-06-A", "2025-05-A"), state.batches.map { it.code })
        assertEquals(listOf(Grams(8_000), Grams(12_500), Grams(9_000)), state.batches.map { it.amount })
        assertEquals(listOf(2026 to Grams(20_500), 2025 to Grams(9_000)), state.years.map { it.year to it.amount })
    }
}
