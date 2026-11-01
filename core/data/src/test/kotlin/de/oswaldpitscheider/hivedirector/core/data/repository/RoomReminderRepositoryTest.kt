package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.Reminder
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ReminderInput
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

@RunWith(AndroidJUnit4::class)
class RoomReminderRepositoryTest : DatabaseTest() {

    private val reminders by lazy { RoomReminderRepository(db, clock, ids, devices) }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices, { ZoneOffset.UTC }) }

    private val today = LocalDate.of(2026, 6, 15)

    private suspend fun create(title: String, due: LocalDate = today, colonyId: UUID? = null): Reminder =
        (reminders.create(ReminderInput(colonyId, due, title)) as WriteResult.Saved).value

    @Test
    fun `RM-20 a reminder is saved with a title and a due date, colony optional`() = runTest {
        val colony = (colonies.create(ColonyInput("Linde")) as WriteResult.Saved).value

        val general = create("Wachs kaufen")
        val forColony = create("Honigraum aufsetzen", colonyId = colony.meta.id)

        assertEquals(general, reminders.observe(general.meta.id).first())
        assertEquals(colony.meta.id, forColony.colonyId)
        assertEquals(WriteResult.Rejected(setOf(ValidationError.TITLE_MISSING)), reminders.create(ReminderInput(dueDate = today, title = " ")))
    }

    @Test
    fun `a reminder for an unknown or deleted colony is rejected`() = runTest {
        val colony = (colonies.create(ColonyInput("Linde")) as WriteResult.Saved).value
        colonies.delete(colony.meta.id)

        assertEquals(
            WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND)),
            reminders.create(ReminderInput(colony.meta.id, today, "Füttern")),
        )
    }

    @Test
    fun `RM-21 a done reminder is listed separately and can be reopened`() = runTest {
        val notYet = create("Später", today.plusDays(5))
        val soon = create("Bald", today.plusDays(1))
        later()

        val done = (reminders.setDone(soon.meta.id, true) as WriteResult.Saved).value

        assertEquals(now, done.doneAt)
        assertEquals(2, done.meta.version)
        assertEquals(listOf("Später"), reminders.observeOpen().first().map { it.title })
        assertEquals(listOf("Bald"), reminders.observeDone().first().map { it.title })

        reminders.setDone(soon.meta.id, false)

        assertEquals(listOf("Bald", "Später"), reminders.observeOpen().first().map { it.title })
        assertEquals(emptyList<Reminder>(), reminders.observeDone().first())
        assertEquals(notYet, reminders.observe(notYet.meta.id).first())
    }

    @Test
    fun `RM-21 editing a done reminder keeps it done`() = runTest {
        val reminder = create("Füttern")
        val done = (reminders.setDone(reminder.meta.id, true) as WriteResult.Saved).value
        later()

        val edited = (reminders.update(reminder.meta.id, ReminderInput(dueDate = today, title = "Füttern!")) as WriteResult.Saved).value

        assertEquals(done.doneAt, edited.doneAt)
        assertEquals(listOf("Füttern!"), reminders.observeDone().first().map { it.title })
    }

    @Test
    fun `open reminders are sorted by due date`() = runTest {
        create("C", today.plusDays(3))
        create("A", today.minusDays(2))
        create("B", today)

        assertEquals(listOf("A", "B", "C"), reminders.observeOpen().first().map { it.title })
    }

    @Test
    fun `an update increases the version and keeps the synced version`() = runTest {
        val reminder = create("Füttern")
        setSyncedVersion("reminder", reminder.meta.id, 1)
        later()

        val updated = (reminders.update(reminder.meta.id, ReminderInput(dueDate = today.plusDays(2), title = "Füttern!")) as WriteResult.Saved).value

        assertEquals(2, updated.meta.version)
        assertEquals("Füttern!", updated.title)
        assertEquals("1", column("reminder", reminder.meta.id, "syncedVersion"))
    }

    @Test
    fun `a deleted reminder is hidden and can no longer be changed`() = runTest {
        val reminder = create("Füttern")

        assertEquals(WriteResult.Saved(Unit), reminders.delete(reminder.meta.id))

        assertNull(reminders.observe(reminder.meta.id).first())
        assertEquals(emptyList<Reminder>(), reminders.observeOpen().first())
        assertEquals(WriteResult.NotFound, reminders.setDone(reminder.meta.id, true))
        assertEquals(WriteResult.NotFound, reminders.delete(reminder.meta.id))
    }
}
