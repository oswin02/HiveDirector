package de.oswaldpitscheider.hivedirector.feature.reminders.subject

import de.oswaldpitscheider.hivedirector.core.model.TaskSubject
import de.oswaldpitscheider.hivedirector.core.testing.CHANGED_AT
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.task
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class SubjectTasksViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val tasks = FakeTaskRepository()
    private val persons = FakePersonRepository()
    private val waldrand = apiary("Waldrand")
    private val obstwiese = apiary("Obstwiese")

    private fun tasksOf(subject: TaskSubject) = SubjectTasksViewModel(subject, tasks, persons, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `WA-21 the apiary shows its own open tasks, the earliest due first, with person and overdue mark`() {
        // Today is 31 October 2026.
        val anna = person("Anna")
        persons.persons.value = listOf(anna)
        val mow = task("Mähen", "2026-11-05").copy(apiaryId = waldrand.meta.id, personId = anna.meta.id)
        val fence = task("Zaun richten", "2026-10-20").copy(apiaryId = waldrand.meta.id)
        val done = task("Weg schneiden", "2026-10-01", doneAt = CHANGED_AT).copy(apiaryId = waldrand.meta.id)
        val elsewhere = task("Mähen", "2026-11-01").copy(apiaryId = obstwiese.meta.id)
        val ofColony = task("Futter geben", "2026-11-01", colony = colony("Linde"))
        tasks.tasks.value = listOf(mow, fence, done, elsewhere, ofColony)

        val rows = tasksOf(TaskSubject.Apiary(waldrand.meta.id)).state.value.tasks

        assertEquals(listOf("Zaun richten", "Mähen"), rows.map { it.title })
        assertEquals(listOf(true, false), rows.map { it.overdue })
        assertEquals(listOf(null, "Anna"), rows.map { it.personName })
    }

    @Test
    fun `WA-21 an apiary without open tasks shows none`() {
        tasks.tasks.value = listOf(task("Mähen", "2026-11-05").copy(apiaryId = obstwiese.meta.id))

        val state = tasksOf(TaskSubject.Apiary(waldrand.meta.id)).state.value

        assertTrue(state.tasks.isEmpty())
    }

    @Test
    fun `HV-31 the container shows its own open tasks`() {
        val eimer = java.util.UUID.randomUUID()
        tasks.tasks.value = listOf(
            task("Rühren", "2026-11-05").copy(containerId = eimer),
            task("Mähen", "2026-11-05").copy(apiaryId = waldrand.meta.id),
        )

        assertEquals(listOf("Rühren"), tasksOf(TaskSubject.Container(eimer)).state.value.tasks.map { it.title })
    }
}
