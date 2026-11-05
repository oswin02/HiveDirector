package de.oswaldpitscheider.hivedirector.navigation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// LO-16: the app opens on the area used last; at the first start the number of apiaries decides.
class StartAreaTest {

    @Test
    fun `LO-16 the area used last is opened again, whatever the number of apiaries`() {
        assertEquals(TopLevelDestination.DUE, StartArea.of("DUE", apiaryCount = 20))
        assertEquals(TopLevelDestination.APIARIES, StartArea.of("APIARIES", apiaryCount = 1))
        assertEquals(TopLevelDestination.MORE, StartArea.of("MORE", apiaryCount = 0))
    }

    @Test
    fun `LO-16 at the first start up to three apiaries open the colonies, more open the apiaries`() {
        assertEquals(TopLevelDestination.COLONIES, StartArea.of(null, apiaryCount = 0))
        assertEquals(TopLevelDestination.COLONIES, StartArea.of(null, apiaryCount = 3))
        assertEquals(TopLevelDestination.APIARIES, StartArea.of(null, apiaryCount = 4))
    }

    @Test
    fun `LO-16 a name that is no area any more counts as none used`() {
        assertEquals(TopLevelDestination.COLONIES, StartArea.of("HIVES", apiaryCount = 2))
        assertEquals(TopLevelDestination.APIARIES, StartArea.of("", apiaryCount = 10))
    }
}
