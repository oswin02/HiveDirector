package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LabelLinesTest {

    private fun lines(width: Int, height: Int, number: Boolean = true, type: Boolean = true, appLine: Boolean = true) =
        LabelLines.place(width, height, number = number, type = type, appLine = appLine)

    @Test
    fun `QR-28 the default label shows the QR code, the name, the number, the type and the line with the app icon, top to bottom`() {
        val label = lines(60, 65)

        val number = label.number!!
        val type = label.type!!
        val appLine = label.appLine!!
        assertTrue(label.qrTopMm + label.qrSideMm <= label.name.topMm)
        assertTrue(label.name.topMm + label.name.heightMm <= number.topMm)
        assertTrue(number.topMm + number.heightMm <= type.topMm)
        assertTrue(type.topMm + type.heightMm <= appLine.topMm)
        assertTrue(appLine.topMm + appLine.heightMm <= 65f)
        assertTrue(label.name.heightMm > number.heightMm)
    }

    @Test
    fun `QR-32 lines that are not wanted are left out`() {
        val label = lines(60, 65, number = false, type = false, appLine = false)

        assertNull(label.number)
        assertNull(label.type)
        assertNull(label.appLine)
    }

    @Test
    fun `QR-32 on small labels the line with the app icon goes first, then the type, then the number, the name always stays`() {
        lines(40, 40).let {
            assertNotNull(it.number)
            assertNotNull(it.type)
            assertNull(it.appLine)
        }
        lines(30, 30).let {
            assertNotNull(it.number)
            assertNull(it.type)
            assertNull(it.appLine)
        }
        lines(25, 25).let {
            assertNull(it.number)
            assertNull(it.type)
            assertNull(it.appLine)
            assertTrue(it.name.topMm + it.name.heightMm <= 25f)
        }
    }

    @Test
    fun `QR-32 the QR code is never made smaller to make room for a line`() {
        listOf(25 to 25, 40 to 40, 60 to 65, 70 to 30).forEach { (width, height) ->
            assertEquals(lines(width, height, false, false, false).qrSideMm, lines(width, height).qrSideMm)
        }
    }
}
