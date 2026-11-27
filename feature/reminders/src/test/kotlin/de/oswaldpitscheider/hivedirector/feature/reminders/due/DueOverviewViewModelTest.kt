package de.oswaldpitscheider.hivedirector.feature.reminders.due

import de.oswaldpitscheider.hivedirector.core.model.DueFilter
import de.oswaldpitscheider.hivedirector.core.model.DueItemsSource
import de.oswaldpitscheider.hivedirector.core.testing.CHANGED_AT
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeBreedingAssessmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeViewMode
import de.oswaldpitscheider.hivedirector.core.testing.assessment
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeInspectionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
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
import de.oswaldpitscheider.hivedirector.core.testing.task
import de.oswaldpitscheider.hivedirector.core.testing.treatment
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.Instant
import java.time.LocalDate

class DueOverviewViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val colonies = FakeColonyRepository()
    private val inspections = FakeInspectionRepository()
    private val treatments = FakeTreatmentRepository()
    private val tasks = FakeTaskRepository()
    private val assessments = FakeBreedingAssessmentRepository()
    private val view = FakeViewMode()
    private val hives = FakeHiveRepository().apply { hives.value = emptyList() }
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }
    private val linde = colony("Linde").copy(inspectionIntervalDays = 7)

    init {
        colonies.colonies.value = listOf(linde)
    }

    private val computation = RecordingDispatcher()
    private val settings = FakeSettingsRepository()
    private val persons = FakePersonRepository()
    private val containers = FakeHarvestContainerRepository()

    private val filter = DueFilter()

    private fun overview() = DueOverviewViewModel(
        DueItemsSource(colonies, inspections, treatments, tasks, settings, hives, assessments, view, computation),
        tasks,
        apiaries,
        persons,
        containers,
        settings,
        TEST_CLOCK,
        TEST_ZONE,
        InspectionReminders(DueItemsSource(colonies, inspections, treatments, tasks, settings, hives, assessments, view, computation), colonies, settings),
        filter,
    )

    @Test
    fun `LO-01 the due items are calculated on the dispatcher for computations, not on the main thread`() {
        overview()

        assertTrue(computation.dispatched > 0)
    }

    @Test
    fun `LO-01 the due items read the latest inspection of each colony, not all inspections`() {
        inspections.inspections.value = listOf(inspection(linde, "2026-10-01"), inspection(linde, "2026-10-20"))

        val rows = overview().state.value.due

        assertEquals(listOf("2026-10-27"), rows.map { it.date.toString() })
        assertEquals(0, inspections.allReads)
    }

    @Test
    fun `RM-37 everything due is listed by date, overdue first`() {
        inspections.inspections.value = listOf(inspection(linde, "2026-10-20"))
        treatments.treatments.value = listOf(treatment(linde, "2026-10-30", withdrawalDays = 10, product = "Oxalsäure"))
        tasks.tasks.value = listOf(task("Gläser", "2026-11-05"))

        val state = overview().state.value
        val rows = state.due

        assertEquals(listOf(DueKind.INSPECTION, DueKind.TASK, DueKind.WITHDRAWAL), rows.map { it.kind })
        assertEquals(listOf("Linde", "Gläser", "Oxalsäure"), rows.map { it.title })
        assertEquals(listOf(LocalDate.parse("2026-10-27"), LocalDate.parse("2026-11-05"), LocalDate.parse("2026-11-09")), rows.map { it.date })
        assertEquals(listOf(DueGroup.OVERDUE, DueGroup.THIS_WEEK, DueGroup.LATER), state.groups.map { it.group })
        assertEquals(listOf(linde.meta.id, null, linde.meta.id), rows.map { it.colonyId })
    }

    @Test
    fun `LF-06 due items are grouped into overdue, this week and later, empty groups left out`() {
        inspections.inspections.value = listOf(inspection(linde, "2026-10-20"))
        treatments.treatments.value = listOf(treatment(linde, "2026-10-30", withdrawalDays = 10, product = "Oxalsäure"))
        tasks.tasks.value = listOf(
            task("Heute", "2026-10-31"),
            task("Sechs Tage", "2026-11-06"),
            task("Sieben Tage", "2026-11-07"),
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
        tasks.tasks.value = listOf(task("Gläser", "2026-11-20"))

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
    fun `WA-16 the done tasks of the last 14 days are shown, most recently done first, and older ones are left out`() {
        val recent = task("Gestern", "2026-10-20", doneAt = Instant.parse("2026-10-30T10:00:00Z"))
        val newest = task("Heute", "2026-10-25", doneAt = Instant.parse("2026-10-31T09:00:00Z"))
        val old = task("Alt", "2026-09-01", doneAt = Instant.parse("2026-10-01T10:00:00Z"))
        tasks.tasks.value = listOf(recent, old, newest)

        val state = overview().state.value

        assertEquals(listOf("Heute", "Gestern"), state.done.map { it.title })
        assertTrue(state.moreDone)
    }

    @Test
    fun `WA-17 tasks for several colonies of one apiary are one row, and all can be marked done at once`() {
        val orchard = apiary("Obstwiese")
        apiaries.apiaries.value = listOf(orchard)
        val akazie = colony("Akazie")
        colonies.colonies.value = listOf(linde, akazie)
        val v1 = hive("V-1", apiaryId = orchard.meta.id)
        val v2 = hive("V-2", apiaryId = orchard.meta.id)
        hives.hives.value = listOf(v1, v2)
        colonies.placements.value = listOf(placement(linde, v1, "2026-04-01"), placement(akazie, v2, "2026-04-01"))
        val forLinde = task("Futter geben", "2026-11-02", colony = linde)
        val forAkazie = task("Futter geben", "2026-11-02", colony = akazie)
        tasks.tasks.value = listOf(forLinde, forAkazie)
        val overview = overview()

        val group = overview.state.value.groups.flatMap { it.entries }.filterIsInstance<DueEntry.Tasks>().single()
        assertEquals("Futter geben", group.title)
        assertEquals("Obstwiese", group.apiaryName)
        assertEquals(2, group.rows.size)

        overview.setDone(group.rows.mapNotNull { it.taskId }, true)

        assertTrue(overview.state.value.due.none { it.kind == DueKind.TASK })
        val done = overview.state.value.done.single() as DoneEntry.Tasks
        assertEquals(2, done.rows.size)
    }

    @Test
    fun `RM-21 a task marked as done moves to the done list and can be opened again`() {
        val gläser = task("Gläser", "2026-11-05")
        tasks.tasks.value = listOf(gläser, task("Alt", "2026-09-01", doneAt = CHANGED_AT))
        val overview = overview()

        overview.setDone(gläser.meta.id, true)

        assertTrue(overview.state.value.due.isEmpty())
        assertEquals(setOf("Gläser", "Alt"), overview.state.value.done.map { it.title }.toSet())

        overview.setDone(gläser.meta.id, false)

        assertEquals(listOf("Gläser"), overview.state.value.due.map { it.title })
        assertEquals(listOf("Alt"), overview.state.value.done.map { it.title })
    }

    /** Obstwiese: three colonies, Waldrand: one, all overdue; plus a general task this week. */
    private fun apiaryData(): List<Colony> {
        val orchard = apiary("Obstwiese")
        val forest = apiary("Waldrand")
        apiaries.apiaries.value = listOf(orchard, forest)
        val colonyList = (1..4).map { colony("Volk $it").copy(inspectionIntervalDays = 7) }
        val hiveList = colonyList.mapIndexed { i, _ -> hive("V-$i", apiaryId = if (i < 3) orchard.meta.id else forest.meta.id) }
        hives.hives.value = hiveList
        colonies.colonies.value = colonyList
        colonies.placements.value = colonyList.mapIndexed { i, c -> placement(c, hiveList[i], "2026-04-01") }
        inspections.inspections.value = colonyList.mapIndexed { i, c -> inspection(c, "2026-10-1$i") }
        tasks.tasks.value = listOf(task("Gläser", "2026-11-03"))
        return colonyList
    }

    private fun apiaryItems(kind: DueKind) = overview().state.value.groups.flatMap { it.entries }
        .filterIsInstance<DueEntry.ApiaryItems>().filter { it.kind == kind }

    @Test
    fun `LO-09 open out-winterings at one apiary in one group are one row, a single one stays a row of its own`() {
        val colonyList = apiaryData()
        assessments.assessments.value = colonyList.map { assessment(it, 2025, winteringIn = 9) }

        val rows = apiaryItems(DueKind.OUT_WINTERING)

        assertEquals(listOf("Obstwiese"), rows.map { it.apiaryName })
        assertEquals(3, rows.single().rows.size)
        val singles = overview().state.value.groups.flatMap { it.entries }.filterIsInstance<DueEntry.Single>()
        assertEquals(listOf("Volk 4"), singles.filter { it.row.kind == DueKind.OUT_WINTERING }.map { it.row.title })
    }

    @Test
    fun `LO-09 ends of withdrawal periods at one apiary in one group are one row`() {
        val colonyList = apiaryData()
        treatments.treatments.value = colonyList.take(3).map { treatment(it, "2026-10-30", withdrawalDays = 10, product = "Oxalsäure") }

        val rows = apiaryItems(DueKind.WITHDRAWAL)

        assertEquals(3, rows.single().rows.size)
        assertEquals("Obstwiese", rows.single().apiaryName)
    }

    @Test
    fun `LO-09 inspections, out-winterings and withdrawal ends of one apiary are separate rows`() {
        val colonyList = apiaryData()
        assessments.assessments.value = colonyList.take(2).map { assessment(it, 2025, winteringIn = 9) }
        treatments.treatments.value = colonyList.take(2).map { treatment(it, "2026-10-30", withdrawalDays = 10, product = "Oxalsäure") }

        val kinds = overview().state.value.groups.flatMap { it.entries }.filterIsInstance<DueEntry.ApiaryItems>().map { it.kind }

        assertEquals(setOf(DueKind.INSPECTION, DueKind.OUT_WINTERING, DueKind.WITHDRAWAL), kinds.toSet())
    }

    @Test
    fun `LO-09 inspections due at one apiary in one group are one row with the number of colonies and the earliest date`() {
        apiaryData()

        val overdue = overview().state.value.groups.first { it.group == DueGroup.OVERDUE }

        val apiaryRow = overdue.entries.filterIsInstance<DueEntry.ApiaryItems>().single()
        assertEquals("Obstwiese", apiaryRow.apiaryName)
        assertEquals(3, apiaryRow.rows.size)
        assertEquals(LocalDate.parse("2026-10-17"), apiaryRow.date)
        assertEquals(listOf("Volk 4"), overdue.entries.filterIsInstance<DueEntry.Single>().map { it.row.title })
    }

    @Test
    fun `LO-09 tapping the row of an apiary shows its colonies`() {
        apiaryData()
        val overview = overview()
        val row = overview.state.value.groups.first().entries.filterIsInstance<DueEntry.ApiaryItems>().single()

        overview.toggle(row.key)

        val expanded = overview.state.value.groups.first().entries.filterIsInstance<DueEntry.ApiaryItems>().single()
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

    @Test
    fun `WA-04 mine shows the tasks of this device's person and those without a person, and is kept on the device`() {
        val hans = person("Hans")
        val anna = person("Anna")
        persons.persons.value = listOf(hans, anna)
        settings.myPerson.value = hans.meta.id
        tasks.tasks.value = listOf(
            task("Hans' Aufgabe", "2026-11-05").copy(personId = hans.meta.id),
            task("Annas Aufgabe", "2026-11-05").copy(personId = anna.meta.id),
            task("Für alle", "2026-11-05"),
        )
        val vm = overview()
        assertFalse(vm.state.value.onlyMine)
        assertTrue(vm.state.value.canLimitToMine)

        vm.setOnlyMine(true)

        assertTrue(settings.onlyMine.value)
        assertTrue(vm.state.value.onlyMine)
        assertEquals(listOf("Für alle", "Hans' Aufgabe"), vm.state.value.due.filter { it.kind == DueKind.TASK }.mapNotNull { it.title }.sorted())
    }

    @Test
    fun `WA-03 a task of an apiary is filtered by that apiary and shows the apiary and the person in charge`() {
        val orchard = apiary("Obstwiese")
        apiaries.apiaries.value = listOf(orchard)
        val anna = person("Anna")
        persons.persons.value = listOf(anna)
        tasks.tasks.value = listOf(task("Durchsicht", "2026-11-05").copy(apiaryId = orchard.meta.id, personId = anna.meta.id))
        val vm = overview()

        vm.setApiary(orchard.meta.id)

        val row = vm.state.value.due.single { it.kind == DueKind.TASK }
        assertEquals(orchard.meta.id, row.apiaryId)
        assertEquals("Obstwiese", row.apiaryName)
        assertEquals("Anna", row.personName)
    }

    @Test
    fun `HV-30 a task of a container shows the container, or that it was deleted, as a single row`() {
        val eimer = HarvestContainer(testMeta(), "Eimer 1")
        containers.containers.value = listOf(eimer)
        val stir = task("Rühren", "2026-11-05").copy(containerId = eimer.meta.id)
        val bottle = task("Abfüllen", "2026-11-05").copy(containerId = java.util.UUID.randomUUID())
        tasks.tasks.value = listOf(stir, bottle)

        val rows = overview().state.value.due.filter { it.kind == DueKind.TASK }

        assertEquals(ContainerLabel("Eimer 1"), rows.single { it.taskId == stir.meta.id }.container)
        assertEquals(ContainerLabel(null), rows.single { it.taskId == bottle.meta.id }.container)
        assertEquals(listOf(null, null), rows.map { it.groupKey })
    }

    @Test
    fun `RM-40 an open out-wintering is listed with its colony and the assessment to open, and not with the simplified view`() {
        val open = assessment(linde, 2025, winteringIn = 9)
        assessments.assessments.value = listOf(open)
        val due = overview()

        val row = due.state.value.due.single { it.kind == DueKind.OUT_WINTERING }

        assertEquals("out-wintering/${open.meta.id}", row.key)
        assertEquals(LocalDate.parse("2026-03-01"), row.date)
        assertEquals(linde.meta.id, row.colonyId)
        assertEquals("Linde", row.colonyName)
        assertEquals(open.meta.id, row.assessmentId)
        assertEquals(2025, row.year)

        view.extended.value = false

        assertTrue(due.state.value.due.none { it.kind == DueKind.OUT_WINTERING })
    }

    @Test
    fun `RM-44 with the inspection reminders off, the overview lists no inspections but everything else`() {
        inspections.inspections.value = listOf(inspection(linde, "2026-10-20"))
        tasks.tasks.value = listOf(task("Gläser", "2026-11-05"))
        settings.inspectionReminders.value = false

        val state = overview().state.value

        assertEquals(listOf(DueKind.TASK), state.due.map { it.kind })
        assertFalse(state.inspectionReminders)
        assertTrue(overview().also { settings.inspectionReminders.value = true }.state.value.inspectionReminders)
    }

    @Test
    fun `RM-42 RM-43 skipping the due inspections counts like an inspection today, an inspection that is not due is left alone`() {
        val akazie = colony("Akazie").copy(inspectionIntervalDays = 7)
        colonies.colonies.value = listOf(linde, akazie)
        inspections.inspections.value = listOf(inspection(linde, "2026-10-20"), inspection(akazie, "2026-10-30"))
        val overview = overview()

        overview.skipInspections(listOf(linde.meta.id, akazie.meta.id))

        assertEquals(LocalDate.parse("2026-10-31"), colonies.colonies.value.single { it.meta.id == linde.meta.id }.inspectionSkippedOn)
        assertEquals(null, colonies.colonies.value.single { it.meta.id == akazie.meta.id }.inspectionSkippedOn)
        // Both next dates fall into the winter rest from 1 November (RM-41): the end of the rest.
        assertEquals(listOf(LocalDate.parse("2027-02-28"), LocalDate.parse("2027-02-28")), overview.state.value.due.map { it.date })
    }

    @Test
    fun `RM-45 switching the inspection reminders on again acknowledges what was due, the others keep their date`() {
        val akazie = colony("Akazie").copy(inspectionIntervalDays = 7)
        colonies.colonies.value = listOf(linde, akazie)
        inspections.inspections.value = listOf(inspection(linde, "2026-10-20"), inspection(akazie, "2026-10-30"))
        settings.inspectionReminders.value = false
        val overview = overview()

        overview.setInspectionReminders(true)

        assertTrue(settings.inspectionReminders.value)
        assertEquals(LocalDate.parse("2026-10-31"), colonies.colonies.value.single { it.meta.id == linde.meta.id }.inspectionSkippedOn)
        assertEquals(null, colonies.colonies.value.single { it.meta.id == akazie.meta.id }.inspectionSkippedOn)
        assertTrue(overview.state.value.due.none { it.date <= LocalDate.parse("2026-10-31") })
    }

    @Test
    fun `RM-44 switching the inspection reminders off only saves the switch`() {
        inspections.inspections.value = listOf(inspection(linde, "2026-10-20"))
        val overview = overview()

        overview.setInspectionReminders(false)

        assertFalse(settings.inspectionReminders.value)
        assertEquals(null, colonies.colonies.value.single().inspectionSkippedOn)
    }

    @Test
    fun `RM-46 RM-47 the look-ahead hides later items and says how many, today and overdue always stay`() {
        inspections.inspections.value = listOf(inspection(linde, "2026-10-20"))
        tasks.tasks.value = listOf(task("Überfällig", "2026-10-20"), task("Heute", "2026-10-31"), task("Bald", "2026-11-07"), task("Später", "2026-11-08"), task("März", "2027-03-10"))
        settings.dueAheadDays.value = 7

        val state = overview().state.value

        assertEquals(listOf("Überfällig", "Heute", "Bald"), state.due.filter { it.kind == DueKind.TASK }.map { it.title })
        assertEquals(2, state.hiddenAhead)
    }

    @Test
    fun `RM-46 without a limit all due items are shown, whatever lies ahead`() {
        tasks.tasks.value = listOf(task("März", "2027-03-10"))

        val state = overview().state.value

        assertEquals(listOf("März"), state.due.filter { it.kind == DueKind.TASK }.map { it.title })
        assertEquals(0, state.hiddenAhead)
    }

    @Test
    fun `RM-46 WA-16 the done tasks follow the chosen number of days`() {
        tasks.tasks.value = listOf(
            task("Vorgestern", "2026-10-20", doneAt = Instant.parse("2026-10-29T10:00:00Z")),
            task("Vor neun Tagen", "2026-10-20", doneAt = Instant.parse("2026-10-22T10:00:00Z")),
        )
        settings.doneDays.value = 7

        val state = overview().state.value

        assertEquals(listOf("Vorgestern"), state.done.map { it.title })
        assertTrue(state.moreDone)
    }

    @Test
    fun `RM-46 the display period is only saved on this device`() {
        val overview = overview()

        overview.setDueAheadDays(30)
        overview.setDoneDays(90)

        assertEquals(30, settings.dueAheadDays.value)
        assertEquals(90, settings.doneDays.value)
        assertEquals(30, overview.state.value.dueAheadDays)
        assertEquals(90, overview.state.value.doneDays)
    }

    @Test
    fun `CA-14 the filter by apiary is the one of the calendar, a choice made there holds here`() {
        val hang = apiary("Hang")
        val wald = apiary("Wald")
        val v1 = hive("V-1", apiaryId = hang.meta.id)
        val v2 = hive("V-2", apiaryId = wald.meta.id)
        val akazie = colony("Akazie").copy(inspectionIntervalDays = 7)
        apiaries.apiaries.value = listOf(hang, wald)
        hives.hives.value = listOf(v1, v2)
        colonies.colonies.value = listOf(linde, akazie)
        colonies.placements.value = listOf(placement(linde, v1, "2026-04-01"), placement(akazie, v2, "2026-04-01"))
        inspections.inspections.value = listOf(inspection(linde, "2026-10-24"), inspection(akazie, "2026-10-24"))
        val overview = overview()
        assertEquals(2, overview.state.value.due.size)

        filter.setApiary(wald.meta.id)

        assertEquals(wald.meta.id, overview.state.value.apiaryId)
        assertEquals(listOf("Akazie"), overview.state.value.due.map { it.title })

        overview.setApiary(null)
        assertEquals(null, filter.apiaryId.value)
    }
}
