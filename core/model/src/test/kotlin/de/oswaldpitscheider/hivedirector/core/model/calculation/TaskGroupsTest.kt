package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Task
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class TaskGroupsTest {

    private val zone = ZoneId.of("Europe/Rome")
    private val today = LocalDate.parse("2026-10-31")
    private val orchard = UUID.randomUUID()
    private val forest = UUID.randomUUID()
    private val colonyA = UUID.randomUUID()
    private val colonyB = UUID.randomUUID()
    private val colonyC = UUID.randomUUID()
    private val apiaryOf = mapOf(colonyA to orchard, colonyB to orchard, colonyC to forest)
    private val me = UUID.randomUUID()

    private fun task(
        title: String = "Futter geben",
        colony: UUID? = colonyA,
        due: String = "2026-11-02",
        person: UUID? = me,
        doneAt: String? = null,
        apiary: UUID? = null,
    ) = Task(
        meta = RecordMeta(UUID.randomUUID(), 1, Instant.EPOCH, UUID.randomUUID(), null),
        colonyId = colony,
        dueDate = LocalDate.parse(due),
        title = title,
        doneAt = doneAt?.let(Instant::parse),
        apiaryId = apiary,
        personId = person,
    )

    private fun groups(tasks: List<Task>) = TaskGroups.group(tasks, apiaryOf, zone)

    @Test
    fun `WA-17 tasks with the same title, due date, person and state at one apiary are one group`() {
        val a = task(colony = colonyA)
        val b = task(colony = colonyB)
        val other = task(colony = colonyC)

        assertEquals(listOf(listOf(a, b), listOf(other)), groups(listOf(a, other, b)))
    }

    @Test
    fun `WA-17 a different title, due date or person keeps a task on its own`() {
        val a = task()
        val tasks = listOf(a, task(colony = colonyB, title = "Gitter"), task(colony = colonyB, due = "2026-11-03"), task(colony = colonyB, person = null))

        assertEquals(tasks.map { listOf(it) }, groups(tasks))
    }

    @Test
    fun `WA-17 done tasks are grouped only when they were done on the same day`() {
        val morning = task(colony = colonyA, doneAt = "2026-10-30T07:00:00Z")
        val evening = task(colony = colonyB, doneAt = "2026-10-30T20:00:00Z")
        // 23:30 UTC is already the next day in the device's zone.
        val nextDay = task(colony = colonyB, doneAt = "2026-10-30T23:30:00Z")

        assertEquals(listOf(listOf(morning, evening), listOf(nextDay)), groups(listOf(morning, evening, nextDay)))
    }

    @Test
    fun `WA-17 tasks with an apiary and tasks without a colony stay single rows`() {
        val forApiary = task(colony = null, apiary = orchard)
        val forApiary2 = task(colony = null, apiary = orchard)
        val loose = task(colony = null)
        val loose2 = task(colony = null)

        assertNull(TaskGroups.key(forApiary, apiaryOf, zone))
        assertEquals(listOf(forApiary, forApiary2, loose, loose2).map { listOf(it) }, groups(listOf(forApiary, forApiary2, loose, loose2)))
    }

    @Test
    fun `WA-16 the tasks done in the last 14 days count by the day they were done`() {
        val today13 = task(doneAt = "2026-10-18T10:00:00Z")
        val day14 = task(doneAt = "2026-10-17T10:00:00Z")
        val todayDone = task(doneAt = "2026-10-31T10:00:00Z")

        assertEquals(listOf(todayDone, today13), TaskGroups.recentlyDone(listOf(todayDone, today13, day14), today, zone))
    }

    @Test
    fun `RM-46 the number of days of done tasks can be chosen`() {
        val day7 = task(doneAt = "2026-10-25T10:00:00Z")
        val day8 = task(doneAt = "2026-10-24T10:00:00Z")

        assertEquals(listOf(day7), TaskGroups.recentlyDone(listOf(day7, day8), today, zone, days = 7))
    }
}
