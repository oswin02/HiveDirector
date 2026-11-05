package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// AL-10: the geo link for "Navigate".
class GeoLinkTest {

    @Test
    fun `AL-10 the link holds the coordinates and the name as the label of the marker`() {
        assertEquals("geo:46.7152,11.6562?q=46.7152,11.6562(Obstwiese)", GeoLink.of(46.7152, 11.6562, "Obstwiese"))
    }

    @Test
    fun `AL-10 spaces, umlauts and brackets in the name are encoded`() {
        assertEquals(
            "geo:46.7152,11.6562?q=46.7152,11.6562(Gro%C3%9Fe%20Blaue%20%28Hof%29)",
            GeoLink.of(46.7152, 11.6562, "Große Blaue (Hof)"),
        )
    }

    @Test
    fun `AL-10 negative coordinates and tiny values are written as plain numbers`() {
        assertEquals("geo:-33.8688,151.2093?q=-33.8688,151.2093(Sydney)", GeoLink.of(-33.8688, 151.2093, "Sydney"))
        assertEquals("geo:0.00001,-0.5?q=0.00001,-0.5(Null)", GeoLink.of(0.00001, -0.5, "Null"))
    }
}
