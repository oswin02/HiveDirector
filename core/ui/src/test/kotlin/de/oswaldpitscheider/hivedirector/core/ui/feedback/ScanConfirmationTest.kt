package de.oswaldpitscheider.hivedirector.core.ui.feedback

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ScanConfirmationTest {

    @Test
    fun `WA-08 a scan is confirmed with a vibration and a tone when the phone rings`() {
        assertEquals(ConfirmationCue(vibrate = true, tone = true), confirmationCue(RingerMode.Normal))
    }

    @Test
    fun `WA-08 the tone stays off when the phone is silent or set to vibrate`() {
        assertEquals(ConfirmationCue(vibrate = true, tone = false), confirmationCue(RingerMode.Vibrate))
        assertEquals(ConfirmationCue(vibrate = true, tone = false), confirmationCue(RingerMode.Silent))
    }
}
