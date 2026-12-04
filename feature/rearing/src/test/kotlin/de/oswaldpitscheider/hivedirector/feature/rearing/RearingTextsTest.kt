package de.oswaldpitscheider.hivedirector.feature.rearing

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.calculation.OpeningHours
import de.oswaldpitscheider.hivedirector.core.model.calculation.StationVisit
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalTime

// RS-06, RS-28: the title and notes of the tasks of a series.
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en-rGB")
class RearingTextsTest {

    private val texts = ResourceRearingTaskTexts(ApplicationProvider.getApplicationContext<Application>())
    private val hours = listOf(OpeningHours(LocalTime.of(8, 0), LocalTime.of(12, 0)), OpeningHours(LocalTime.of(14, 0), LocalTime.of(16, 0)))

    @Test
    fun `RS-28 the notes of a station task hold the opening times of the day, the meeting point and the rules`() {
        val text = texts.of(RearingStep.TO_STATION, "2026-1", StationVisit(hours, "Bridge", "No drones"))

        assertEquals("Bring the mating nucs to the station · 2026-1", text.title)
        assertEquals("Opening times: 08:00–12:00, 14:00–16:00\nMeeting point: Bridge\nRules and notes: No drones", text.notes)
    }

    @Test
    fun `RS-28 what the station does not say is left out`() {
        assertEquals("", texts.of(RearingStep.FROM_STATION, "2026-1", StationVisit(emptyList(), null, null)).notes)
    }

    @Test
    fun `RS-06 the eggs keep their own notes`() {
        assertEquals("Mark the laying queens.", texts.of(RearingStep.LAYING, "2026-1", null).notes)
    }
}
