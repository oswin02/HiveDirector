package de.oswaldpitscheider.hivedirector.core.model.weather

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

// GD-08 of docs/02-features/growing-degree-sum.md, followed by AM-15.
class ChosenStationsTest {
    private fun chosen(code: String) = ChosenStation(code, "name $code")

    private val three = listOf(chosen("a"), chosen("b"), chosen("c"))

    @Test
    fun `GD-08 a station is added at the end, never twice and never as a sixth`() {
        assertEquals(three + chosen("d"), ChosenStations.add(three, chosen("d")))
        assertNull(ChosenStations.add(three, chosen("b")))
        assertNull(ChosenStations.add(three + chosen("d") + chosen("e"), chosen("f")))
    }

    @Test
    fun `GD-08 a removal remembers the place of the station`() {
        val removal = ChosenStations.remove(three, "b")

        assertEquals(Removal(listOf(chosen("a"), chosen("c")), RemovedStation(1, chosen("b"))), removal)
        assertNull(ChosenStations.remove(three, "x"))
    }

    @Test
    fun `GD-08 undo puts the station back at its place`() {
        val removed = RemovedStation(1, chosen("b"))

        assertEquals(three, ChosenStations.restore(listOf(chosen("a"), chosen("c")), removed))
        assertEquals(listOf(chosen("b")), ChosenStations.restore(emptyList(), removed))
    }

    @Test
    fun `GD-08 undo changes nothing when the station is back or five others are chosen`() {
        val removed = RemovedStation(1, chosen("b"))

        assertNull(ChosenStations.restore(three, removed))
        assertNull(ChosenStations.restore(listOf("c", "d", "e", "f", "g").map(::chosen), removed))
    }
}
