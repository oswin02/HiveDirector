package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// VL-08: the trips of a year as CSV and as pages of a PDF.
class TripCsvTest {

    private val hans = UUID.fromString("00000000-0000-4000-8000-000000000011")
    private val pickup = UUID.fromString("00000000-0000-4000-8000-0000000000b1")
    private val linde = UUID.fromString("00000000-0000-4000-8000-0000000000a1")
    private val header = listOf("Date", "Person", "Vehicle", "From", "To", "Purpose", "Start reading", "End reading", "Kilometres")

    private fun csv(vararg trips: Trip) = TripCsv.of(header, trips.toList(), person = { "Hans" }, vehicle = { "Pickup" }, apiary = { "Linde" }, home = "Home")

    @Test
    fun `VL-08 the CSV has one line per trip, oldest first, with apiary names or free text`() {
        val later = Trip(testMeta(), hans, pickup, LocalDate.of(2026, 8, 2), 12, toText = "Markt, Bozen", purpose = "Verkauf")
        val earlier = Trip(testMeta(), hans, pickup, LocalDate.of(2026, 8, 1), 30, 1000, 1030, fromApiaryId = linde, toText = "Vereinshaus")

        assertEquals(
            "Date,Person,Vehicle,From,To,Purpose,Start reading,End reading,Kilometres\n" +
                "2026-08-01,Hans,Pickup,Linde,Vereinshaus,,1000,1030,30\n" +
                "2026-08-02,Hans,Pickup,,\"Markt, Bozen\",Verkauf,,,12\n",
            csv(later, earlier),
        )
    }

    @Test
    fun `VL-10 a start or destination at home is written as the word for home`() {
        val trip = Trip(testMeta(), hans, pickup, LocalDate.of(2026, 8, 1), 3, fromHome = true, toHome = true)

        assertEquals("2026-08-01,Hans,Pickup,Home,Home,,,,3", csv(trip).lines()[1])
    }

    @Test
    fun `VL-08 text that a spreadsheet would run as a formula gets a quote in front`() {
        val trip = Trip(testMeta(), hans, pickup, LocalDate.of(2026, 8, 1), 3, purpose = "=1+1")

        assertEquals("'=1+1", csv(trip).lines()[1].split(",")[5])
    }

    @Test
    fun `VL-08 the pages of the PDF hold the rows in order, and an empty list still makes one page`() {
        assertEquals(listOf(listOf(1, 2), listOf(3, 4), listOf(5)), ReportPages.of(listOf(1, 2, 3, 4, 5), perPage = 2))
        assertEquals(listOf(emptyList<Int>()), ReportPages.of(emptyList<Int>(), perPage = 2))
    }
}
