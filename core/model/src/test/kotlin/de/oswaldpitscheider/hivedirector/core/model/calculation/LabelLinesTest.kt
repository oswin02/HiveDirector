package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LabelLinesTest {

    private fun lines(width: Int, height: Int, details: Boolean = true, appLine: Boolean = true) =
        LabelLines.place(width, height, details = details, appLine = appLine)

    @Test
    fun `QR-28 the default label has the name between the upper notches, the QR code in the middle, the details and the app band`() {
        val label = lines(60, 65)
        val notch = LabelShape.NOTCH_DIAMETER_MM

        assertTrue(label.name.xMm >= notch && label.name.xMm + label.name.widthMm <= 60 - notch)
        assertTrue(label.name.topMm + label.name.heightMm <= label.qrTopMm)
        assertEquals(30f, label.qrLeftMm + label.qrSideMm / 2, 0.01f)
        val details = label.details!!
        val band = label.appBand!!
        assertTrue(label.qrTopMm + label.qrSideMm <= details.topMm)
        assertTrue(details.topMm + details.heightMm <= band.topMm)
        assertEquals(65f - notch, band.topMm, 0.01f)
        assertTrue(band.text.xMm >= notch && band.text.xMm + band.text.widthMm <= 60 - notch)
    }

    @Test
    fun `QR-32 lines that are not wanted are left out`() {
        val label = lines(60, 65, details = false, appLine = false)

        assertNull(label.details)
        assertNull(label.appBand)
    }

    @Test
    fun `QR-32 on small labels the app line goes first, then the number and type, the name always stays`() {
        lines(45, 45).let {
            assertNull(it.appBand)
            assertNotNull(it.details)
        }
        lines(40, 30).let {
            assertNull(it.appBand)
            assertNull(it.details)
            assertTrue(it.name.heightMm > 0f)
        }
    }

    @Test
    fun `QR-32 the QR code is never made smaller to make room for a line`() {
        listOf(40 to 40, 50 to 55, 60 to 65, 70 to 40, 100 to 120).forEach { (width, height) ->
            assertEquals(lines(width, height, false, false).qrSideMm, lines(width, height).qrSideMm)
        }
    }
}
