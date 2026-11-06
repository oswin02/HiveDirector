package de.oswaldpitscheider.hivedirector.feature.harvest.colony

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeOwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.entry
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.stay
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.feature.harvest.FakeHarvestExtractionRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

class ColonyHarvestViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val harvest = FakeHarvestRepository()
    private val linde = colony("Linde")
    private val colonies = FakeColonyRepository()
    private val hives = FakeHiveRepository().apply { hives.value = emptyList() }
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }

    private val removals = FakeHarvestRemovalRepository()
    private val extractions = FakeHarvestExtractionRepository(removals, harvest)
    private val ownTypes = FakeOwnHiveTypeRepository(hives)
    private val typeSettings = FakeHiveTypeSettingRepository()
    private val persons = FakePersonRepository()

    private fun harvestOf() = ColonyHarvestViewModel(linde.meta.id, harvest, removals, extractions, colonies, hives, ownTypes, typeSettings, apiaries, persons, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `HM-41 the detail shows the harvest of this and last year and says when there is older harvest`() {
        val old = batch("2024-07-A", "2024-07-01")
        val last = batch("2025-07-A", "2025-07-01")
        val now = batch("2026-07-A", "2026-07-01")
        harvest.batches.value = listOf(old, last, now)
        harvest.entries.value = listOf(entry(old, 5_000, linde), entry(last, 6_000, linde), entry(now, 7_000, linde))

        val state = harvestOf().state.value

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

        val state = harvestOf().state.value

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

        val state = harvestOf().state.value

        assertEquals(listOf("2026-07-A", "2026-06-A", "2025-05-A"), state.batches.map { it.code })
        assertEquals(listOf(Grams(8_000), Grams(12_500), Grams(9_000)), state.batches.map { it.amount })
        assertEquals(listOf(2026 to Grams(20_500), 2025 to Grams(9_000)), state.years.map { it.year to it.amount })
    }

    @Test
    fun `HV-12 the latest removals of the colony come first, with combs and the estimate, and say whether they were extracted`() {
        removals.removals.value = listOf(
            removal(linde.meta.id, "2026-07-01", combs = 3, grams = 6_750),
            removal(linde.meta.id, "2026-07-10", combs = 6, grams = 13_500),
            removal(colony("Akazie").meta.id, "2026-07-11", combs = 9, grams = 20_000),
        )

        val state = harvestOf().state.value

        assertEquals(listOf(6, 3), state.removals.map { it.combs })
        assertEquals(listOf(Grams(13_500), Grams(6_750)), state.removals.map { it.amount })
        assertEquals(listOf(false, false), state.removals.map { it.extracted })
    }

    @Test
    fun `HV-07 the yearly amount counts the removals and the entries of the colony`() {
        val july = batch("2026-07-A", "2026-07-01")
        harvest.batches.value = listOf(july)
        harvest.entries.value = listOf(entry(july, 5_000, linde))
        removals.removals.value = listOf(removal(linde.meta.id, "2026-08-01", combs = 4, grams = 9_000))

        assertEquals(listOf(YearRow(2026, Grams(14_000))), harvestOf().state.value.years)
    }

    @Test
    fun `HV-18 the button to record a removal is offered unless the hive type forbids it`() {
        val dadant = hive("V-1", type = HiveType.DADANT)
        hives.hives.value = listOf(dadant)
        colonies.placements.value = listOf(placement(linde, dadant, "2026-04-01"))
        assertTrue(harvestOf().state.value.canRecord)

        val nuc = hive("N-1", type = HiveType.NUCLEUS_BOX)
        hives.hives.value = listOf(nuc)
        colonies.placements.value = listOf(placement(linde, nuc, "2026-04-01"))

        assertFalse(harvestOf().state.value.canRecord)
    }

    @Test
    fun `HV-12 a removal that went into an extraction shows the code of its batch, a deleted extraction frees it`() {
        val july = batch("2026-07-A", "2026-07-10")
        harvest.batches.value = listOf(july)
        val extraction = de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction(testMeta(), july.meta.id, LocalDate.of(2026, 7, 12), null, Grams(30_000))
        extractions.extractions.value = listOf(extraction)
        removals.removals.value = listOf(
            removal(linde.meta.id, "2026-07-10", combs = 6, grams = 13_500).copy(extractionId = extraction.meta.id),
            removal(linde.meta.id, "2026-07-01", combs = 3, grams = 6_750),
        )

        assertEquals(listOf("2026-07-A", null), harvestOf().state.value.removals.map { it.batchCode })
        assertEquals(listOf(true, false), harvestOf().state.value.removals.map { it.extracted })

        extractions.extractions.value = emptyList()

        assertEquals(listOf(null, null), harvestOf().state.value.removals.map { it.batchCode })
        assertEquals(listOf(false, false), harvestOf().state.value.removals.map { it.extracted })
    }

    @Test
    fun `HV-25 a removal shows the person who removed the honey next to its date`() {
        val anna = person("Anna")
        persons.persons.value = listOf(anna)
        removals.removals.value = listOf(
            removal(linde.meta.id, "2026-07-01", combs = 3, grams = 6_750).copy(personId = anna.meta.id),
            removal(linde.meta.id, "2026-06-01", combs = 2, grams = 4_500),
        )

        val state = harvestOf().state.value

        assertEquals(listOf("Anna", null), state.removals.map { it.personName })
    }

    private fun removal(colonyId: UUID, date: String, combs: Int, grams: Int) =
        HarvestRemoval(testMeta(), colonyId, LocalDate.parse(date), combs, Grams(grams))
}
