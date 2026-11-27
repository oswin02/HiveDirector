package de.oswaldpitscheider.hivedirector.feature.hives.colony

import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeCombChangeRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeFeedingRepository
import de.oswaldpitscheider.hivedirector.core.testing.combChange
import de.oswaldpitscheider.hivedirector.core.testing.feeding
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
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import java.time.LocalDate
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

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

    private val removals = FakeHarvestRemovalRepository()
    private val combs = FakeCombChangeRepository()
    private val feedings = FakeFeedingRepository()

    private fun historyOf() = ColonyHistoryViewModel(linde.meta.id, colonies, hives, inspections, treatments, harvest, removals, combs, feedings)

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
    fun `CB-06 the records of combs and boxes of the colony are entries of the history and of Recent`() {
        val supers = combChange(linde, "2026-06-10", CombChanges(honeySupers = 1))
        combs.changes.value = listOf(supers, combChange(akazie, "2026-06-11", CombChanges(foundation = 1)))
        val spring = inspection(linde, date = "2026-05-01")
        inspections.inspections.value = listOf(spring)

        val state = historyOf().state.value

        assertEquals(listOf(ColonyHistoryEntry.OfCombChange(supers), ColonyHistoryEntry.OfInspection(spring)), state.years.single().entries)
        assertEquals(listOf(ColonyHistoryEntry.OfCombChange(supers), ColonyHistoryEntry.OfInspection(spring)), state.recent)
    }

    @Test
    fun `FD-09 the feedings of the colony are entries of the history and of Recent, newest first`() {
        val syrup = feeding(linde, "2026-09-10", FeedKind.SYRUP_3_2, 5_000)
        feedings.feedings.value = listOf(syrup, feeding(akazie, "2026-09-11", FeedKind.FONDANT, 2_500))
        val spring = inspection(linde, date = "2026-05-01")
        inspections.inspections.value = listOf(spring)

        val state = historyOf().state.value

        assertEquals(listOf(ColonyHistoryEntry.OfFeeding(syrup), ColonyHistoryEntry.OfInspection(spring)), state.years.single().entries)
        assertEquals(listOf(ColonyHistoryEntry.OfFeeding(syrup), ColonyHistoryEntry.OfInspection(spring)), state.recent)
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

    @Test
    fun `HV-12 the removals of the colony are part of its history, by their date`() {
        val mine = HarvestRemoval(testMeta(), linde.meta.id, LocalDate.of(2026, 7, 10), 6, Grams(13_500))
        removals.removals.value = listOf(mine, HarvestRemoval(testMeta(), akazie.meta.id, LocalDate.of(2026, 7, 11), 3))

        val years = historyOf().state.value.years

        assertEquals(listOf(ColonyHistoryEntry.OfRemoval(mine)), years.single().entries)
    }

    @Test
    fun `HM-45 recent are the latest five entries of every kind, newest first, and say when there are more`() {
        colonies.placements.value = listOf(placement(linde, v1, "2026-04-01"))
        val dates = listOf("2026-05-01", "2026-06-01", "2026-07-01", "2026-08-01")
        inspections.inspections.value = dates.map { inspection(linde, date = it) }
        val oxalic = treatment(linde, "2026-09-01", withdrawalDays = 0)
        treatments.treatments.value = listOf(oxalic)

        val state = historyOf().state.value

        assertEquals(listOf("2026-09-01", "2026-08-01", "2026-07-01", "2026-06-01", "2026-05-01"), state.recent.map { it.date.toString() })
        assertEquals(ColonyHistoryEntry.OfTreatment(oxalic), state.recent.first())
        assertTrue(state.moreRecent)

        treatments.treatments.value = emptyList()
        assertEquals(5, historyOf().state.value.recent.size)
        assertEquals(false, historyOf().state.value.moreRecent)
    }
}
