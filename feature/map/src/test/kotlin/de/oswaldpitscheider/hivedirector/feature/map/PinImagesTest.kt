package de.oswaldpitscheider.hivedirector.feature.map

import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import org.junit.Assert.assertEquals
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

    @Test
    fun `AM-04 a very long name takes at most a quarter of the width on each side`() {
        val padding = PinImages.fitPadding(listOf("x".repeat(2000)), density = 1f, viewWidth = 400)

        assertEquals(100, padding.horizontal)
    }
}
