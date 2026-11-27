package de.oswaldpitscheider.hivedirector.feature.hives

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SwipeOrderTest {

    private val order = SwipeOrder(listOf("a", "b", "c"), start = "b")

    @Test
    fun `HM-46 LO-18 the pages are the list in its order and the page opened is the start page`() {
        assertEquals(listOf("a", "b", "c"), order.pages)
        assertEquals(1, order.startPage)
        assertTrue(order.swipes)
    }

    @Test
    fun `HM-46 LO-18 swiping goes to the neighbours and does not wrap around at the ends`() {
        assertEquals("a", order.previous("b"))
        assertEquals("c", order.next("b"))
        assertNull(order.previous("a"))
        assertNull(order.next("c"))
    }

    @Test
    fun `HM-47 a page that is not in the list stays one page without swiping`() {
        val single = SwipeOrder(listOf("a", "b"), start = "z")

        assertEquals(listOf("z"), single.pages)
        assertEquals(0, single.startPage)
        assertFalse(single.swipes)
    }

    @Test
    fun `HM-47 an empty list, as long as it is read, shows the page opened alone`() {
        val loading = SwipeOrder(emptyList(), start = "a")

        assertEquals(listOf("a"), loading.pages)
        assertFalse(loading.swipes)
    }

    @Test
    fun `LO-18 a single apiary does not swipe`() {
        assertFalse(SwipeOrder(listOf("a"), start = "a").swipes)
    }
}
