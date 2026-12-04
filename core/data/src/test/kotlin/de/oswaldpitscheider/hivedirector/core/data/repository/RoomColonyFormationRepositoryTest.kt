package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.repository.MergeQueen
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyMergeRequest
import de.oswaldpitscheider.hivedirector.core.model.QueenStatus
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.QueenGiven
import de.oswaldpitscheider.hivedirector.core.model.repository.FormationFollowUp
import de.oswaldpitscheider.hivedirector.core.model.repository.FormationHive
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.FormedColony
import de.oswaldpitscheider.hivedirector.core.model.repository.Placing
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyFormationInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.QueenInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

// CF-03, CF-05 to CF-07, CF-09, CF-11, CF-13: formations in the database, all or nothing.
@RunWith(AndroidJUnit4::class)
class RoomColonyFormationRepositoryTest : DatabaseTest() {

    private val formations by lazy { RoomColonyFormationRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val hives by lazy { RoomHiveRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val queens by lazy { RoomQueenRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val tasks by lazy { RoomTaskRepository(db, clock, ids, devices) }
    private val apiaries by lazy { RoomApiaryRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val day = LocalDate.parse("2026-06-10")

    private suspend fun mother(): Colony = (colonies.create(ColonyInput("Mutter")) as WriteResult.Saved).value

    private suspend fun apiary() = (apiaries.create(de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput("Stand")) as WriteResult.Saved).value

    private fun split(mother: Colony, queenGiven: QueenGiven = QueenGiven.NONE, queenId: UUID? = null) =
        ColonyFormationInput(FormationKind.BROOD_SPLIT, day, mother.meta.id, broodFrames = 3, foodFrames = 2, queenGiven = queenGiven, queenId = queenId)

    private suspend fun formed(result: WriteResult<FormedColony>): FormedColony = (result as WriteResult.Saved).value

    @Test
    fun `CF-07 CF-05 a split in a new hive makes colony, hive, placement, formation and tasks in one step`() = runTest {
        val m = mother()
        val stand = apiary()

        val made = formed(
            formations.form(
                ColonyFormationRequest(
                    formation = split(m),
                    colonyName = "Ableger 1",
                    hive = FormationHive.New(HiveInput(number = "N-1", apiaryId = stand.meta.id)),
                    followUps = listOf(FormationFollowUp("Check the queen cells", day.plusDays(9)), FormationFollowUp("Look for eggs", day.plusDays(35))),
                ),
            ),
        )

        assertEquals("Ableger 1", made.colony.name)
        assertEquals(ColonyOrigin.SPLIT, made.colony.origin)
        assertEquals(made.colony.meta.id, made.formation.colonyId)
        assertEquals(m.meta.id, made.formation.motherColonyId)
        val hive = hives.observeAll().first().single { it.number.value == "N-1" }
        val placement = colonies.observeAllPlacements().first().single { it.colonyId == made.colony.meta.id }
        assertEquals(hive.meta.id, placement.hiveId)
        assertEquals(day, placement.from)
        assertNull(placement.to)
        assertEquals(listOf("Check the queen cells", "Look for eggs"), tasks.observeOpen().first().map { it.title }.sorted())
        assertEquals(setOf(made.colony.meta.id), tasks.observeOpen().first().map { it.colonyId }.toSet())
        assertEquals(listOf(made.formation), formations.observeAll().first())
        assertEquals(listOf(made.formation), formations.observeOfColony(made.colony.meta.id).first())
    }

    @Test
    fun `CF-05 the new colony goes into an existing hive without an open placement`() = runTest {
        val m = mother()
        val stand = apiary()
        val empty = (hives.create(HiveInput(number = "E-1", apiaryId = stand.meta.id)) as WriteResult.Saved).value

        val made = formed(formations.form(ColonyFormationRequest(split(m), hive = FormationHive.Existing(empty.meta.id))))

        assertEquals(empty.meta.id, colonies.observeAllPlacements().first().single { it.colonyId == made.colony.meta.id }.hiveId)
    }

    @Test
    fun `CF-07 the mother colony stays as it was`() = runTest {
        val m = mother()
        val stand = apiary()
        val hive = (hives.create(HiveInput(number = "M-1", apiaryId = stand.meta.id)) as WriteResult.Saved).value
        colonies.place(m.meta.id, Placing(hive.meta.id, day.minusDays(30)))
        val before = colonies.observeAll().first().single { it.meta.id == m.meta.id }
        val placementsBefore = colonies.observeAllPlacements().first().filter { it.colonyId == m.meta.id }

        formed(formations.form(ColonyFormationRequest(split(m), hive = FormationHive.New(HiveInput(number = "N-2", apiaryId = stand.meta.id)))))

        assertEquals(before, colonies.observeAll().first().single { it.meta.id == m.meta.id })
        assertEquals(placementsBefore, colonies.observeAllPlacements().first().filter { it.colonyId == m.meta.id })
    }

    @Test
    fun `CF-03 the origin follows the kind and a purchase keeps its source as the notes of the origin`() = runTest {
        val bought = formed(
            formations.form(ColonyFormationRequest(ColonyFormationInput(FormationKind.PURCHASED, day, source = "Imker Huber"))),
        )
        val swarm = formed(formations.form(ColonyFormationRequest(ColonyFormationInput(FormationKind.SWARM_CAUGHT, day))))

        assertEquals(ColonyOrigin.PURCHASED, bought.colony.origin)
        assertEquals("Imker Huber", bought.colony.originNotes)
        assertEquals(ColonyOrigin.SWARM, swarm.colony.origin)
        assertNull(swarm.colony.originNotes)
    }

    @Test
    fun `CF-06 a given queen from the list is assigned to the new colony from the date`() = runTest {
        val m = mother()
        val queen = (queens.create(QueenInput(year = 2026)) as WriteResult.Saved).value

        val made = formed(formations.form(ColonyFormationRequest(split(m, QueenGiven.QUEEN, queen.meta.id))))

        val assignment = queens.observeAssignments().first().single { it.queenId == queen.meta.id }
        assertEquals(made.colony.meta.id, assignment.colonyId)
        assertEquals(day, assignment.from)
        assertEquals(queen.meta.id, made.formation.queenId)
    }

    @Test
    fun `CF-06 a new queen made in the step is assigned too, and a cell or none assigns nobody`() = runTest {
        val m = mother()

        val withNew = formed(formations.form(ColonyFormationRequest(split(m, QueenGiven.QUEEN), newQueen = QueenInput(year = 2026, studbookNumber = "BZ 9"))))
        val withCell = formed(formations.form(ColonyFormationRequest(split(m, QueenGiven.CELL))))

        val made = queens.observeAll().first().single { it.studbookNumber == "BZ 9" }
        assertEquals(made.meta.id, withNew.formation.queenId)
        assertEquals(listOf(withNew.colony.meta.id), queens.observeAssignments().first().map { it.colonyId })
        assertNull(withCell.formation.queenId)
    }

    @Test
    fun `CF-06 a given queen without a queen is rejected and nothing is saved`() = runTest {
        val m = mother()

        val result = formations.form(ColonyFormationRequest(split(m, QueenGiven.QUEEN)))

        assertEquals(WriteResult.Rejected(setOf(ValidationError.FORMATION_QUEEN_MISSING)), result)
        assertEquals(1, colonies.observeAll().first().size)
        assertTrue(formations.observeAll().first().isEmpty())
    }

    @Test
    fun `CF-07 a rejected part rolls everything back, colony, queen and tasks included`() = runTest {
        val m = mother()
        val stand = apiary()
        hives.create(HiveInput(number = "N-3", apiaryId = stand.meta.id))

        val result = formations.form(
            ColonyFormationRequest(
                formation = split(m, QueenGiven.QUEEN),
                newQueen = QueenInput(year = 2026, studbookNumber = "BZ 7"),
                // The number is taken: the hive is rejected after the colony and the queen could have been written.
                hive = FormationHive.New(HiveInput(number = "N-3", apiaryId = stand.meta.id)),
                followUps = listOf(FormationFollowUp("Look for eggs", day.plusDays(14))),
            ),
        )

        assertEquals(WriteResult.Rejected(setOf(ValidationError.HIVE_NUMBER_TAKEN)), result)
        assertEquals(listOf(m.meta.id), colonies.observeAll().first().map { it.meta.id })
        assertTrue(queens.observeAll().first().isEmpty())
        assertTrue(tasks.observeOpen().first().isEmpty())
        assertTrue(formations.observeAll().first().isEmpty())
    }

    @Test
    fun `CF-07 a hive that is not free is rejected, and so is a mother colony that is not there or an invalid formation`() = runTest {
        val m = mother()
        val stand = apiary()
        val taken = (hives.create(HiveInput(number = "T-1", apiaryId = stand.meta.id)) as WriteResult.Saved).value
        colonies.place(m.meta.id, Placing(taken.meta.id, day.minusDays(5)))

        val occupied = formations.form(ColonyFormationRequest(split(m), hive = FormationHive.Existing(taken.meta.id)))
        val ghost = formations.form(ColonyFormationRequest(ColonyFormationInput(FormationKind.BROOD_SPLIT, day, UUID.randomUUID())))
        val future = formations.form(ColonyFormationRequest(split(m).copy(date = LocalDate.parse("2099-01-01"))))

        assertEquals(WriteResult.Rejected(setOf(ValidationError.HIVE_OCCUPIED)), occupied)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND)), ghost)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), future)
        assertEquals(1, colonies.observeAll().first().size)
    }

    @Test
    fun `CF-07 a merge is not formed here`() = runTest {
        val m = mother()

        val result = formations.form(ColonyFormationRequest(ColonyFormationInput(FormationKind.MERGE, day, m.meta.id)))

        assertEquals(WriteResult.Rejected(setOf(ValidationError.FORMATION_KIND_IS_MERGE)), result)
    }

    @Test
    fun `CF-11 deleting the new colony deletes its formations, deleting the mother keeps them`() = runTest {
        val m = mother()
        val first = formed(formations.form(ColonyFormationRequest(split(m))))
        val second = formed(formations.form(ColonyFormationRequest(split(m))))

        colonies.delete(m.meta.id)
        assertEquals(setOf(first.formation.meta.id, second.formation.meta.id), formations.observeAll().first().map { it.meta.id }.toSet())

        colonies.delete(first.colony.meta.id)
        assertEquals(listOf(second.formation.meta.id), formations.observeAll().first().map { it.meta.id })
    }

    @Test
    fun `CF-13 CF-11 a formation changes its date, combs, source and notes, keeps kind, mother and queen, and a deletion keeps the colony`() = runTest {
        val m = mother()
        val made = formed(formations.form(ColonyFormationRequest(split(m).copy(notes = "first"))))
        later()

        val changed = (
            formations.update(
                made.formation.meta.id,
                ColonyFormationInput(FormationKind.PURCHASED, day.minusDays(1), UUID.randomUUID(), broodFrames = 5, foodFrames = 4, notes = "second"),
            ) as WriteResult.Saved
            ).value

        assertEquals(2, changed.meta.version)
        assertEquals(day.minusDays(1), changed.date)
        assertEquals(5, changed.broodFrames)
        assertEquals("second", changed.notes)
        assertEquals(FormationKind.BROOD_SPLIT, changed.kind)
        assertEquals(m.meta.id, changed.motherColonyId)
        assertEquals(changed, formations.observe(made.formation.meta.id).first())

        assertTrue(formations.delete(made.formation.meta.id) is WriteResult.Saved)
        assertNull(formations.observe(made.formation.meta.id).first())
        assertTrue(colonies.observeAll().first().any { it.meta.id == made.colony.meta.id })
        assertEquals(WriteResult.NotFound, formations.delete(made.formation.meta.id))
        assertEquals(WriteResult.NotFound, formations.update(made.formation.meta.id, split(m)))
    }

    // CF-08: merging two colonies.

    private class Pair2(val staying: Colony, val merged: Colony, val stayingQueen: de.oswaldpitscheider.hivedirector.core.model.Queen?, val mergedQueen: de.oswaldpitscheider.hivedirector.core.model.Queen?)

    private suspend fun twoColonies(stayingQueen: Boolean = true, mergedQueen: Boolean = true, tag: String = ""): Pair2 {
        val stand = apiary()
        val a = (colonies.create(ColonyInput("Bleibt")) as WriteResult.Saved).value
        val b = (colonies.create(ColonyInput("Geht")) as WriteResult.Saved).value
        val hiveA = (hives.create(HiveInput(number = "A-1$tag", apiaryId = stand.meta.id)) as WriteResult.Saved).value
        val hiveB = (hives.create(HiveInput(number = "B-1$tag", apiaryId = stand.meta.id)) as WriteResult.Saved).value
        colonies.place(a.meta.id, Placing(hiveA.meta.id, day.minusDays(60)))
        colonies.place(b.meta.id, Placing(hiveB.meta.id, day.minusDays(60)))
        val qa = if (stayingQueen) (queens.create(QueenInput(year = 2025, studbookNumber = "QA$tag"), de.oswaldpitscheider.hivedirector.core.model.repository.QueenPlacing(a.meta.id, day.minusDays(50))) as WriteResult.Saved).value else null
        val qb = if (mergedQueen) (queens.create(QueenInput(year = 2026, studbookNumber = "QB$tag"), de.oswaldpitscheider.hivedirector.core.model.repository.QueenPlacing(b.meta.id, day.minusDays(50))) as WriteResult.Saved).value else null
        return Pair2(a, b, qa, qb)
    }

    private fun mergeOf(c: Pair2, continues: MergeQueen, date: LocalDate = day) =
        ColonyMergeRequest(ColonyFormationInput(FormationKind.MERGE, date, c.merged.meta.id, notes = "zu schwach"), c.staying.meta.id, continues)

    @Test
    fun `CF-08 the queen of the merged colony continues, she heads the colony that stays and the other queen is replaced`() = runTest {
        val c = twoColonies()

        val saved = (formations.merge(mergeOf(c, MergeQueen.OF_MERGED)) as WriteResult.Saved).value

        assertEquals(FormationKind.MERGE, saved.kind)
        assertEquals(c.staying.meta.id, saved.colonyId)
        assertEquals(c.merged.meta.id, saved.motherColonyId)
        assertEquals(QueenGiven.QUEEN, saved.queenGiven)
        assertEquals(c.mergedQueen!!.meta.id, saved.queenId)
        assertEquals("zu schwach", saved.notes)
        assertEquals(ColonyStatus.MERGED, colonies.observeAll().first().single { it.meta.id == c.merged.meta.id }.status)
        assertTrue(colonies.observeAllPlacements().first().filter { it.colonyId == c.merged.meta.id }.all { it.to != null })
        assertTrue(colonies.observeAllPlacements().first().any { it.colonyId == c.staying.meta.id && it.to == null })
        val open = queens.observeAssignments().first().filter { it.to == null }
        assertEquals(listOf(c.staying.meta.id to c.mergedQueen.meta.id), open.map { it.colonyId to it.queenId })
        assertEquals(QueenStatus.REPLACED, queens.observeAll().first().single { it.meta.id == c.stayingQueen!!.meta.id }.status)
        assertEquals(QueenStatus.ACTIVE, queens.observeAll().first().single { it.meta.id == c.mergedQueen.meta.id }.status)
        assertEquals(listOf(saved), formations.observeOfColony(c.staying.meta.id).first())
    }

    @Test
    fun `CF-08 the queen of the colony that stays continues and the queen of the merged colony is replaced`() = runTest {
        val c = twoColonies()

        val saved = (formations.merge(mergeOf(c, MergeQueen.OF_STAYING)) as WriteResult.Saved).value

        assertEquals(c.stayingQueen!!.meta.id, saved.queenId)
        val open = queens.observeAssignments().first().filter { it.to == null }
        assertEquals(listOf(c.staying.meta.id to c.stayingQueen.meta.id), open.map { it.colonyId to it.queenId })
        assertEquals(QueenStatus.REPLACED, queens.observeAll().first().single { it.meta.id == c.mergedQueen!!.meta.id }.status)
        assertEquals(ColonyStatus.MERGED, colonies.observeAll().first().single { it.meta.id == c.merged.meta.id }.status)
    }

    @Test
    fun `CF-08 colonies without a queen are merged without one, and a lone queen of the merged colony moves over`() = runTest {
        val none = twoColonies(stayingQueen = false, mergedQueen = false)
        val noneSaved = (formations.merge(mergeOf(none, MergeQueen.OF_STAYING)) as WriteResult.Saved).value
        assertEquals(QueenGiven.NONE, noneSaved.queenGiven)
        assertNull(noneSaved.queenId)

        val lone = twoColonies(stayingQueen = false, mergedQueen = true, tag = "2")
        val loneSaved = (formations.merge(mergeOf(lone, MergeQueen.OF_MERGED)) as WriteResult.Saved).value
        assertEquals(lone.mergedQueen!!.meta.id, loneSaved.queenId)
        assertTrue(queens.observeAssignments().first().any { it.queenId == lone.mergedQueen.meta.id && it.colonyId == lone.staying.meta.id && it.to == null })
    }

    @Test
    fun `CF-08 the same colony twice, a colony that is not active or not there and a future date are rejected and nothing changes`() = runTest {
        val c = twoColonies()
        val before = colonies.observeAll().first()

        val same = formations.merge(ColonyMergeRequest(ColonyFormationInput(FormationKind.MERGE, day, c.staying.meta.id), c.staying.meta.id, MergeQueen.OF_STAYING))
        val ghost = formations.merge(ColonyMergeRequest(ColonyFormationInput(FormationKind.MERGE, day, UUID.randomUUID()), c.staying.meta.id, MergeQueen.OF_STAYING))
        val future = formations.merge(mergeOf(c, MergeQueen.OF_MERGED, LocalDate.parse("2099-01-01")))
        val notMerge = formations.merge(ColonyMergeRequest(ColonyFormationInput(FormationKind.BROOD_SPLIT, day, c.merged.meta.id), c.staying.meta.id, MergeQueen.OF_STAYING))
        colonies.update(c.merged.meta.id, ColonyInput("Geht", status = ColonyStatus.DEAD))
        val inactive = formations.merge(mergeOf(c, MergeQueen.OF_MERGED))

        assertEquals(WriteResult.Rejected(setOf(ValidationError.FORMATION_MERGE_SAME_COLONY)), same)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND)), ghost)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), future)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.FORMATION_KIND_NOT_MERGE)), notMerge)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_ACTIVE)), inactive)
        assertTrue(formations.observeAll().first().isEmpty())
        assertEquals(before.map { it.meta.id }, colonies.observeAll().first().map { it.meta.id })
        assertEquals(2, queens.observeAssignments().first().count { it.to == null })
    }

    @Test
    fun `CF-14 a merge makes its follow-up tasks for the colony that stays`() = runTest {
        val c = twoColonies(tag = "FU")
        val request = mergeOf(c, MergeQueen.OF_STAYING).copy(followUps = listOf(FormationFollowUp("Check the merged colony", day.plusDays(7))))

        formations.merge(request)

        val open = tasks.observeOpen().first()
        assertEquals(listOf("Check the merged colony"), open.map { it.title })
        assertEquals(c.staying.meta.id, open.single().colonyId)
        assertEquals(day.plusDays(7), open.single().dueDate)
    }

    @Test
    fun `CF-14 a rejected merge leaves no task`() = runTest {
        val c = twoColonies(tag = "FV")
        val request = mergeOf(c, MergeQueen.OF_STAYING, date = LocalDate.parse("2999-01-01"))
            .copy(followUps = listOf(FormationFollowUp("Check the merged colony", day.plusDays(7))))

        assertTrue(formations.merge(request) is WriteResult.Rejected)

        assertTrue(tasks.observeOpen().first().isEmpty())
    }

    @Test
    fun `RS-32 editing a formation with a queen cell keeps its series`() = runTest {
        val m = mother()
        val made = formed(formations.form(ColonyFormationRequest(split(m, QueenGiven.CELL))))
        val series = UUID(7, 7)
        db.openHelper.writableDatabase.execSQL("UPDATE colony_formation SET rearingSeriesId = '$series' WHERE id = '${made.formation.meta.id}'")
        later()

        val changed = (formations.update(made.formation.meta.id, ColonyFormationInput(FormationKind.BROOD_SPLIT, day, m.meta.id, notes = "x")) as WriteResult.Saved).value

        assertEquals(series, changed.rearingSeriesId)
        assertEquals(changed, formations.observe(made.formation.meta.id).first())
    }
}
