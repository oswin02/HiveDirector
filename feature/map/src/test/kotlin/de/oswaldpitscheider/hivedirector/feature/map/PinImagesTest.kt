package de.oswaldpitscheider.hivedirector.feature.map

import android.graphics.Color
import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PinImagesTest {
    private val position = GeoPoint(46.5, 11.3)

    @Test
    fun `AM-02 the placed marker has no empty label below it`() {
        val picture = PinImages.draw(MapPin(position, ""), density = 1f)

        assertEquals(picture.width, picture.height)
    }

    @Test
    fun `AM-04 the first view leaves room for the whole label at the edges`() {
        val label = "Bienenstand am oberen Kalterer Hang · 15"
        val picture = PinImages.draw(MapPin(position, label), density = 1f)

        val padding = PinImages.fitPadding(listOf("A · 1", label), density = 1f, viewWidth = 2000)

        assertTrue(padding.horizontal >= picture.width / 2)
        assertTrue(padding.vertical >= picture.height / 2)
    }

    /** Where the picture is drawn at all, without its colours. */
    private fun shape(pin: MapPin): List<Boolean> {
        val picture = PinImages.draw(pin, density = 2f)
        return List(picture.width * picture.height) { Color.alpha(picture.getPixel(it % picture.width, it / picture.width)) > 127 }
    }

    /** The white pixels well inside the picture, which make the sign. */
    private fun sign(pin: MapPin): List<Boolean> {
        val picture = PinImages.draw(pin, density = 2f)
        val width = picture.width / 2
        val height = picture.height / 2
        return List(width * height) { picture.getPixel(width / 2 + it % width, height / 2 + it / width) == Color.WHITE }
    }

    @Test
    fun `AM-14 a chosen station differs from another by shape, not only by colour`() {
        val station = MapPin(position, "", kind = PinKind.STATION)

        assertNotEquals(shape(station), shape(station.copy(flagged = true)))
        assertNotEquals(sign(station), sign(station.copy(flagged = true)))
    }

    @Test
    fun `AM-14 an apiary shown for orientation cannot be mistaken for a station`() {
        val apiary = shape(MapPin(position, "", kind = PinKind.APIARY_PLACE))

        assertNotEquals(apiary, shape(MapPin(position, "", kind = PinKind.STATION)))
        assertNotEquals(apiary, shape(MapPin(position, "", flagged = true, kind = PinKind.STATION)))
    }

    @Test
    fun `AM-14 merged stations differ from merged apiaries and show whether a chosen one is among them`() {
        val merged = MapPin(position, "3", cluster = true, kind = PinKind.STATION)

        assertNotEquals(shape(merged.copy(kind = PinKind.APIARY)), shape(merged))
        assertNotEquals(sign(merged), sign(merged.copy(flagged = true)))
    }

    @Test
    fun `AM-14 a tap reaches the station under an apiary shown for orientation`() {
        val pins = listOf(MapPin(position, "A", kind = PinKind.APIARY_PLACE), MapPin(position, "", kind = PinKind.STATION))

        assertEquals(1, tappedPin(listOf(0, 1), pins))
        assertNull(tappedPin(listOf(0), pins))
    }

    @Test
    fun `AM-04 a very long name takes at most a quarter of the width on each side`() {
        val padding = PinImages.fitPadding(listOf("x".repeat(2000)), density = 1f, viewWidth = 400)

        assertEquals(100, padding.horizontal)
    }
}
