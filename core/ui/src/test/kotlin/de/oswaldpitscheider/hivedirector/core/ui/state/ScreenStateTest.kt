package de.oswaldpitscheider.hivedirector.core.ui.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// Screens and navigation, principles: every screen handles loading, content and empty.
class ScreenStateTest {

    @Test
    fun `an empty list becomes the empty state`() {
        val state = emptyList<String>().toScreenState()

        assertEquals(ScreenState.Empty, state)
    }

    @Test
    fun `a list with items becomes content`() {
        val state = listOf("A", "B").toScreenState()

        assertEquals(ScreenState.Content(listOf("A", "B")), state)
    }

    @Test
    fun `a missing item becomes the empty state`() {
        val state = (null as String?).toScreenState()

        assertEquals(ScreenState.Empty, state)
    }

    @Test
    fun `a present item becomes content`() {
        val state = "Hive 7".toScreenState()

        assertEquals(ScreenState.Content("Hive 7"), state)
    }
}
