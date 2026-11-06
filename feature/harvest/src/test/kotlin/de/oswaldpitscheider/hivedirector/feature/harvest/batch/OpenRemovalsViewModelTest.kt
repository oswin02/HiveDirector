package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.stay
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.feature.harvest.FakeHarvestExtractionRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

class OpenRemovalsViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val removals = FakeHarvestRemovalRepository()
    private val extractions = FakeHarvestExtractionRepository(removals)
    private val colonies = FakeColonyRepository()
    private val hives = FakeHiveRepository().apply { hives.value = emptyList() }
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }
    private val linde = colony("Linde")
    private val akazie = colony("Akazie")
    private val birke = colony("Birke")

    private fun removal(colony: de.oswaldpitscheider.hivedirector.core.model.Colony, date: String, grams: Int? = 10_000, extractionId: UUID? = null) =
        HarvestRemoval(testMeta(), colony.meta.id, LocalDate.parse(date), 5, grams?.let(::Grams), extractionId = extractionId)

    @Test
    fun `HV-21 the removals not extracted yet are grouped by apiary on their date, newest first`() {
        val orchard = apiary("Obstwiese")
        val forest = apiary("Waldrand")
        apiaries.apiaries.value = listOf(orchard, forest)
        val v1 = hive("V-1")
        val v2 = hive("V-2")
        colonies.colonies.value = listOf(linde, akazie, birke)
        colonies.placements.value = listOf(placement(linde, v1, "2026-04-01"), placement(akazie, v2, "2026-04-01"))
        hives.hives.value = listOf(v1, v2)
        hives.stays.value = listOf(stay(v1, orchard, "2026-04-01"), stay(v2, forest, "2026-04-01"))
        val taken = HarvestExtraction(testMeta(), UUID.randomUUID(), LocalDate.of(2026, 7, 12), null, Grams(1))
        extractions.extractions.value = listOf(taken)
        removals.removals.value = listOf(
            removal(linde, "2026-07-08"), removal(linde, "2026-07-10"), removal(akazie, "2026-07-09"),
            removal(birke, "2026-07-09"), removal(akazie, "2026-07-01", extractionId = taken.meta.id),
        )

        val groups = OpenRemovalsViewModel(removals, extractions, colonies, hives, apiaries).state.value.groups

        assertEquals(listOf("Obstwiese", "Waldrand", null), groups.map { it.apiaryName })
        assertEquals(listOf(LocalDate.of(2026, 7, 10), LocalDate.of(2026, 7, 8)), groups[0].removals.map { it.date })
        assertEquals(listOf("Linde", "Linde"), groups[0].removals.map { it.colonyName })
        assertEquals(listOf("Birke"), groups[2].removals.map { it.colonyName })
    }

    @Test
    fun `HV-21 nothing to extract shows the empty list`() {
        val state = OpenRemovalsViewModel(removals, extractions, colonies, hives, apiaries).state.value

        assertEquals(true, state.groups.isEmpty())
        assertEquals(false, state.loading)
    }
}
