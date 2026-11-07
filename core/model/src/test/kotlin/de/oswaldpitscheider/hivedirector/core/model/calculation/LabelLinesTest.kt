package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LabelLinesTest {

    private fun lines(width: Int, height: Int, name: Boolean = true, type: Boolean = true, appLine: Boolean = true) =
        LabelLines.place(width, height, name = name, type = type, appLine = appLine)

    private val notch = LabelShape.NOTCH_DIAMETER_MM

    private fun TextBox.bottom() = topMm + heightMm

    @Test
    fun `QR-28 the default label has the number between the upper notches, the name below it, the QR code and the app band`() {
        val label = lines(60, 65)
        val name = label.name!!
        val band = label.appBand!!

        assertTrue(label.number.xMm >= notch && label.number.xMm + label.number.widthMm <= 60 - notch)
        assertTrue(label.number.bottom() <= name.topMm)
        assertTrue(name.bottom() <= label.qrTopMm - label.fieldMm)
        assertEquals(30f, label.qrLeftMm + label.qrSideMm / 2, 0.01f)
        assertTrue(label.qrTopMm + label.qrSideMm + label.fieldMm <= band.topMm)
        assertEquals(65f - notch, band.topMm, 0.01f)
        assertTrue(band.text.xMm >= notch && band.text.xMm + band.text.widthMm <= 60 - notch)
    }

    @Test
    fun `QR-28 the type is a narrow strip along the left edge, between the notches, clear of the QR code`() {
        val label = lines(60, 65)
        val type = label.type!!

        assertTrue(type.xMm >= 0.5f && type.widthMm <= 3.5f)
        assertEquals(notch, type.topMm, 0.01f)
        assertEquals(65f - notch, type.bottom(), 0.01f)
        assertTrue(type.xMm + type.widthMm + 0.5f <= label.qrLeftMm - label.fieldMm)
    }

    @Test
    fun `QR-28 the QR code is as large as the centred room allows on the default label, whether or not the type is shown`() {
        assertTrue(lines(60, 65).qrSideMm >= 33.5f)
        assertEquals(lines(60, 65, type = false).qrSideMm, lines(60, 65, type = true).qrSideMm, 0.001f)
    }

    @Test
    fun `QR-28 the QR code is centred on the label, between the row of the number and the row of the band`() {
        listOf(60 to 65, 70 to 80, 100 to 120).forEach { (width, height) ->
            listOf(true, false).forEach { wanted ->
                val label = lines(width, height, name = wanted, type = wanted, appLine = wanted)

                assertEquals(height / 2f, label.qrTopMm + label.qrSideMm / 2, 0.01f)
            }
        }
    }

    @Test
    fun `QR-28 QR-33 without a name the number stands in the middle of the room above the QR code`() {
        val label = lines(60, 65, name = false)
        val fieldTop = label.qrTopMm - label.fieldMm

        assertNull(label.name)
        assertEquals(fieldTop / 2, label.number.topMm + label.number.heightMm / 2, 0.01f)
    }

    @Test
    fun `QR-28 QR-32 on a label too low to centre the QR code it stays below the number and the name`() {
        val label = lines(60, 40)

        assertTrue(label.name!!.bottom() <= label.qrTopMm - label.fieldMm)
        assertTrue(label.number.bottom() <= label.name!!.topMm)
    }

    @Test
    fun `QR-28 QR-32 a band too low for the full height is shorter, down to 6,5 mm, and the QR code keeps its size`() {
        val label = lines(40, 40)
        val band = label.appBand!!

        assertTrue(band.topMm >= label.qrTopMm + label.qrSideMm + label.fieldMm + 0.8f)
        assertTrue(40f - band.topMm >= 6.5f && 40f - band.topMm < 10f)
        assertEquals(lines(40, 40, appLine = false).qrSideMm, label.qrSideMm, 0.001f)
    }

    @Test
    fun `QR-28 on small labels the number gets smaller so that the QR code stays centred`() {
        listOf(40 to 40, 45 to 45, 50 to 50, 50 to 60, 60 to 60).forEach { (width, height) ->
            val label = lines(width, height)
            val name = label.name!!

            assertEquals(height / 2f, label.qrTopMm + label.qrSideMm / 2, 0.01f)
            assertTrue(label.number.heightMm >= 3.4f)
            assertTrue(name.heightMm >= 3f)
            assertTrue(label.number.bottom() <= name.topMm)
            assertTrue(name.bottom() <= label.qrTopMm - label.fieldMm)
        }
    }

    @Test
    fun `QR-32 lines that are not wanted are left out`() {
        val label = lines(60, 65, name = false, type = false, appLine = false)

        assertNull(label.name)
        assertNull(label.type)
        assertNull(label.appBand)
    }

    @Test
    fun `QR-32 on small labels the app line goes first, then the type, and number and name always stay`() {
        lines(45, 45).let {
            assertNotNull(it.appBand)
            assertNotNull(it.type)
            assertNotNull(it.name)
        }
        lines(40, 30).let {
            assertNull(it.appBand)
            assertNull(it.type)
            assertNotNull(it.name)
            assertTrue(it.number.heightMm > 0f)
        }
    }

    @Test
    fun `QR-32 the QR code is never made smaller to make room for a line`() {
        listOf(40 to 40, 50 to 55, 60 to 65, 70 to 40, 100 to 120).forEach { (width, height) ->
            assertEquals(lines(width, height, false, false, false).qrSideMm, lines(width, height).qrSideMm, 0.001f)
        }
    }
}
