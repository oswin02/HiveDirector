package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.TimeEntryInput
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

// TT-01, TT-04, TT-06: time entries in the database.
@RunWith(AndroidJUnit4::class)
class RoomTimeEntryRepositoryTest : DatabaseTest() {

    private val entries by lazy { RoomTimeEntryRepository(db, clock, ids, devices) { ZoneOffset.UTC } }
    private val hans = UUID.fromString("00000000-0000-4000-8000-000000000011")
    private val anna = UUID.fromString("00000000-0000-4000-8000-000000000012")
    private val today = LocalDate.of(2026, 6, 15)

    private suspend fun create(person: UUID, date: LocalDate, minutes: Int = 60): TimeEntry =
        (entries.create(person, TimeEntryInput(date, minutes, ActivityType.INSPECTION)) as WriteResult.Saved).value

    @Test
    fun `TT-01 an entry is saved for the person, with the device and the time of the change`() = runTest {
        val saved = create(hans, today, 90)

        assertEquals(hans, saved.personId)
        assertEquals(90, saved.durationMinutes)
        assertEquals(device, saved.meta.updatedBy)
        assertEquals(1, saved.meta.version)
        assertEquals(saved, entries.observe(saved.meta.id).first())
    }

    @Test
    fun `TT-01 invalid input is rejected and nothing is saved`() = runTest {
        assertEquals(WriteResult.Rejected(setOf(ValidationError.DURATION_OUT_OF_RANGE)), entries.create(hans, TimeEntryInput(today, 0, ActivityType.OTHER)))
        assertEquals(WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE)), entries.create(hans, TimeEntryInput(today.plusDays(1), 10, ActivityType.OTHER)))
        assertTrue(entries.observeBetween(today.minusYears(1), today.plusYears(1)).first().isEmpty())
    }

    @Test
    fun `TT-04 the entries of a period are listed newest day first, the limits included`() = runTest {
        create(hans, LocalDate.of(2026, 5, 1))
        create(anna, LocalDate.of(2026, 5, 31))
        create(hans, LocalDate.of(2026, 5, 10))
        create(hans, LocalDate.of(2026, 4, 30))
        create(hans, LocalDate.of(2026, 6, 1))

        val may = entries.observeBetween(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 31)).first()

        assertEquals(listOf(LocalDate.of(2026, 5, 31), LocalDate.of(2026, 5, 10), LocalDate.of(2026, 5, 1)), may.map { it.date })
    }

    @Test
    fun `TT-04 the persons with entries are known, to offer the filter only where there are several`() = runTest {
        assertEquals(emptySet<UUID>(), entries.observePersons().first())

        create(hans, today)
        create(hans, today.minusDays(1))
        create(anna, today)

        assertEquals(setOf(hans, anna), entries.observePersons().first())
    }

    @Test
    fun `TT-06 an entry can be changed, its person stays and its version rises`() = runTest {
        val saved = create(hans, today, 60)
        later()

        val changed = (entries.update(saved.meta.id, TimeEntryInput(today, 75, ActivityType.HARVEST, notes = "Honigraum")) as WriteResult.Saved).value

        assertEquals(hans, changed.personId)
        assertEquals(75, changed.durationMinutes)
        assertEquals(ActivityType.HARVEST, changed.activity)
        assertEquals(2, changed.meta.version)
        assertEquals(now, changed.meta.updatedAt)
    }

    @Test
    fun `TT-06 an entry remembers the device that made it, and a change does not move it`() = runTest {
        val saved = create(hans, today, 60)
        assertEquals(device, saved.createdBy)
        later()

        val changed = (entries.update(saved.meta.id, TimeEntryInput(today, 75, ActivityType.HARVEST)) as WriteResult.Saved).value

        assertEquals(device, changed.createdBy)
        assertEquals(device, entries.observe(saved.meta.id).first()?.createdBy)
    }

    @Test
    fun `TT-06 a deleted entry is hidden and stays as a tombstone for the sync`() = runTest {
        val saved = create(hans, today)
        later()

        assertEquals(WriteResult.Saved(Unit), entries.delete(saved.meta.id))

        assertNull(entries.observe(saved.meta.id).first())
        assertTrue(entries.observeBetween(today, today).first().isEmpty())
        assertEquals(now, db.syncDao().allTimeEntries().single().meta.deletedAt)
        assertEquals(WriteResult.NotFound, entries.delete(saved.meta.id))
        assertEquals(WriteResult.NotFound, entries.update(saved.meta.id, TimeEntryInput(today, 5, ActivityType.OTHER)))
    }
}
