package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.FeedingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

// FD-04 to FD-07: feedings in the database.
@RunWith(AndroidJUnit4::class)
class RoomFeedingRepositoryTest : DatabaseTest() {

    private val feedings by lazy { RoomFeedingRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val tasks by lazy { RoomTaskRepository(db, clock, ids, devices) }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val day = LocalDate.parse("2026-06-10")
    private fun syrup(colony: UUID, date: LocalDate = day) = FeedingInput(colony, date, FeedKind.SYRUP_3_2, null, "Apiinvert", 5_000)

    @Test
    fun `FD-04 FD-05 a feeding is saved with the hive of the placement on its date, newest first`() = runTest {
        val colony = insertColony()
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()
        insertPlacement(colony, first, day.minusDays(30), day.minusDays(5))
        insertPlacement(colony, second, day.minusDays(5))

        val older = (feedings.create(syrup(colony, day.minusDays(10))) as WriteResult.Saved).value
        val newer = (feedings.create(FeedingInput(colony, day, FeedKind.FONDANT, null, null, 2_500, notes = "Winter")) as WriteResult.Saved).value

        assertEquals(first, older.hiveId)
        assertEquals(second, newer.hiveId)
        assertEquals(listOf(newer, older), feedings.observeOfColony(colony).first())
        assertEquals(newer, feedings.observe(newer.meta.id).first())
        assertEquals(FeedUnit.KILOGRAM, newer.unit)
        assertEquals(FeedUnit.LITRE, older.unit)
    }

    @Test
    fun `FD-04 a feeding without a feed or of a missing colony is rejected and nothing is saved`() = runTest {
        val colony = insertColony()

        assertEquals(WriteResult.Rejected(setOf(ValidationError.FEED_MISSING)), feedings.create(FeedingInput(colony, day)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND)), feedings.create(syrup(UUID.randomUUID())))
        assertEquals(emptyList<Any>(), feedings.observeOfColony(colony).first())
    }

    @Test
    fun `FD-06 the task to feed again is created with the feeding, and nothing when the feeding is rejected`() = runTest {
        val colony = insertColony()
        val task = TaskInput(colonyId = colony, dueDate = day.plusDays(7), title = "Nachfüttern")

        feedings.create(FeedingInput(colony, day), followUp = task)
        assertEquals(emptyList<Any>(), tasks.observeOpen().first())

        feedings.create(syrup(colony), followUp = task)
        val created = tasks.observeOpen().first().single()
        assertEquals(colony, created.colonyId)
        assertEquals(day.plusDays(7), created.dueDate)
        assertEquals("Nachfüttern", created.title)
    }

    @Test
    fun `FD-07 an update increases the version and keeps the colony, a deleted feeding is gone`() = runTest {
        val colony = insertColony()
        val saved = (feedings.create(syrup(colony)) as WriteResult.Saved).value
        later()

        val changed = (feedings.update(saved.meta.id, syrup(insertColony("Akazie")).copy(amountMilli = 7_500)) as WriteResult.Saved).value
        feedings.delete(saved.meta.id)

        assertEquals(2, changed.meta.version)
        assertEquals(colony, changed.colonyId)
        assertEquals(7_500, changed.amountMilli)
        assertNull(feedings.observe(saved.meta.id).first())
        assertEquals(WriteResult.NotFound, feedings.delete(saved.meta.id))
        assertEquals(WriteResult.NotFound, feedings.update(saved.meta.id, syrup(colony)))
    }

    @Test
    fun `FD-07 deleting a colony deletes its feedings with it`() = runTest {
        val colony = insertColony()
        val saved = (feedings.create(syrup(colony)) as WriteResult.Saved).value

        colonies.delete(colony)

        assertEquals(emptyList<Any>(), feedings.observeOfColony(colony).first())
        assertEquals(column("colony", colony, "deletedAt"), column("feeding", saved.meta.id, "deletedAt"))
    }

    @Test
    fun `FD-08 a feeding is no inspection and leaves the colony and its inspections as they are`() = runTest {
        val colony = insertColony()
        val inspections = RoomInspectionRepository(db, clock, ids, devices) { ZoneOffset.UTC }
        inspections.create(de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput(colony, day.minusDays(20)))
        val before = column("colony", colony, "version")
        val inspectionsBefore = inspections.observeOfColony(colony).first()
        later()

        val saved = (feedings.create(syrup(colony)) as WriteResult.Saved).value
        feedings.delete(saved.meta.id)

        assertEquals(before, column("colony", colony, "version"))
        assertEquals(inspectionsBefore, inspections.observeOfColony(colony).first())
    }
}
