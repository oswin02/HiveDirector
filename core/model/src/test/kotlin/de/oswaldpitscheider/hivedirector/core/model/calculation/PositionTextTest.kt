package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

// AL-04, AL-05: positions in text from other apps.
class PositionTextTest {

    private val home = GeoPoint(46.7152, 11.6562)

    @Test
    fun `AL-04 a pair separated by comma, comma and space, semicolon, space or a line break is read`() {
        listOf(
            "46.7152, 11.6562",
            "46.7152,11.6562",
            "46.7152;11.6562",
            "46.7152; 11.6562",
            "46.7152 11.6562",
            "46.7152\n11.6562",
            "  46.7152 ,  11.6562  ",
        ).forEach { assertEquals(home, PositionText.pasted(it), it) }
    }

    @Test
    fun `AL-04 a comma as decimal separator is read when the pair is separated by a semicolon, a space or a line break`() {
        listOf("46,7152; 11,6562", "46,7152 11,6562", "46,7152\n11,6562", "46,7152;11,6562")
            .forEach { assertEquals(home, PositionText.pasted(it), it) }
    }

    @Test
    fun `AL-04 negative values and whole numbers are read`() {
        assertEquals(GeoPoint(-33.8688, 151.2093), PositionText.pasted("-33.8688, 151.2093"))
        assertEquals(GeoPoint(46.0, -11.0), PositionText.pasted("46, -11"))
    }

    @Test
    fun `AL-04 values out of range and other texts change nothing`() {
        listOf(
            "91.0, 11.0", "-90.5, 11.0", "46.0, 181.0", "46.0, -180.5",
            "", "   ", "hello", "46.7152", "46.7152, 11.6562, 5", "46.7152, abc", "https://example.com", "46.7152,11.6562 and more",
        ).forEach { assertNull(PositionText.pasted(it), it) }
    }

    @Test
    fun `AL-04 the limits themselves are allowed`() {
        assertEquals(GeoPoint(90.0, 180.0), PositionText.pasted("90, 180"))
        assertEquals(GeoPoint(-90.0, -180.0), PositionText.pasted("-90, -180"))
    }

    @Test
    fun `AL-05 a geo link is read, with a zoom, a query or a label`() {
        assertEquals(home, PositionText.shared("geo:46.7152,11.6562"))
        assertEquals(home, PositionText.shared("geo:46.7152,11.6562?z=17"))
        assertEquals(home, PositionText.shared("geo:0,0?q=46.7152,11.6562(Hiebler)"))
        assertEquals(home, PositionText.shared("geo:46.7152,11.6562;u=35"))
    }

    @Test
    fun `AL-05 an OpenStreetMap link is read from its marker or from the map position`() {
        assertEquals(home, PositionText.shared("https://www.openstreetmap.org/?mlat=46.7152&mlon=11.6562#map=17/46.7152/11.6562"))
        assertEquals(home, PositionText.shared("https://www.openstreetmap.org/?mlat=46.7152&mlon=11.6562"))
        assertEquals(home, PositionText.shared("https://www.openstreetmap.org/#map=17/46.71520/11.65620"))
        assertEquals(GeoPoint(46.0, 11.0), PositionText.shared("https://www.openstreetmap.org/?mlat=46&mlon=11&zoom=15"))
    }

    @Test
    fun `AL-05 a Google Maps address with coordinates is read, the pin before the query before the map centre`() {
        assertEquals(home, PositionText.shared("https://www.google.com/maps/@46.7152,11.6562,17z"))
        assertEquals(home, PositionText.shared("https://www.google.com/maps/search/?api=1&query=46.7152,11.6562"))
        assertEquals(home, PositionText.shared("https://www.google.com/maps?q=46.7152,11.6562"))
        assertEquals(home, PositionText.shared("https://maps.google.com/?q=46.7152,11.6562"))
        assertEquals(home, PositionText.shared("https://www.google.com/maps/search/?api=1&query=46.7152%2C11.6562"))
        // A place: the pin (!3d, !4d), not the centre of the shown map (@).
        assertEquals(
            home,
            PositionText.shared("https://www.google.com/maps/place/Hiebler/@46.9,11.9,17z/data=!3m1!4b1!4m6!3m5!1s0x1:0x2!8m2!3d46.7152!4d11.6562"),
        )
    }

    @Test
    fun `AL-05 the link may stand in a text with other words, and plain coordinates are read like a paste`() {
        assertEquals(home, PositionText.shared("Hiebler\nhttps://www.google.com/maps/@46.7152,11.6562,17z\nSent from Maps"))
        assertEquals(home, PositionText.shared("Look here: geo:46.7152,11.6562 thanks"))
        assertEquals(home, PositionText.shared("46.7152, 11.6562"))
    }

    @Test
    fun `AL-05 a short link and other text without a position give nothing`() {
        listOf(
            "https://maps.app.goo.gl/AbCdEf123",
            "Dropped pin\nhttps://maps.app.goo.gl/AbCdEf123",
            "https://goo.gl/maps/xyz",
            "hello",
            "",
            "geo:91,11",
            "https://www.google.com/maps/@46.7152,200.0,17z",
            "https://www.openstreetmap.org/?mlat=abc&mlon=11",
        ).forEach { assertNull(PositionText.shared(it), it) }
    }
}
