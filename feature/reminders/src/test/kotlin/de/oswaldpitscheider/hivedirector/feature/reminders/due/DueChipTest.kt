package de.oswaldpitscheider.hivedirector.feature.reminders.due

import de.oswaldpitscheider.hivedirector.core.ui.component.NoteTone
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.Locale

class DueChipTest {

    @Test
    fun `LF-07 the date chip shows the short weekday and the day`() {
        val date = LocalDate.parse("2026-11-11")

        assertEquals("Wed 11.11.", dueChipDate(date, Locale.ENGLISH))
        assertEquals("Mi. 11.11.", dueChipDate(date, Locale.GERMAN))
    }

    @Test
    fun `LF-07 the chip is coloured by its group`() {
        assertEquals(NoteTone.ERROR, DueGroup.OVERDUE.tone)
        assertEquals(NoteTone.PRIMARY, DueGroup.THIS_WEEK.tone)
        assertEquals(NoteTone.NEUTRAL, DueGroup.LATER.tone)
    }
}
