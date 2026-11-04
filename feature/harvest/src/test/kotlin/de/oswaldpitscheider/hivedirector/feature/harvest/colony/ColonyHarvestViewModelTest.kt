package de.oswaldpitscheider.hivedirector.feature.harvest.colony

import org.junit.jupiter.api.Assertions.assertTrue
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.stay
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
    private val colonies = FakeColonyRepository()
    private val hives = FakeHiveRepository()
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }

    @Test
    fun `HM-41 the detail shows the harvest of this and last year and says when there is older harvest`() {
        val old = batch("2024-07-A", "2024-07-01")
        val last = batch("2025-07-A", "2025-07-01")
        val now = batch("2026-07-A", "2026-07-01")
        harvest.batches.value = listOf(old, last, now)
        harvest.entries.value = listOf(entry(old, 5_000, linde), entry(last, 6_000, linde), entry(now, 7_000, linde))

        val state = ColonyHarvestViewModel(linde.meta.id, harvest, colonies, hives, apiaries, TEST_CLOCK, TEST_ZONE).state.value

        assertEquals(listOf("2026-07-A", "2025-07-A"), state.batches.map { it.code })
        assertEquals(listOf(2026, 2025), state.years.map { it.year })
        assertTrue(state.more)
    }

    @Test
    fun `WA-14 each batch shows the apiary where the colony's hive stood on the batch date`() {
        val forest = apiary("Waldrand")
        val orchard = apiary("Obstwiese")
        apiaries.apiaries.value = listOf(forest, orchard)
        val v1 = hive("V-1")
        colonies.placements.value = listOf(placement(linde, v1, from = "2026-04-01"))
        hives.stays.value = listOf(stay(v1, forest, from = "2026-04-01", to = "2026-07-10"), stay(v1, orchard, from = "2026-07-10"))
        val june = batch("2026-06-A", "2026-06-10")
        val august = batch("2026-08-A", "2026-08-15")
        harvest.batches.value = listOf(june, august)
        harvest.entries.value = listOf(entry(june, 10_000, linde), entry(august, 8_000, linde))

        val state = ColonyHarvestViewModel(linde.meta.id, harvest, colonies, hives, apiaries, TEST_CLOCK, TEST_ZONE).state.value

        assertEquals(listOf("Obstwiese", "Waldrand"), state.batches.map { it.apiaryName })
    }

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

        val state = ColonyHarvestViewModel(linde.meta.id, harvest, colonies, hives, apiaries, TEST_CLOCK, TEST_ZONE).state.value

        assertEquals(listOf("2026-07-A", "2026-06-A", "2025-05-A"), state.batches.map { it.code })
        assertEquals(listOf(Grams(8_000), Grams(12_500), Grams(9_000)), state.batches.map { it.amount })
        assertEquals(listOf(2026 to Grams(20_500), 2025 to Grams(9_000)), state.years.map { it.year to it.amount })
    }
}
