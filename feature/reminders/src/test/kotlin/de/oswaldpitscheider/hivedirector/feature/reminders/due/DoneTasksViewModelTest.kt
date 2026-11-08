package de.oswaldpitscheider.hivedirector.feature.reminders.due

import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.task
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.Instant

class DoneTasksViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val orchard = apiary("Obstwiese")
    private val linde = colony("Linde")
    private val akazie = colony("Akazie")
    private val v1 = hive("V-1", apiaryId = orchard.meta.id)
    private val v2 = hive("V-2", apiaryId = orchard.meta.id)
    private val tasks = FakeTaskRepository()
    private val colonies = FakeColonyRepository().apply {
        colonies.value = listOf(linde, akazie)
        placements.value = listOf(placement(linde, v1, "2026-04-01"), placement(akazie, v2, "2026-04-01"))
    }
    private val hives = FakeHiveRepository().apply { hives.value = listOf(v1, v2) }
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = listOf(orchard) }

    private val containers = FakeHarvestContainerRepository()

    private fun doneTasks() = DoneTasksViewModel(tasks, colonies, hives, apiaries, containers, TEST_ZONE)

    @Test
    fun `WA-16 and WA-17 all done tasks, most recently done first, tasks for several colonies in one row`() {
        val spring = Instant.parse("2026-03-10T10:00:00Z")
        val old = task("Gitter einlegen", "2025-03-01", doneAt = Instant.parse("2025-03-02T10:00:00Z"))
        val forLinde = task("Futter geben", "2026-03-10", colony = linde, doneAt = spring)
        val forAkazie = task("Futter geben", "2026-03-10", colony = akazie, doneAt = spring)
        tasks.tasks.value = listOf(old, forLinde, forAkazie)

        val done = doneTasks().state.value.done

        assertEquals(listOf("Futter geben", "Gitter einlegen"), done.map { it.title })
        assertEquals(2, (done.first() as DoneEntry.Tasks).rows.size)
    }

    @Test
    fun `WA-16 a done task can be marked open again`() {
        val old = task("Gitter einlegen", "2025-03-01", doneAt = Instant.parse("2025-03-02T10:00:00Z"))
        tasks.tasks.value = listOf(old)
        val viewModel = doneTasks()

        viewModel.setDone(listOf(old.meta.id), false)

        assertEquals(emptyList<DoneEntry>(), viewModel.state.value.done)
    }

    @Test
    fun `HV-30 a done task of a container shows the container`() {
        val eimer = HarvestContainer(testMeta(), "Eimer 1")
        containers.containers.value = listOf(eimer)
        tasks.tasks.value = listOf(task("Rühren", "2026-11-05", doneAt = Instant.parse("2026-11-05T10:00:00Z")).copy(containerId = eimer.meta.id))

        val entry = doneTasks().state.value.done.single() as DoneEntry.Single

        assertEquals(ContainerLabel("Eimer 1"), entry.row.container)
    }
}
