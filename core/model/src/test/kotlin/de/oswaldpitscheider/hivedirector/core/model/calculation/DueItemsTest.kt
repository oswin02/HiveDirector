package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Reminder
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate

class DueItemsTest {

    private val today = LocalDate.parse("2026-06-15")
    private val linde = Colony(testMeta(), name = "Linde", inspectionIntervalDays = 7)
    private val akazie = Colony(testMeta(), name = "Akazie", inspectionIntervalDays = 7)
    private val sold = Colony(testMeta(), name = "Verkauft", status = ColonyStatus.SOLD, inspectionIntervalDays = 7)

    private fun inspection(colony: Colony, date: String) = Inspection(testMeta(), colonyId = colony.meta.id, date = LocalDate.parse(date))

    private fun treatment(colony: Colony, date: String, days: Int) =
        Treatment(testMeta(), colony.meta.id, LocalDate.parse(date), product = "Oxalsäure", withdrawalDays = days)

    private fun reminder(title: String, due: String, colony: Colony? = null, done: Boolean = false) =
        Reminder(testMeta(), colony?.meta?.id, LocalDate.parse(due), title, doneAt = if (done) Instant.parse("2026-06-01T08:00:00Z") else null)

    private fun items(
        inspections: List<Inspection> = emptyList(),
        treatments: List<Treatment> = emptyList(),
        reminders: List<Reminder> = emptyList(),
    ) = DueItems.list(listOf(linde, akazie, sold), emptyList(), inspections, treatments, reminders, SeasonIntervals.DEFAULT, today)

    @Test
    fun `RM-37 inspections, withdrawal ends and open reminders sorted by date, overdue first`() {
        val list = items(
            inspections = listOf(inspection(linde, "2026-06-01"), inspection(akazie, "2026-06-12"), inspection(sold, "2026-06-01")),
            treatments = listOf(treatment(akazie, "2026-06-10", 20)),
            reminders = listOf(reminder("Honigraum", "2026-06-16", akazie), reminder("Gläser", "2026-12-01")),
        )

        assertEquals(
            listOf(
                DueItem.InspectionDue(linde, LocalDate.parse("2026-06-08")),
                DueItem.ReminderDue(reminder = list[1].let { (it as DueItem.ReminderDue).reminder }, colony = akazie),
                DueItem.InspectionDue(akazie, LocalDate.parse("2026-06-19")),
                DueItem.WithdrawalEnds(treatment = (list[3] as DueItem.WithdrawalEnds).treatment, colony = akazie, date = LocalDate.parse("2026-06-30")),
                DueItem.ReminderDue(reminder = (list[4] as DueItem.ReminderDue).reminder, colony = null),
            ),
            list,
        )
        assertEquals(listOf("Honigraum", "Gläser"), list.filterIsInstance<DueItem.ReminderDue>().map { it.reminder.title })
    }

    @Test
    fun `RM-37 a withdrawal end is listed until its day, done reminders are not listed`() {
        val endsToday = treatment(linde, "2026-06-05", 10)
        val ended = treatment(linde, "2026-06-01", 10)

        val list = items(treatments = listOf(endsToday, ended), reminders = listOf(reminder("Erledigt", "2026-06-10", done = true)))

        assertEquals(listOf(DueItem.WithdrawalEnds(endsToday, linde, today)), list)
    }

    @Test
    fun `RM-37 items of the same day keep a stable order`() {
        val list = items(
            inspections = listOf(inspection(linde, "2026-06-08"), inspection(akazie, "2026-06-08")),
            reminders = listOf(reminder("B", "2026-06-15"), reminder("A", "2026-06-15")),
        )

        assertEquals(
            listOf("Akazie", "Linde", "A", "B"),
            list.map { if (it is DueItem.ReminderDue) it.reminder.title else it.colony!!.name },
        )
    }
}
