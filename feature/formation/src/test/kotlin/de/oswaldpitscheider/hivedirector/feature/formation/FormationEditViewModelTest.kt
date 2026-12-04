package de.oswaldpitscheider.hivedirector.feature.formation

import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypeChoice
import de.oswaldpitscheider.hivedirector.core.model.repository.MergeQueen
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeOwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeQueenRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.calculation.FollowUpTask
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.queen
import de.oswaldpitscheider.hivedirector.core.testing.queenAssignment
import de.oswaldpitscheider.hivedirector.core.model.HivesInRearing
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.testing.FakeRearingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeViewMode
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

// CF-02, CF-04, CF-05, CF-06: the form of a colony formation.
class FormationEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val formations = FakeColonyFormationRepository()
    private val colonies = FakeColonyRepository()
    private val hives = FakeHiveRepository()
    private val apiaries = FakeApiaryRepository()
    private val ownTypes = FakeOwnHiveTypeRepository()
    private val typeSettings = FakeHiveTypeSettingRepository()
    private val queens = FakeQueenRepository()
    private val settings = FakeSettingsRepository()
    private val rearing = FakeRearingRepository()
    private val view = FakeViewMode()
    private val inRearing = HivesInRearing(rearing, FakeTaskRepository(), view, TEST_CLOCK, TEST_ZONE)
    private val titles = FollowUpTitles { task, colony -> "${task.name} $colony" }

    private val stand = apiary("Hang")
    private val other = apiary("Wiese")
    private val linde = colony("Linde")
    private val akazie = colony("Akazie")
    private val dead = colony("Tot", ColonyStatus.DEAD)
    private val lindeHive = hive("D-1", apiaryId = stand.meta.id)

    init {
        apiaries.apiaries.value = listOf(stand, other)
        colonies.colonies.value = listOf(linde, akazie, dead)
        hives.hives.value = listOf(lindeHive)
        colonies.placements.value = listOf(placement(linde, lindeHive, "2026-05-01"))
    }

    private fun viewModel(motherId: UUID? = null) =
        FormationEditViewModel(motherId, formations, colonies, hives, apiaries, ownTypes, typeSettings, queens, settings, titles, inRearing, rearing, view, TEST_CLOCK, TEST_ZONE)

    private fun FormationEditViewModel.change(block: FormationForm.() -> FormationForm) = update(state.value.form.block())

    @Test
    fun `CF-02 the form opens with the mother colony of the colony it was opened from, or without one`() {
        assertEquals(linde.meta.id, viewModel(linde.meta.id).state.value.form.motherId)
        assertNull(viewModel().state.value.form.motherId)
        assertEquals(TODAY, viewModel().state.value.form.date)
        assertEquals(FormationKind.BROOD_SPLIT, viewModel().state.value.form.kind)
    }

    @Test
    fun `CF-04 CF-02 the mother colony is chosen from the active colonies`() {
        assertEquals(setOf(linde.meta.id, akazie.meta.id), viewModel().state.value.mothers.map { it.id }.toSet())
    }

    @Test
    fun `CF-04 each kind asks for its own fields`() {
        val form = viewModel()

        form.change { copy(kind = FormationKind.BROOD_SPLIT) }
        assertTrue(form.state.value.asksMother && form.state.value.requiresMother && form.state.value.asksFrames && !form.state.value.asksSource)
        form.change { copy(kind = FormationKind.SWARM_CAUGHT) }
        assertTrue(form.state.value.asksMother && !form.state.value.requiresMother && !form.state.value.asksFrames && !form.state.value.asksSource)
        form.change { copy(kind = FormationKind.PURCHASED) }
        assertTrue(!form.state.value.asksMother && !form.state.value.asksFrames && form.state.value.asksSource)
        form.change { copy(kind = FormationKind.PACKAGE) }
        assertTrue(!form.state.value.asksMother && form.state.value.asksSource)
    }

    @Test
    fun `CF-04 CF-05 a split from a colony goes with its combs into a new hive and is saved`() {
        val form = viewModel(linde.meta.id)
        form.change { copy(broodFrames = "3", foodFrames = "2", colonyName = "Ableger 1", hiveMode = HiveMode.NEW, newHiveNumber = "N-1", notes = "stark") }

        form.save()

        assertTrue(form.state.value.closed)
        val request = formations.requests.single()
        assertEquals(FormationKind.BROOD_SPLIT, request.formation.kind)
        assertEquals(TODAY, request.formation.date)
        assertEquals(linde.meta.id, request.formation.motherColonyId)
        assertEquals(3, request.formation.broodFrames)
        assertEquals(2, request.formation.foodFrames)
        assertEquals("stark", request.formation.notes)
        assertEquals("Ableger 1", request.colonyName)
        val hive = (request.hive as de.oswaldpitscheider.hivedirector.core.model.repository.FormationHive.New).input
        assertEquals("N-1", hive.number)
        assertEquals(stand.meta.id, hive.apiaryId)
        assertEquals(HiveType.NUCLEUS_BOX, hive.type)
    }

    @Test
    fun `CF-05 a new hive proposes the apiary of the mother colony and a nucleus box for a split, no type otherwise`() {
        val form = viewModel(linde.meta.id)
        assertEquals(stand.meta.id, form.state.value.form.newHiveApiaryId)
        assertEquals(HiveTypeChoice.Predefined(HiveType.NUCLEUS_BOX, null), form.state.value.form.newHiveType)

        form.change { copy(kind = FormationKind.SWARM_CAUGHT) }
        assertEquals(HiveTypeChoice.None, form.state.value.form.newHiveType)
        form.change { copy(kind = FormationKind.ARTIFICIAL_SWARM) }
        assertEquals(HiveTypeChoice.Predefined(HiveType.NUCLEUS_BOX, null), form.state.value.form.newHiveType)
    }

    @Test
    fun `CF-05 only hives without an open placement can be chosen, and a hive is needed`() {
        val free = hive("F-1", apiaryId = stand.meta.id)
        val retired = hive("R-1", status = de.oswaldpitscheider.hivedirector.core.model.HiveStatus.RETIRED)
        hives.hives.value = listOf(lindeHive, free, retired)
        val form = viewModel(linde.meta.id)
        assertEquals(listOf(free.meta.id), form.state.value.freeHives.map { it.id })

        form.change { copy(hiveMode = HiveMode.EXISTING) }
        form.save()
        assertEquals(ValidationError.FORMATION_HIVE_MISSING, form.state.value.errors[FormationField.HIVE])
        assertTrue(formations.requests.isEmpty())

        form.change { copy(hiveId = free.meta.id) }
        form.save()
        assertTrue(form.state.value.closed)
        assertEquals(free.meta.id, (formations.requests.single().hive as de.oswaldpitscheider.hivedirector.core.model.repository.FormationHive.Existing).hiveId)
    }

    @Test
    fun `CF-05 a new hive needs its number`() {
        val form = viewModel(linde.meta.id)
        form.change { copy(hiveMode = HiveMode.NEW, newHiveNumber = " ") }

        form.save()

        assertEquals(ValidationError.HIVE_NUMBER_MISSING, form.state.value.errors[FormationField.HIVE_NUMBER])
        assertTrue(formations.requests.isEmpty())
    }

    @Test
    fun `CF-04 a split without its mother colony and a date in the future show their error at the field`() {
        val form = viewModel()
        form.change { copy(hiveMode = HiveMode.NEW, newHiveNumber = "N-1", date = LocalDate.parse("2099-01-01")) }

        form.save()

        assertEquals(ValidationError.DATE_IN_FUTURE, form.state.value.errors[FormationField.DATE])
        form.change { copy(date = TODAY) }
        form.save()
        assertEquals(ValidationError.FORMATION_MOTHER_MISSING, form.state.value.errors[FormationField.MOTHER])
        assertFalse(form.state.value.closed)
    }

    @Test
    fun `CF-04 a number that is no number is shown at the combs and the source of a purchase is kept`() {
        val form = viewModel(linde.meta.id)
        form.change { copy(broodFrames = "abc", hiveMode = HiveMode.NEW, newHiveNumber = "N-1") }
        form.save()
        assertEquals(ValidationError.NUMBER_INVALID_FORMAT, form.state.value.errors[FormationField.FRAMES])

        form.change { copy(kind = FormationKind.PURCHASED, source = " Imker Huber ", broodFrames = "") }
        form.save()

        assertTrue(form.state.value.closed)
        assertEquals("Imker Huber", formations.formations.value.single().source)
        assertNull(formations.requests.single().formation.motherColonyId)
    }

    @Test
    fun `CF-06 only queens without an open assignment are offered`() {
        val assigned = queen(2025, "A")
        val free = queen(2026, "B")
        val dead = queen(2024, "C", status = de.oswaldpitscheider.hivedirector.core.model.QueenStatus.DEAD)
        queens.queens.value = listOf(assigned, free, dead)
        queens.assignments.value = listOf(queenAssignment(assigned, linde, "2026-05-01"))

        assertEquals(listOf(free.meta.id), viewModel().state.value.freeQueens.map { it.id })
    }

    @Test
    fun `CF-06 a queen of the list is given and assigned by the formation, a cell and none name nobody`() {
        val free = queen(2026, "B")
        queens.queens.value = listOf(free)
        val form = viewModel(linde.meta.id)
        form.change { copy(hiveMode = HiveMode.NEW, newHiveNumber = "N-1", queenGiven = QueenGiven.QUEEN, queenId = free.meta.id) }

        form.save()

        assertEquals(QueenGiven.QUEEN, formations.requests.single().formation.queenGiven)
        assertEquals(free.meta.id, formations.requests.single().formation.queenId)
        assertNull(formations.requests.single().newQueen)
    }

    @Test
    fun `CF-06 a new queen is made from year and number, and a given queen without a choice shows an error`() {
        val form = viewModel(linde.meta.id)
        form.change { copy(hiveMode = HiveMode.NEW, newHiveNumber = "N-1", queenGiven = QueenGiven.QUEEN) }
        form.save()
        assertEquals(ValidationError.FORMATION_QUEEN_MISSING, form.state.value.errors[FormationField.QUEEN])
        assertTrue(formations.requests.isEmpty())

        form.change { copy(newQueen = true, newQueenYear = "2026", newQueenNumber = "BZ 5") }
        form.save()

        assertTrue(form.state.value.closed)
        val made = formations.requests.single().newQueen!!
        assertEquals(2026, made.year)
        assertEquals("BZ 5", made.studbookNumber)
    }

    @Test
    fun `CF-06 a cell is chosen without a queen`() {
        val form = viewModel(linde.meta.id)
        form.change { copy(hiveMode = HiveMode.NEW, newHiveNumber = "N-1", queenGiven = QueenGiven.CELL, queenId = UUID.randomUUID()) }

        form.save()

        assertEquals(QueenGiven.CELL, formations.requests.single().formation.queenGiven)
        assertNull(formations.requests.single().formation.queenId)
    }

    // CF-08: the merge variant of the form.

    @Test
    fun `CF-08 a merge asks for the colony that stays and the colony merged in and for nothing of a new colony`() {
        val form = viewModel(linde.meta.id)

        form.change { copy(kind = FormationKind.MERGE) }

        assertTrue(form.state.value.isMerge)
        assertFalse(form.state.value.asksFrames || form.state.value.asksSource || form.state.value.asksHive || form.state.value.asksQueen)
        assertEquals(linde.meta.id, form.state.value.form.stayingId)
        assertEquals(setOf(akazie.meta.id), form.state.value.mergeable.map { it.id }.toSet().minus(linde.meta.id))
    }

    @Test
    fun `CF-08 the queen that continues is preselected when only one colony has a queen, and asked when both have one`() {
        val qa = queen(2025, "QA")
        val qb = queen(2026, "QB")
        queens.queens.value = listOf(qa, qb)
        queens.assignments.value = listOf(queenAssignment(qa, linde, "2026-01-01"), queenAssignment(qb, akazie, "2026-01-01"))
        val form = viewModel(linde.meta.id)
        form.change { copy(kind = FormationKind.MERGE, motherId = akazie.meta.id) }

        assertTrue(form.state.value.asksMergeQueen)
        assertEquals("QA", form.state.value.stayingQueen?.number)
        assertEquals("QB", form.state.value.mergedQueen?.number)

        queens.assignments.value = listOf(queenAssignment(qb, akazie, "2026-01-01"))
        assertEquals(MergeQueen.OF_MERGED, form.state.value.form.mergeQueen)
        assertFalse(form.state.value.asksMergeQueen)
    }

    @Test
    fun `CF-08 a merge is saved with the colony that stays, the colony merged in and the queen that continues`() {
        val qa = queen(2025, "QA")
        val qb = queen(2026, "QB")
        queens.queens.value = listOf(qa, qb)
        queens.assignments.value = listOf(queenAssignment(qa, linde, "2026-01-01"), queenAssignment(qb, akazie, "2026-01-01"))
        val form = viewModel(linde.meta.id)
        form.change { copy(kind = FormationKind.MERGE, motherId = akazie.meta.id, mergeQueen = MergeQueen.OF_MERGED, notes = "schwach") }

        form.save()

        assertTrue(form.state.value.closed)
        val request = formations.mergeRequests.single()
        assertEquals(linde.meta.id, request.stayingColonyId)
        assertEquals(akazie.meta.id, request.formation.motherColonyId)
        assertEquals(MergeQueen.OF_MERGED, request.continues)
        assertEquals("schwach", request.formation.notes)
        assertTrue(formations.requests.isEmpty())
    }

    @Test
    fun `CF-08 the same colony twice and a missing colony show their error at the field`() {
        val form = viewModel(linde.meta.id)
        form.change { copy(kind = FormationKind.MERGE) }
        assertNull(form.state.value.form.motherId)
        form.change { copy(motherId = linde.meta.id) }
        form.save()
        assertEquals(ValidationError.FORMATION_MERGE_SAME_COLONY, form.state.value.errors[FormationField.MOTHER])

        form.change { copy(motherId = null) }
        form.save()
        assertEquals(ValidationError.FORMATION_MOTHER_MISSING, form.state.value.errors[FormationField.MOTHER])
        assertTrue(formations.mergeRequests.isEmpty())
    }

    @Test
    fun `CF-14 a split makes its tasks for the colony, dated from the formation, for the person of this device`() {
        val person = UUID.randomUUID()
        settings.myPerson.value = person
        val form = viewModel(linde.meta.id)
        form.change { copy(date = LocalDate.parse("2026-06-10"), colonyName = "Ableger", newHiveNumber = "N-1", queenGiven = QueenGiven.CELL) }

        form.save()

        val tasks = formations.requests.single().followUps
        assertEquals(listOf("QUEEN_HATCHED Ableger", "LOOK_FOR_EGGS Ableger"), tasks.map { it.title })
        assertEquals(listOf(LocalDate.parse("2026-06-22"), LocalDate.parse("2026-07-08")), tasks.map { it.dueDate })
        assertEquals(setOf(person), tasks.map { it.personId }.toSet())
    }

    @Test
    fun `CF-14 a colony without a name is named by its new hive`() {
        val form = viewModel(linde.meta.id)
        form.change { copy(newHiveNumber = "N-7") }

        form.save()

        assertEquals("QUEEN_CELLS N-7", formations.requests.single().followUps.first().title)
    }

    @Test
    fun `CF-14 without the switch no task is made`() {
        val form = viewModel(linde.meta.id)
        assertTrue(form.state.value.form.followUps)
        form.change { copy(newHiveNumber = "N-1", followUps = false) }

        form.save()

        assertTrue(formations.requests.single().followUps.isEmpty())
    }

    @Test
    fun `CF-14 a merge makes its task for the colony that stays`() {
        val form = viewModel(linde.meta.id)
        form.change { copy(kind = FormationKind.MERGE, motherId = akazie.meta.id) }

        form.save()

        val task = formations.mergeRequests.single().followUps.single()
        assertEquals("MERGED_COLONY Linde", task.title)
        assertEquals(TODAY.plusDays(7), task.dueDate)
        assertEquals(FollowUpTask.MERGED_COLONY.name + " Linde", task.title)
    }

    @Test
    fun `RS-33 an empty hive that is a mating nuc of a running series says so and can still be chosen`() {
        val box = hive("BK-1", type = HiveType.MATING_NUC)
        hives.hives.value = listOf(lindeHive, box)
        val series = RearingSeries(testMeta(), "2026-1", TODAY)
        rearing.series.value = listOf(series)
        rearing.cells.value = listOf(RearingCell(testMeta(), series.meta.id, hiveId = box.meta.id))

        val viewModel = viewModel(linde.meta.id)
        viewModel.change { copy(hiveMode = HiveMode.EXISTING, hiveId = box.meta.id) }

        assertEquals(listOf("2026-1"), viewModel.state.value.freeHives.map { it.matingNucOf })
        viewModel.save()
        assertTrue(viewModel.state.value.closed)
    }

    @Test
    fun `RS-32 a formation with a queen cell can name a rearing series, newest first`() {
        val older = RearingSeries(testMeta(), "2026-1", LocalDate.of(2026, 5, 1))
        val newer = RearingSeries(testMeta(), "2026-2", LocalDate.of(2026, 6, 1))
        rearing.series.value = listOf(older, newer)
        val viewModel = viewModel()
        assertFalse(viewModel.state.value.asksSeries)

        viewModel.update(viewModel.state.value.form.copy(kind = FormationKind.PURCHASED, queenGiven = QueenGiven.CELL, newHiveNumber = "7"))
        assertTrue(viewModel.state.value.asksSeries)
        assertEquals(listOf("2026-2", "2026-1"), viewModel.state.value.series.map { it.name })
        viewModel.update(viewModel.state.value.form.copy(rearingSeriesId = older.meta.id))
        viewModel.save()

        assertEquals(older.meta.id, formations.requests.single().formation.rearingSeriesId)
    }

    @Test
    fun `RS-32 RS-20 without a queen cell no series is kept, and the simple view asks for none`() {
        val series = RearingSeries(testMeta(), "2026-1", LocalDate.of(2026, 5, 1))
        rearing.series.value = listOf(series)
        view.extended.value = false
        val viewModel = viewModel()
        viewModel.update(viewModel.state.value.form.copy(kind = FormationKind.PURCHASED, queenGiven = QueenGiven.CELL, newHiveNumber = "7"))
        assertFalse(viewModel.state.value.asksSeries)

        view.extended.value = true
        viewModel.update(viewModel.state.value.form.copy(queenGiven = QueenGiven.NONE, rearingSeriesId = series.meta.id))
        viewModel.save()

        assertNull(formations.requests.single().formation.rearingSeriesId)
    }
}
