package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.CombChanges
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.CombChangeInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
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

// CB-02 to CB-05: combs and boxes in the database.
@RunWith(AndroidJUnit4::class)
class RoomCombChangeRepositoryTest : DatabaseTest() {

    private val changes by lazy { RoomCombChangeRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val tasks by lazy { RoomTaskRepository(db, clock, ids, devices) }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val day = LocalDate.parse("2026-06-10")
    private val supers = CombChanges(honeySupers = 1)

    @Test
    fun `CB-02 CB-03 a record is saved with the hive of the placement on its date, newest first`() = runTest {
        val colony = insertColony()
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()
        insertPlacement(colony, first, day.minusDays(30), day.minusDays(5))
        insertPlacement(colony, second, day.minusDays(5))

        val older = (changes.create(CombChangeInput(colony, day.minusDays(10), CombChanges(foundation = 2))) as WriteResult.Saved).value
        val newer = (changes.create(CombChangeInput(colony, day, supers, droneBroodCut = true, notes = "Raps")) as WriteResult.Saved).value

        assertEquals(first, older.hiveId)
        assertEquals(second, newer.hiveId)
        assertEquals(listOf(newer, older), changes.observeOfColony(colony).first())
        assertEquals(newer, changes.observe(newer.meta.id).first())
        assertEquals(supers, newer.changes)
        assertTrue(newer.droneBroodCut)
    }

    @Test
    fun `CB-02 an empty record or one of a missing colony is rejected and nothing is saved`() = runTest {
        val colony = insertColony()

        assertEquals(WriteResult.Rejected(setOf(ValidationError.COMB_CHANGE_EMPTY)), changes.create(CombChangeInput(colony, day)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND)), changes.create(CombChangeInput(UUID.randomUUID(), day, supers)))
        assertEquals(emptyList<Any>(), changes.observeOfColony(colony).first())
    }

    @Test
    fun `CB-04 the task to cut drone brood is created with the record, and nothing when the record is rejected`() = runTest {
        val colony = insertColony()
        val task = TaskInput(colonyId = colony, dueDate = day.plusDays(7), title = "Drohnenbrut schneiden")

        changes.create(CombChangeInput(colony, day), followUp = task)
        assertEquals(emptyList<Any>(), tasks.observeOpen().first())

        changes.create(CombChangeInput(colony, day, CombChanges(droneFrames = 1)), followUp = task)
        val created = tasks.observeOpen().first().single()
        assertEquals(colony, created.colonyId)
        assertEquals(day.plusDays(7), created.dueDate)
        assertEquals("Drohnenbrut schneiden", created.title)
    }

    @Test
    fun `CB-05 an update increases the version and keeps the colony, a deleted record is gone`() = runTest {
        val colony = insertColony()
        val saved = (changes.create(CombChangeInput(colony, day, supers)) as WriteResult.Saved).value
        later()

        val changed = (changes.update(saved.meta.id, CombChangeInput(insertColony("Akazie"), day, CombChanges(honeySupers = 2))) as WriteResult.Saved).value
        changes.delete(saved.meta.id)

        assertEquals(2, changed.meta.version)
        assertEquals(colony, changed.colonyId)
        assertEquals(2, changed.changes.honeySupers)
        assertNull(changes.observe(saved.meta.id).first())
        assertEquals(WriteResult.NotFound, changes.delete(saved.meta.id))
        assertEquals(WriteResult.NotFound, changes.update(saved.meta.id, CombChangeInput(colony, day, supers)))
    }

    @Test
    fun `CB-05 deleting a colony deletes its records with it`() = runTest {
        val colony = insertColony()
        val saved = (changes.create(CombChangeInput(colony, day, supers)) as WriteResult.Saved).value

        colonies.delete(colony)

        assertEquals(emptyList<Any>(), changes.observeOfColony(colony).first())
        assertEquals(column("colony", colony, "deletedAt"), column("comb_change", saved.meta.id, "deletedAt"))
    }
}
