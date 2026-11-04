package de.oswaldpitscheider.hivedirector.feature.reminders.colony

import org.junit.jupiter.api.Assertions.assertTrue
import de.oswaldpitscheider.hivedirector.core.testing.CHANGED_AT
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.hive
import de.oswaldpitscheider.hivedirector.core.testing.placement
import de.oswaldpitscheider.hivedirector.core.testing.stay
import de.oswaldpitscheider.hivedirector.core.testing.FakeTaskRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.task
import de.oswaldpitscheider.hivedirector.core.testing.treatment
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate

class ColonyCareViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val treatments = FakeTreatmentRepository()
    private val tasks = FakeTaskRepository()
    private val linde = colony("Linde")
    private val akazie = colony("Akazie")

    private val persons = FakePersonRepository()
    private val colonies = FakeColonyRepository()
    private val hives = FakeHiveRepository()
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }

    private fun careOf() = ColonyCareViewModel(linde.meta.id, treatments, tasks, persons, colonies, hives, apiaries, TEST_CLOCK, TEST_ZONE)

    @Test
    fun `HM-41 the detail shows the treatments running or started this year and says when there are older ones`() {
        // Today is 31 October 2026.
        val lastYear = treatment(linde, "2025-08-01", withdrawalDays = 0)
        val running = treatment(linde, "2025-12-20", withdrawalDays = 0, endDate = "2026-11-10")
        val thisYear = treatment(linde, "2026-03-01", withdrawalDays = 0)
        treatments.treatments.value = listOf(lastYear, running, thisYear)

        val state = careOf().state.value

        assertEquals(listOf(thisYear.meta.id, running.meta.id), state.treatments.map { it.id })
        assertTrue(state.moreTreatments)

        treatments.treatments.value = listOf(running, thisYear)
        assertFalse(careOf().state.value.moreTreatments)
    }

    @Test
    fun `WA-14 each treatment shows the apiary where the colony's hive stood on its start date`() {
        val forest = apiary("Waldrand")
        val orchard = apiary("Obstwiese")
        apiaries.apiaries.value = listOf(forest, orchard)
        val v1 = hive("V-1")
        colonies.placements.value = listOf(placement(linde, v1, from = "2026-04-01"))
        hives.stays.value = listOf(stay(v1, forest, from = "2026-04-01", to = "2026-07-10"), stay(v1, orchard, from = "2026-07-10"))
        treatments.treatments.value = listOf(treatment(linde, "2026-06-01", withdrawalDays = 0), treatment(linde, "2026-08-01", withdrawalDays = 0))

        assertEquals(listOf("Obstwiese", "Waldrand"), careOf().state.value.treatments.map { it.apiaryName })
    }

    @Test
    fun `RM-13 an active withdrawal period is shown with its end`() {
        treatments.treatments.value = listOf(
            treatment(linde, "2026-10-20", withdrawalDays = 20),
            treatment(akazie, "2026-10-30", withdrawalDays = 60),
        )

        val state = careOf().state.value

        assertFalse(state.loading)
        assertEquals(LocalDate.parse("2026-11-09"), state.withdrawalUntil)
    }

    @Test
    fun `RM-13 an ended withdrawal period is no longer shown`() {
        treatments.treatments.value = listOf(treatment(linde, "2026-10-21", withdrawalDays = 10))

        assertNull(careOf().state.value.withdrawalUntil)
    }

    @Test
    fun `RM-12 the colony lists its treatments newest first with the withdrawal end`() {
        val older = treatment(linde, "2026-08-01", withdrawalDays = 0, product = "Ameisensäure")
        val newer = treatment(linde, "2026-10-01", withdrawalDays = 5, endDate = "2026-10-03")
        treatments.treatments.value = listOf(older, newer, treatment(akazie, "2026-10-02", withdrawalDays = 1))

        val rows = careOf().state.value.treatments

        assertEquals(listOf(newer.meta.id, older.meta.id), rows.map { it.id })
        assertEquals(LocalDate.parse("2026-10-08"), rows.first().withdrawalEnd)
    }

    @Test
    fun `RM-20 the colony lists its open tasks by date`() {
        val later = task("Honigraum", "2026-11-20", linde)
        val sooner = task("Füttern", "2026-10-25", linde)
        tasks.tasks.value = listOf(later, sooner, task("Gläser", "2026-11-01"), task("Erledigt", "2026-10-01", linde, doneAt = CHANGED_AT))

        val rows = careOf().state.value.tasks

        assertEquals(listOf("Füttern", "Honigraum"), rows.map { it.title })
        assertEquals(listOf(true, false), rows.map { it.overdue })
    }

    @Test
    fun `WA-02 treatments and tasks show their person, inactive ones too`() {
        val otto = person("Otto", active = false)
        persons.persons.value = listOf(otto)
        treatments.treatments.value = listOf(treatment(linde, "2026-10-20", withdrawalDays = 0).copy(personId = otto.meta.id))
        tasks.tasks.value = listOf(task("Honigraum", "2026-11-05", linde).copy(personId = otto.meta.id), task("Füttern", "2026-11-06", linde))

        val state = careOf().state.value

        assertEquals("Otto", state.treatments.single().personName)
        assertEquals(listOf("Otto", null), state.tasks.map { it.personName })
    }
}
