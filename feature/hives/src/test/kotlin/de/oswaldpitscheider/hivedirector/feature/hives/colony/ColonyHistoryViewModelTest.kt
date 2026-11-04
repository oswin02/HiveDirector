package de.oswaldpitscheider.hivedirector.feature.hives.colony

import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeInspectionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.entry
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.inspection
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.treatment
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate

class ColonyHistoryViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val linde = colony("Linde")
    private val akazie = colony("Akazie")
    private val v1 = hive("V-1")
    private val colonies = FakeColonyRepository().apply { colonies.value = listOf(linde, akazie) }
    private val hives = FakeHiveRepository().apply { hives.value = listOf(v1) }
    private val inspections = FakeInspectionRepository()
    private val treatments = FakeTreatmentRepository()
    private val harvest = FakeHarvestRepository()

    private fun historyOf() = ColonyHistoryViewModel(linde.meta.id, colonies, hives, inspections, treatments, harvest)

    @Test
    fun `HM-42 all records of the colony in one list, newest first, grouped by year`() {
        val placed = placement(linde, v1, "2025-04-01")
        colonies.placements.value = listOf(placed)
        val spring = inspection(linde, date = "2025-05-01")
        val autumn = inspection(linde, date = "2026-09-01")
        inspections.inspections.value = listOf(spring, autumn, inspection(akazie, date = "2026-09-02"))
        val oxalic = treatment(linde, "2025-12-20", withdrawalDays = 0)
        treatments.treatments.value = listOf(oxalic)
        val july = batch("2026-07-A", "2026-07-10")
        val lindeHoney = entry(july, 8_000, linde)
        harvest.batches.value = listOf(july)
        harvest.entries.value = listOf(lindeHoney, entry(july, 5_000, akazie))

        val years = historyOf().state.value.years

        assertEquals(listOf(2026, 2025), years.map { it.year })
        assertEquals(
            listOf(ColonyHistoryEntry.OfInspection(autumn), ColonyHistoryEntry.OfHarvest(lindeHoney, july)),
            years[0].entries,
        )
        assertEquals(
            listOf(
                ColonyHistoryEntry.OfTreatment(oxalic),
                ColonyHistoryEntry.OfInspection(spring),
                ColonyHistoryEntry.OfPlacement("V-1", LocalDate.parse("2025-04-01"), to = null),
            ),
            years[1].entries,
        )
    }

    @Test
    fun `HM-42 a colony without records has an empty history`() {
        colonies.placements.value = emptyList()
        inspections.inspections.value = emptyList()
        treatments.treatments.value = emptyList()
        harvest.batches.value = emptyList()
        harvest.entries.value = emptyList()

        assertTrue(historyOf().state.value.years.isEmpty())
    }
}
