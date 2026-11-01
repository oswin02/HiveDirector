package de.oswaldpitscheider.hivedirector.feature.reminders.colony

import de.oswaldpitscheider.hivedirector.core.testing.CHANGED_AT
import de.oswaldpitscheider.hivedirector.core.testing.FakeReminderRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.reminder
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
    private val reminders = FakeReminderRepository()
    private val linde = colony("Linde")
    private val akazie = colony("Akazie")

    private fun careOf() = ColonyCareViewModel(linde.meta.id, treatments, reminders, TEST_CLOCK, TEST_ZONE)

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
    fun `RM-20 the colony lists its open reminders by date`() {
        val later = reminder("Honigraum", "2026-11-20", linde)
        val sooner = reminder("Füttern", "2026-10-25", linde)
        reminders.reminders.value = listOf(later, sooner, reminder("Gläser", "2026-11-01"), reminder("Erledigt", "2026-10-01", linde, doneAt = CHANGED_AT))

        val rows = careOf().state.value.reminders

        assertEquals(listOf("Füttern", "Honigraum"), rows.map { it.title })
        assertEquals(listOf(true, false), rows.map { it.overdue })
    }
}
