package de.oswaldpitscheider.hivedirector.feature.reminders.task

import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.TaskSubject
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.testing.CHANGED_AT
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.TODAY
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.task
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

class TaskEditViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val tasks = FakeTaskRepository()
    private val colonies = FakeColonyRepository()
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }
    private val persons = FakePersonRepository()
    private val settings = FakeSettingsRepository()
    private val containers = FakeHarvestContainerRepository()
    private val linde = colony("Linde")
    private val akazie = colony("Akazie")

    init {
        colonies.colonies.value = listOf(linde, akazie)
    }

    private fun editOf(id: UUID? = null, colonyId: UUID? = null, subject: TaskSubject? = colonyId?.let(TaskSubject::Colony)) =
        TaskEditViewModel(id, subject, tasks, colonies, apiaries, containers, persons, settings, TEST_CLOCK, TEST_ZONE)

    private fun TaskEditViewModel.change(block: TaskForm.() -> TaskForm) = update(state.value.form.block())

    private val saved: Task get() = tasks.tasks.value.single()

    @Test
    fun `RM-20 a task is saved with a title and a future due date, without a colony`() {
        val edit = editOf()
        assertEquals(TODAY, edit.state.value.form.dueDate)
        edit.change { copy(title = "Gläser bestellen", dueDate = TODAY.plusDays(30)) }

        edit.save()

        assertTrue(edit.state.value.closed)
        assertEquals("Gläser bestellen", saved.title)
        assertEquals(TODAY.plusDays(30), saved.dueDate)
        assertNull(saved.colonyId)
        assertNull(saved.notes)
    }

    @Test
    fun `WA-22 a task added at an apiary has the apiary chosen, which can be changed`() {
        val waldrand = apiary("Waldrand")
        apiaries.apiaries.value = listOf(waldrand)
        val edit = editOf(subject = TaskSubject.Apiary(waldrand.meta.id))
        assertEquals(waldrand.meta.id, edit.state.value.form.apiaryId)
        edit.change { copy(title = "Mähen") }

        edit.save()

        assertEquals(waldrand.meta.id, saved.apiaryId)
        assertNull(saved.colonyId)
    }

    @Test
    fun `RM-20 a task added on the colony belongs to it, and the colony can be picked`() {
        val edit = editOf(colonyId = linde.meta.id)
        assertEquals(listOf(null, akazie.meta.id, linde.meta.id), edit.state.value.colonies.map { it.first })
        edit.change { copy(title = "Honigraum aufsetzen", notes = "zweiter") }

        edit.save()

        assertEquals(linde.meta.id, saved.colonyId)
        assertEquals("zweiter", saved.notes)
    }

    @Test
    fun `RM-20 a missing title is shown at the field`() {
        val edit = editOf()

        edit.save()

        assertFalse(edit.state.value.closed)
        assertEquals(ValidationError.TITLE_MISSING, edit.state.value.errors[TaskField.TITLE])
    }

    @Test
    fun `RM-21 editing a done task keeps it done`() {
        val existing = task("Füttern", "2026-10-20", linde, doneAt = CHANGED_AT)
        tasks.tasks.value = listOf(existing)
        val edit = editOf(existing.meta.id)
        assertEquals("Füttern", edit.state.value.form.title)
        assertEquals(linde.meta.id, edit.state.value.form.colonyId)

        edit.change { copy(title = "Füttern!") }
        edit.save()

        assertEquals("Füttern!", saved.title)
        assertEquals(CHANGED_AT, saved.doneAt)
    }

    @Test
    fun `deleting asks first and then removes the task`() {
        val existing = task("Füttern", "2026-10-20")
        tasks.tasks.value = listOf(existing)
        val edit = editOf(existing.meta.id)

        edit.requestDelete()
        assertTrue(edit.state.value.confirmingDelete)
        edit.confirmDelete()

        assertTrue(tasks.tasks.value.isEmpty())
        assertTrue(edit.state.value.closed)
    }

    @Test
    fun `a task that no longer exists closes the screen`() {
        assertTrue(editOf(UUID.randomUUID()).state.value.closed)
    }

    @Test
    fun `WA-02 a new task is given to this device's person, and only active people are offered`() {
        val hans = person("Hans")
        val anna = person("Anna")
        val old = person("Otto", active = false)
        persons.persons.value = listOf(hans, anna, old)
        settings.myPerson.value = hans.meta.id

        val edit = editOf()

        assertEquals(hans.meta.id, edit.state.value.form.personId)
        assertEquals(listOf(null, anna.meta.id, hans.meta.id), edit.state.value.persons.map { it.first })
    }

    @Test
    fun `WA-03 a task is saved with an apiary and a person in charge, and picking a colony clears the apiary`() {
        val orchard = apiary("Obstwiese")
        apiaries.apiaries.value = listOf(orchard)
        val anna = person("Anna")
        persons.persons.value = listOf(anna)
        val edit = editOf()
        assertEquals(listOf(null, orchard.meta.id), edit.state.value.apiaries.map { it.first })

        edit.change { copy(title = "Durchsicht", apiaryId = orchard.meta.id, personId = anna.meta.id) }
        edit.pickColony(linde.meta.id)
        assertNull(edit.state.value.form.apiaryId)
        edit.pickApiary(orchard.meta.id)
        assertNull(edit.state.value.form.colonyId)
        edit.save()

        assertEquals(orchard.meta.id, saved.apiaryId)
        assertEquals(anna.meta.id, saved.personId)
    }

    @Test
    fun `WA-02 an inactive person stays on a task that has it`() {
        val old = person("Otto", active = false)
        persons.persons.value = listOf(old)
        val stored = task("Gläser", TODAY.toString()).copy(personId = old.meta.id)
        tasks.tasks.value = listOf(stored)

        val edit = editOf(id = stored.meta.id)

        assertEquals(old.meta.id, edit.state.value.form.personId)
        assertEquals(listOf(null, old.meta.id), edit.state.value.persons.map { it.first })
    }

    @Test
    fun `HV-30 a task names a container from the live ones, and picking one clears colony and apiary`() {
        val eimer2 = HarvestContainer(testMeta(), "Eimer 2")
        val eimer10 = HarvestContainer(testMeta(), "Eimer 10")
        containers.containers.value = listOf(eimer10, eimer2)
        val edit = editOf(colonyId = linde.meta.id)
        assertEquals(listOf(null, eimer2.meta.id, eimer10.meta.id), edit.state.value.containers.map { it.first })

        edit.pickContainer(eimer2.meta.id)
        edit.change { copy(title = "Rühren") }
        edit.save()

        assertEquals(eimer2.meta.id, saved.containerId)
        assertNull(saved.colonyId)
        assertNull(saved.apiaryId)
    }

    @Test
    fun `HV-30 picking a colony or an apiary clears the container`() {
        val edit = editOf(subject = TaskSubject.Container(UUID.randomUUID()))
        edit.pickColony(linde.meta.id)
        assertNull(edit.state.value.form.containerId)

        val other = editOf(subject = TaskSubject.Container(UUID.randomUUID()))
        other.pickApiary(UUID.randomUUID())
        assertNull(other.state.value.form.containerId)
    }

    @Test
    fun `HV-31 a task added at a container has the container chosen`() {
        val eimer = HarvestContainer(testMeta(), "Eimer 1")
        containers.containers.value = listOf(eimer)

        assertEquals(eimer.meta.id, editOf(subject = TaskSubject.Container(eimer.meta.id)).state.value.form.containerId)
    }

    @Test
    fun `HV-30 the task's own container is still offered after it was deleted, without a name`() {
        val gone = UUID.randomUUID()
        tasks.tasks.value = listOf(task("Rühren", "2026-11-05").copy(containerId = gone))

        val edit = editOf(id = tasks.tasks.value.single().meta.id)

        assertEquals(listOf<Pair<UUID?, String?>>(null to "", gone to null), edit.state.value.containers)
    }

    @Test
    fun `WA-23 a task opens with its kind chosen, from the subject or from the stored task, and nothing for a new one`() {
        assertEquals(TaskAbout.NOTHING, editOf().state.value.form.about)
        assertEquals(TaskAbout.COLONY, editOf(colonyId = linde.meta.id).state.value.form.about)
        assertEquals(TaskAbout.APIARY, editOf(subject = TaskSubject.Apiary(UUID.randomUUID())).state.value.form.about)
        assertEquals(TaskAbout.CONTAINER, editOf(subject = TaskSubject.Container(UUID.randomUUID())).state.value.form.about)
        val stored = task("Mähen", TODAY.toString()).copy(apiaryId = UUID.randomUUID())
        tasks.tasks.value = listOf(stored)

        assertEquals(TaskAbout.APIARY, editOf(id = stored.meta.id).state.value.form.about)
    }

    @Test
    fun `WA-23 changing the kind clears the earlier choice`() {
        val edit = editOf(colonyId = linde.meta.id)

        edit.pickAbout(TaskAbout.APIARY)

        assertEquals(TaskAbout.APIARY, edit.state.value.form.about)
        assertNull(edit.state.value.form.colonyId)
        assertNull(edit.state.value.form.apiaryId)
    }

    @Test
    fun `WA-23 a kind chosen without a pick is not saved and shows an error at the picker`() {
        val edit = editOf()
        edit.change { copy(title = "Mähen") }
        edit.pickAbout(TaskAbout.APIARY)

        edit.save()

        assertEquals(ValidationError.SUBJECT_MISSING, edit.state.value.errors[TaskField.SUBJECT])
        assertFalse(edit.state.value.closed)
        assertTrue(tasks.tasks.value.isEmpty())
    }

    @Test
    fun `WA-23 a task about nothing is saved without colony, apiary and container`() {
        val edit = editOf(colonyId = linde.meta.id)
        edit.change { copy(title = "Gläser bestellen") }
        edit.pickAbout(TaskAbout.NOTHING)

        edit.save()

        assertNull(saved.colonyId)
        assertNull(saved.apiaryId)
        assertNull(saved.containerId)
    }

    @Test
    fun `RS-09 the form of a task of a series knows the series, any other task none`() {
        val series = UUID(0, 77)
        val step = task("Graft", "2026-11-02").copy(rearingSeriesId = series)
        val other = task("Jars", "2026-11-03")
        tasks.tasks.value = listOf(step, other)

        assertEquals(series, editOf(step.meta.id).state.value.rearingSeriesId)
        assertNull(editOf(other.meta.id).state.value.rearingSeriesId)
    }
}
