package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.KoerungCount
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount.COLOUR_BLACK
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount.COLOUR_GREY
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount.FELT_BROAD
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount.FELT_EQUAL
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount.FELT_NARROW
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount.HAIR_LONG
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount.HAIR_MEDIUM
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount.HAIR_SHORT
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount.WORKER_MARK_E
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount.WORKER_MARK_OE
import de.oswaldpitscheider.hivedirector.core.model.KoerungCount.WORKER_MARK_R
import de.oswaldpitscheider.hivedirector.core.model.KoerungTrait
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// KO-02, KO-03, KO-04: the shares of a trait and their check against the limits.
class KoerungTest {

    @Test
    fun `KO-04 the shares come from the counts as entered, 35 short and 15 medium give 70 and 30 percent`() {
        val shares = Koerung.shares(mapOf(HAIR_SHORT to 35, HAIR_MEDIUM to 15), KoerungTrait.HAIR_LENGTH)!!

        assertEquals(mapOf(HAIR_SHORT to 70.0, HAIR_MEDIUM to 30.0, HAIR_LONG to 0.0), shares.associate { it.count to it.percent })
        assertEquals(50, shares.first().counted)
    }

    @Test
    fun `KO-02 KO-04 the shares of one trait add up to 100 within one, rounded to one place`() {
        val shares = Koerung.shares(mapOf(FELT_BROAD to 1, FELT_EQUAL to 1, FELT_NARROW to 1), KoerungTrait.FELT_BAND)!!

        assertEquals(33.3, shares.first().percent)
        assertTrue(shares.sumOf { it.percent } in 99.0..101.0)
        assertTrue(shares.all { it.percent in 0.0..100.0 })
    }

    @Test
    fun `KO-04 a trait without counts has no shares`() {
        assertNull(Koerung.shares(emptyMap(), KoerungTrait.HAIR_LENGTH))
        assertNull(Koerung.shares(mapOf(HAIR_SHORT to 0), KoerungTrait.HAIR_LENGTH))
        assertNull(Koerung.shares(mapOf(FELT_EQUAL to 5), KoerungTrait.HAIR_LENGTH))
    }

    @Test
    fun `KO-03 medium hair up to 30 percent and no long hair is within the limits`() {
        val within = Koerung.checks(mapOf(HAIR_SHORT to 35, HAIR_MEDIUM to 15)).first { it.count == HAIR_MEDIUM }
        val longHair = Koerung.checks(mapOf(HAIR_SHORT to 49, HAIR_LONG to 1)).first { it.count == HAIR_LONG }

        assertEquals(30, within.maxPercent)
        assertTrue(within.within)
        assertEquals(KoerungSource.DIB, within.source)
        assertEquals(0, longHair.maxPercent)
        assertFalse(longHair.within)
    }

    @Test
    fun `KO-03 a limit is checked on the exact share, not on the rounded one`() {
        // 14 of 45 is 31.1 percent; 30.04 would round to 30.0 but must still fail: 3004 of 10000.
        assertFalse(Koerung.checks(mapOf(HAIR_SHORT to 6996, HAIR_MEDIUM to 3004)).first { it.count == HAIR_MEDIUM }.within)
        assertTrue(Koerung.checks(mapOf(HAIR_SHORT to 7, HAIR_MEDIUM to 3)).first { it.count == HAIR_MEDIUM }.within)
    }

    @Test
    fun `KO-03 the felt band ff up to 50 percent and f none, the guide limits corners E 30 and rings 0 and a grey colour`() {
        val checks = Koerung.checks(
            mapOf(
                FELT_BROAD to 30, FELT_EQUAL to 20,
                WORKER_MARK_OE to 35, WORKER_MARK_E to 15,
                COLOUR_GREY to 49, COLOUR_BLACK to 1,
            ),
        ).associateBy { it.count }

        assertTrue(checks.getValue(FELT_EQUAL).within)
        assertEquals(KoerungSource.DIB, checks.getValue(FELT_EQUAL).source)
        assertTrue(checks.getValue(WORKER_MARK_E).within)
        assertEquals(KoerungSource.GUIDE, checks.getValue(WORKER_MARK_E).source)
        assertTrue(checks.getValue(WORKER_MARK_R).within)
        assertFalse(checks.getValue(COLOUR_BLACK).within)
        assertEquals(0, checks.getValue(COLOUR_BLACK).maxPercent)
    }

    @Test
    fun `KO-03 only the traits with counts are checked and the result says within the limits only when all are`() {
        assertTrue(Koerung.checks(emptyMap()).isEmpty())
        assertNull(Koerung.withinLimits(emptyMap()))

        assertEquals(true, Koerung.withinLimits(mapOf(HAIR_SHORT to 40, HAIR_MEDIUM to 10, FELT_BROAD to 25, FELT_EQUAL to 25)))
        assertEquals(false, Koerung.withinLimits(mapOf(HAIR_SHORT to 40, HAIR_MEDIUM to 10, FELT_BROAD to 20, FELT_NARROW to 5)))
    }

    @Test
    fun `KO-03 the shell marks of the drones have no limit`() {
        assertTrue(Koerung.checks(mapOf(KoerungCount.DRONE_MARK_E to 10, KoerungCount.DRONE_MARK_R to 10)).isEmpty())
    }
}
