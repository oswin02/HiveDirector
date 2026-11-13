package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// TT-07: the entries as CSV.
class TimeCsvTest {

    private val hans = UUID.fromString("00000000-0000-4000-8000-000000000011")
    private val linde = UUID.fromString("00000000-0000-4000-8000-0000000000a1")
    private val header = listOf("Date", "Person", "Activity", "Apiary", "Colony", "Minutes", "Hours", "Notes")

    private fun csv(vararg entries: TimeEntry) = TimeCsv.of(
        header, entries.toList(), person = { "Hans" }, activity = { it.name.lowercase() }, apiary = { "Linde" }, colony = { "Akazie" },
    )

    @Test
    fun `TT-07 the CSV has the columns of the spec, one line per entry, oldest first, and hours with a dot`() {
        val later = TimeEntry(testMeta(), hans, LocalDate.of(2026, 8, 2), 45, ActivityType.HARVEST, notes = "Honigraum")
        val earlier = TimeEntry(testMeta(), hans, LocalDate.of(2026, 8, 1), 135, ActivityType.INSPECTION, apiaryId = linde)

        assertEquals(
            "Date,Person,Activity,Apiary,Colony,Minutes,Hours,Notes\n" +
                "2026-08-01,Hans,inspection,Linde,,135,2.25,\n" +
                "2026-08-02,Hans,harvest,,,45,0.75,Honigraum\n",
            csv(later, earlier),
        )
    }

    @Test
    fun `TT-07 a colony fills its column`() {
        val entry = TimeEntry(testMeta(), hans, LocalDate.of(2026, 8, 1), 60, ActivityType.FEEDING, colonyId = UUID.randomUUID())

        assertEquals("2026-08-01,Hans,feeding,,Akazie,60,1.00,", csv(entry).lines()[1])
    }

    @Test
    fun `TT-07 text with a comma, a quote or a line break is quoted`() {
        val entry = TimeEntry(testMeta(), hans, LocalDate.of(2026, 8, 1), 60, ActivityType.OTHER, notes = "Zange, \"neu\"\nund Zucker")

        assertEquals("2026-08-01,Hans,other,,,60,1.00,\"Zange, \"\"neu\"\"\nund Zucker\"\n", csv(entry).substringAfter("\n"))
    }

    @Test
    fun `TT-07 text that a spreadsheet would run as a formula is made harmless`() {
        val entry = TimeEntry(testMeta(), hans, LocalDate.of(2026, 8, 1), 60, ActivityType.OTHER, notes = "=1+1")

        assertEquals("2026-08-01,Hans,other,,,60,1.00,'=1+1", csv(entry).lines()[1])
    }

    @Test
    fun `TT-07 without entries the CSV holds the header only`() {
        assertEquals("Date,Person,Activity,Apiary,Colony,Minutes,Hours,Notes\n", csv())
    }
}
