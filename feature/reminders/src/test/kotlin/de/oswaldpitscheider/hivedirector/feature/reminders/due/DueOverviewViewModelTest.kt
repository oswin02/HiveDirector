package de.oswaldpitscheider.hivedirector.feature.reminders.due

import de.oswaldpitscheider.hivedirector.core.testing.CHANGED_AT
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeInspectionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeReminderRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.RecordingDispatcher
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.inspection
import de.oswaldpitscheider.hivedirector.core.testing.reminder
import de.oswaldpitscheider.hivedirector.core.testing.treatment
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate

class DueOverviewViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val colonies = FakeColonyRepository()
    private val inspections = FakeInspectionRepository()
    private val treatments = FakeTreatmentRepository()
    private val reminders = FakeReminderRepository()
    private val hives = FakeHiveRepository().apply { hives.value = emptyList() }
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }
    private val linde = colony("Linde").copy(inspectionIntervalDays = 7)

    init {
        colonies.colonies.value = listOf(linde)
    }

    private val computation = RecordingDispatcher()

    private fun overview() = DueOverviewViewModel(
        DueItemsSource(colonies, inspections, treatments, reminders, FakeSettingsRepository(), hives, computation),
        reminders,
        apiaries,
        TEST_CLOCK,
        TEST_ZONE,
    )

    @Test
    fun `LO-01 the due items are calculated on the dispatcher for computations, not on the main thread`() {
        overview()

        assertTrue(computation.dispatched > 0)
    }

    @Test
    fun `RM-37 everything due is listed by date, overdue first`() {
        inspections.inspections.value = listOf(inspection(linde, "2026-10-20"))
        treatments.treatments.value = listOf(treatment(linde, "2026-10-30", withdrawalDays = 10, product = "Oxalsäure"))
        reminders.reminders.value = listOf(reminder("Gläser", "2026-11-05"))

        val state = overview().state.value
        val rows = state.due

        assertEquals(listOf(DueKind.INSPECTION, DueKind.REMINDER, DueKind.WITHDRAWAL), rows.map { it.kind })
        assertEquals(listOf("Linde", "Gläser", "Oxalsäure"), rows.map { it.title })
        assertEquals(listOf(LocalDate.parse("2026-10-27"), LocalDate.parse("2026-11-05"), LocalDate.parse("2026-11-09")), rows.map { it.date })
        assertEquals(listOf(DueGroup.OVERDUE, DueGroup.THIS_WEEK, DueGroup.LATER), state.groups.map { it.group })
        assertEquals(listOf(linde.meta.id, null, linde.meta.id), rows.map { it.colonyId })
    }

    @Test
    fun `LF-06 due items are grouped into overdue, this week and later, empty groups left out`() {
        inspections.inspections.value = listOf(inspection(linde, "2026-10-20"))
        treatments.treatments.value = listOf(treatment(linde, "2026-10-30", withdrawalDays = 10, product = "Oxalsäure"))
        reminders.reminders.value = listOf(
            reminder("Heute", "2026-10-31"),
            reminder("Sechs Tage", "2026-11-06"),
            reminder("Sieben Tage", "2026-11-07"),
        )

        val groups = overview().state.value.groups

        assertEquals(listOf(DueGroup.OVERDUE, DueGroup.THIS_WEEK, DueGroup.LATER), groups.map { it.group })
        assertEquals(
            listOf(listOf("Linde"), listOf("Heute", "Sechs Tage"), listOf("Sieben Tage", "Oxalsäure")),
            groups.map { group -> group.rows.map { it.title } },
        )
    }

    @Test
    fun `LF-06 without overdue items the overdue group is not shown`() {
        reminders.reminders.value = listOf(reminder("Gläser", "2026-11-20"))

        assertEquals(listOf(DueGroup.LATER), overview().state.value.groups.map { it.group })
    }

    @Test
    fun `RM-37 two treatments with the same product and end are two rows`() {
        treatments.treatments.value = listOf(
            treatment(linde, "2026-10-30", withdrawalDays = 10, product = "Oxalsäure"),
            treatment(linde, "2026-10-30", withdrawalDays = 10, product = "Oxalsäure"),
        )

        val rows = overview().state.value.due.filter { it.kind == DueKind.WITHDRAWAL }

        assertEquals(2, rows.map { it.key }.distinct().size)
    }

    @Test
    fun `RM-37 nothing due shows an empty list`() {
        val state = overview().state.value

        assertFalse(state.loading)
        assertTrue(state.due.isEmpty())
        assertTrue(state.done.isEmpty())
    }

    @Test
    fun `RM-21 a reminder marked as done moves to the done list and can be opened again`() {
        val gläser = reminder("Gläser", "2026-11-05")
        reminders.reminders.value = listOf(gläser, reminder("Alt", "2026-09-01", doneAt = CHANGED_AT))
        val overview = overview()

        overview.setDone(gläser.meta.id, true)

        assertTrue(overview.state.value.due.isEmpty())
        assertEquals(setOf("Gläser", "Alt"), overview.state.value.done.map { it.title }.toSet())

        overview.setDone(gläser.meta.id, false)

        assertEquals(listOf("Gläser"), overview.state.value.due.map { it.title })
        assertEquals(listOf("Alt"), overview.state.value.done.map { it.title })
    }

    /** Obstwiese: three colonies, Waldrand: one, all overdue; plus a general reminder this week. */
    private fun apiaryData() {
        val orchard = apiary("Obstwiese")
        val forest = apiary("Waldrand")
        apiaries.apiaries.value = listOf(orchard, forest)
        val colonyList = (1..4).map { colony("Volk $it").copy(inspectionIntervalDays = 7) }
        val hiveList = colonyList.mapIndexed { i, _ -> hive("V-$i", apiaryId = if (i < 3) orchard.meta.id else forest.meta.id) }
        hives.hives.value = hiveList
        colonies.colonies.value = colonyList
        colonies.placements.value = colonyList.mapIndexed { i, c -> placement(c, hiveList[i], "2026-04-01") }
        inspections.inspections.value = colonyList.mapIndexed { i, c -> inspection(c, "2026-10-1$i") }
        reminders.reminders.value = listOf(reminder("Gläser", "2026-11-03"))
    }

    @Test
    fun `LO-09 inspections due at one apiary in one group are one row with the number of colonies and the earliest date`() {
        apiaryData()

        val overdue = overview().state.value.groups.first { it.group == DueGroup.OVERDUE }

        val apiaryRow = overdue.entries.filterIsInstance<DueEntry.ApiaryInspections>().single()
        assertEquals("Obstwiese", apiaryRow.apiaryName)
        assertEquals(3, apiaryRow.rows.size)
        assertEquals(LocalDate.parse("2026-10-17"), apiaryRow.date)
        assertEquals(listOf("Volk 4"), overdue.entries.filterIsInstance<DueEntry.Single>().map { it.row.title })
    }

    @Test
    fun `LO-09 tapping the row of an apiary shows its colonies`() {
        apiaryData()
        val overview = overview()
        val row = overview.state.value.groups.first().entries.filterIsInstance<DueEntry.ApiaryInspections>().single()

        overview.toggle(row.key)

        val expanded = overview.state.value.groups.first().entries.filterIsInstance<DueEntry.ApiaryInspections>().single()
        assertTrue(expanded.expanded)
        assertEquals(listOf("Volk 1", "Volk 2", "Volk 3"), expanded.rows.map { it.title })
    }

    @Test
    fun `LO-09 each group shows how many items it holds`() {
        apiaryData()

        assertEquals(listOf(4, 1), overview().state.value.groups.map { it.count })
    }

    @Test
    fun `LO-10 the due overview can be filtered by apiary`() {
        apiaryData()
        val overview = overview()
        val forest = apiaries.apiaries.value!!.first { it.name == "Waldrand" }
        assertEquals(listOf("Obstwiese", "Waldrand"), overview.state.value.apiaries.map { it.second })

        overview.setApiary(forest.meta.id)

        assertEquals(listOf("Volk 4"), overview.state.value.groups.flatMap { group -> group.rows.map { it.title } })
    }
}
