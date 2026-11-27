package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.CalendarEventInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.util.UUID

// CA-01 to CA-04: events in the database.
@RunWith(AndroidJUnit4::class)
class RoomCalendarEventRepositoryTest : DatabaseTest() {

    private val events by lazy { RoomCalendarEventRepository(db, clock, ids, devices) }
    private val colonies by lazy { RoomColonyRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val day = LocalDate.parse("2026-06-10")
    private fun input(title: String = "Treffen", start: LocalDate = day) = CalendarEventInput(title, start)

    @Test
    fun `CA-01 CA-02 an event is saved with its values and listed by start date`() = runTest {
        val colony = insertColony()
        val later = (events.create(CalendarEventInput("Wanderung", day.plusDays(5), day.plusDays(25), LocalTime.of(7, 30), colonyId = colony, notes = "Kastanie")) as WriteResult.Saved).value
        val earlier = (events.create(input("Versammlung", day)) as WriteResult.Saved).value

        assertEquals(listOf(earlier, later), events.observeAll().first())
        assertEquals(later, events.observe(later.meta.id).first())
        assertEquals(LocalTime.of(7, 30), later.startTime)
        assertEquals(colony, later.colonyId)
        assertEquals(1, later.meta.version)
    }

    @Test
    fun `CA-01 an event that breaks a rule or names a missing colony is rejected and nothing is saved`() = runTest {
        assertEquals(WriteResult.Rejected(setOf(ValidationError.TITLE_MISSING)), events.create(input(" ")))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.END_BEFORE_START)), events.create(input().copy(endDate = day.minusDays(1))))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.COLONY_NOT_FOUND)), events.create(input().copy(colonyId = UUID.randomUUID())))
        assertEquals(emptyList<Any>(), events.observeAll().first())
    }

    @Test
    fun `CA-02 an update increases the version, a deleted event is gone`() = runTest {
        val saved = (events.create(input()) as WriteResult.Saved).value
        later()

        val changed = (events.update(saved.meta.id, input("Neu", day.plusDays(1))) as WriteResult.Saved).value
        events.delete(saved.meta.id)

        assertEquals(2, changed.meta.version)
        assertEquals("Neu", changed.title)
        assertNull(events.observe(saved.meta.id).first())
        assertEquals(WriteResult.NotFound, events.delete(saved.meta.id))
        assertEquals(WriteResult.NotFound, events.update(saved.meta.id, input()))
    }

    @Test
    fun `CA-03 deleting a colony deletes its events with it`() = runTest {
        val colony = insertColony()
        val saved = (events.create(input().copy(colonyId = colony)) as WriteResult.Saved).value
        val free = (events.create(input("Frei")) as WriteResult.Saved).value

        colonies.delete(colony)

        assertEquals(listOf(free), events.observeAll().first())
        assertEquals(column("colony", colony, "deletedAt"), column("calendar_event", saved.meta.id, "deletedAt"))
    }

    @Test
    fun `CA-03 an event whose apiary is deleted is kept`() = runTest {
        val apiary = insert("apiary") {
            put("name", "Hang")
            put("deletedAt", now.toEpochMilli())
        }
        val saved = (events.create(input().copy(apiaryId = apiary)) as WriteResult.Saved).value

        assertEquals(listOf(saved), events.observeAll().first())
    }

    @Test
    fun `CA-04 an event has no person and no done state`() = runTest {
        val columns = db.openHelper.readableDatabase.query("SELECT * FROM calendar_event LIMIT 0").use { it.columnNames.toList() }

        assertEquals(listOf("title", "startDate", "endDate", "startTime", "apiaryId", "colonyId", "notes"), columns.filterNot { it in COMMON })
    }

    private companion object {
        val COMMON = setOf("id", "version", "updatedAt", "updatedBy", "deletedAt", "syncedVersion")
    }
}
