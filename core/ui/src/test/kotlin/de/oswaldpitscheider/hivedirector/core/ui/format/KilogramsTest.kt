package de.oswaldpitscheider.hivedirector.core.ui.format

import de.oswaldpitscheider.hivedirector.core.model.Grams
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.util.Locale

class KilogramsTest {

    @Test
    fun `HV-06 amounts are shown in kg with the decimal separator of the language and no trailing zeros`() {
        assertEquals("12,5", formatKilograms(Grams(12_500), Locale.GERMAN))
        assertEquals("12.5", formatKilograms(Grams(12_500), Locale.ENGLISH))
        assertEquals("0,125", formatKilograms(Grams(125), Locale.GERMAN))
        assertEquals("1234", formatKilograms(Grams(1_234_000), Locale.GERMAN))
    }

    @Test
    fun `HV-04 an amount for editing uses the same form, which the input accepts again`() {
        assertEquals("7,05", formatKilograms(Grams(7_050), Locale.GERMAN))
    }
}
