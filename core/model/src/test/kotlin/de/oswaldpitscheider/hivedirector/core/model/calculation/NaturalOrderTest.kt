package de.oswaldpitscheider.hivedirector.core.model.calculation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class NaturalOrderTest {

    @Test
    fun `LO-07 numbers inside a text are compared as numbers`() {
        assertEquals(listOf("V-2", "V-10", "V-100"), listOf("V-100", "V-10", "V-2").sortedWith(NaturalOrder))
    }

    @Test
    fun `LO-07 case is ignored`() {
        assertEquals(listOf("akazie", "Linde", "raps"), listOf("raps", "Linde", "akazie").sortedWith(NaturalOrder))
    }

    @Test
    fun `LO-07 leading zeros do not change the order, prefixes sort as text`() {
        assertEquals(listOf("A-2", "A-010", "B-1", "Stand 9", "Stand 12"), listOf("Stand 12", "B-1", "A-010", "Stand 9", "A-2").sortedWith(NaturalOrder))
    }

    @Test
    fun `LO-07 a shorter text that is the start of a longer one comes first`() {
        assertEquals(listOf("V", "V-1", "V-1a"), listOf("V-1a", "V", "V-1").sortedWith(NaturalOrder))
    }
}
