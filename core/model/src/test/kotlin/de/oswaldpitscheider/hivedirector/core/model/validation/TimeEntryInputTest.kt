package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.ACTIVITY_MISSING
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.DATE_IN_FUTURE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.DURATION_OUT_OF_RANGE
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError.TOO_MANY_SUBJECTS
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// TT-01, TT-02: a time entry.
class TimeEntryInputTest {

    private val today = LocalDate.of(2026, 11, 12)
    private val person = UUID.fromString("00000000-0000-4000-8000-000000000011")
    private val input = TimeEntryInput(date = today, minutes = 90, activity = ActivityType.INSPECTION)

    @Test
    fun `TT-01 an entry needs a date, a duration and an activity, and belongs to the person`() {
        val saved = input.toEntity(testMeta(), person, today).valid()

        assertEquals(person, saved.personId)
        assertEquals(90, saved.durationMinutes)
        assertEquals(ActivityType.INSPECTION, saved.activity)
        assertNull(saved.apiaryId)
    }

    @Test
    fun `TT-01 the duration is 1 to 1440 minutes`() {
        input.copy(minutes = 0).toEntity(testMeta(), person, today).assertRejectedWithExactly(DURATION_OUT_OF_RANGE)
        input.copy(minutes = null).toEntity(testMeta(), person, today).assertRejectedWithExactly(DURATION_OUT_OF_RANGE)
        input.copy(minutes = 1441).toEntity(testMeta(), person, today).assertRejectedWithExactly(DURATION_OUT_OF_RANGE)
        input.copy(minutes = 1).toEntity(testMeta(), person, today).valid()
        input.copy(minutes = 1440).toEntity(testMeta(), person, today).valid()
    }

    @Test
    fun `TT-01 the date is not in the future`() {
        input.copy(date = today.plusDays(1)).toEntity(testMeta(), person, today).assertRejectedWithExactly(DATE_IN_FUTURE)
    }

    @Test
    fun `TT-02 an activity is required`() {
        input.copy(activity = null).toEntity(testMeta(), person, today).assertRejectedWithExactly(ACTIVITY_MISSING)
    }

    @Test
    fun `TT-01 an entry names an apiary or a colony, not both`() {
        val apiary = UUID.randomUUID()
        val colony = UUID.randomUUID()

        input.copy(apiaryId = apiary).toEntity(testMeta(), person, today).valid()
        input.copy(colonyId = colony).toEntity(testMeta(), person, today).valid()
        input.copy(apiaryId = apiary, colonyId = colony).toEntity(testMeta(), person, today).assertRejectedWithExactly(TOO_MANY_SUBJECTS)
    }

    @Test
    fun `TT-01 notes are trimmed and empty ones are not set`() {
        assertEquals("Honigraum", input.copy(notes = " Honigraum ").toEntity(testMeta(), person, today).valid().notes)
        assertNull(input.copy(notes = "  ").toEntity(testMeta(), person, today).valid().notes)
    }
}
