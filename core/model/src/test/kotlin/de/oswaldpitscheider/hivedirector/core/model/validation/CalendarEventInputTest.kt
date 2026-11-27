package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

// CA-01, CA-04: what an event needs.
class CalendarEventInputTest {

    private val start = LocalDate.of(2026, 6, 10)
    private val input = CalendarEventInput.new(start).copy(title = "Chestnut")

    @Test
    fun `CA-01 a new event starts on the given day without a title`() {
        val new = CalendarEventInput.new(start)

        assertEquals(start, new.startDate)
        assertNull(new.endDate)
        new.toEntity(testMeta()).assertRejectedWithExactly(ValidationError.TITLE_MISSING)
    }

    @Test
    fun `CA-01 the values are saved trimmed`() {
        val apiaryId = UUID(0, 5)
        val record = input.copy(
            title = "  Migration  ", endDate = start.plusDays(20), startTime = LocalTime.of(20, 0), apiaryId = apiaryId, notes = "  Truck  ",
        ).toEntity(testMeta()).valid()

        assertEquals("Migration", record.title)
        assertEquals(start.plusDays(20), record.endDate)
        assertEquals(LocalTime.of(20, 0), record.startTime)
        assertEquals(apiaryId, record.apiaryId)
        assertEquals("Truck", record.notes)
    }

    @Test
    fun `CA-01 a title of more than 60 characters is rejected`() {
        input.copy(title = "x".repeat(61)).toEntity(testMeta()).assertRejectedWithExactly(ValidationError.EVENT_TITLE_TOO_LONG)
        input.copy(title = "x".repeat(60)).toEntity(testMeta()).valid()
    }

    @Test
    fun `CA-01 a start date in the past is saved`() {
        input.copy(startDate = LocalDate.of(2020, 1, 1)).toEntity(testMeta()).valid()
    }

    @Test
    fun `CA-01 an end date before the start date is rejected, the same day is saved`() {
        input.copy(endDate = start.minusDays(1)).toEntity(testMeta()).assertRejectedWithExactly(ValidationError.END_BEFORE_START)
        input.copy(endDate = start).toEntity(testMeta()).valid()
    }

    @Test
    fun `CA-01 an end date more than 366 days after the start date is rejected`() {
        input.copy(endDate = start.plusDays(366)).toEntity(testMeta()).valid()
        input.copy(endDate = start.plusDays(367)).toEntity(testMeta()).assertRejectedWithExactly(ValidationError.EVENT_TOO_LONG)
    }

    @Test
    fun `CA-01 an event names at most one of an apiary and a colony`() {
        input.copy(apiaryId = UUID(0, 1)).toEntity(testMeta()).valid()
        input.copy(colonyId = UUID(0, 2)).toEntity(testMeta()).valid()
        input.copy(apiaryId = UUID(0, 1), colonyId = UUID(0, 2)).toEntity(testMeta()).assertRejectedWithExactly(ValidationError.TOO_MANY_SUBJECTS)
    }
}
