package de.oswaldpitscheider.hivedirector.core.ui.format

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.Locale

class EuroInputTest {

    @Test
    fun `MO-01 an amount in a form has two decimals when it has cents, none when it is whole`() {
        assertEquals("6,50", formatEuroInput(650, Locale.GERMAN))
        assertEquals("6.50", formatEuroInput(650, Locale.ENGLISH))
        assertEquals("0,05", formatEuroInput(5, Locale.GERMAN))
        assertEquals("8", formatEuroInput(800, Locale.GERMAN))
        assertEquals("1234,99", formatEuroInput(123_499, Locale.GERMAN))
    }
}
