package de.oswaldpitscheider.hivedirector.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CombChangesTest {

    @Test
    fun `IN-14 each kind is read and set on its own`() {
        val changes = CombChanges.NONE.with(CombKind.FOUNDATION, 2).with(CombKind.BROOD_COMBS, -1)

        assertEquals(CombChanges(foundation = 2, broodCombs = -1), changes)
        assertEquals(listOf(0, 2, -1, 0), CombKind.entries.map(changes::get))
    }

    @Test
    fun `IN-15 the kinds other than 0 in the order of the form, with their sign`() {
        val changes = CombChanges(combs = 0, foundation = 2, broodCombs = -1, foodCombs = 3)

        assertEquals(listOf(CombKind.FOUNDATION to 2, CombKind.BROOD_COMBS to -1, CombKind.FOOD_COMBS to 3), changes.entries)
        assertEquals(listOf("+2", "\u22121", "0"), listOf(2, -1, 0).map(CombChanges::signed))
    }
}
