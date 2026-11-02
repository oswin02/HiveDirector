package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

class RoundTest {

    private val orchard = UUID.randomUUID()
    private val forest = UUID.randomUUID()

    private fun hive(number: String, apiary: UUID?) = Hive(testMeta(), HiveNumber(number), apiaryId = apiary)

    private fun colony(name: String, status: ColonyStatus = ColonyStatus.ACTIVE) = Colony(testMeta(), name = name, status = status)

    private fun placed(colony: Colony, hive: Hive) = ColonyPlacement(testMeta(), colony.meta.id, hive.meta.id, LocalDate.parse("2026-04-01"), null)

    private val v10 = hive("V-10", orchard)
    private val v2 = hive("V-2", orchard)
    private val v3 = hive("V-3", orchard)
    private val v4 = hive("V-4", forest)
    private val v5 = hive("V-5", orchard)
    private val linde = colony("Linde")
    private val akazie = colony("Akazie")
    private val raps = colony("Raps")
    private val elsewhere = colony("Woanders")
    private val dead = colony("Tot", ColonyStatus.DEAD)
    private val hives = listOf(v10, v2, v3, v4, v5)
    private val placements = listOf(placed(linde, v10), placed(akazie, v2), placed(raps, v3), placed(elsewhere, v4), placed(dead, v5))

    private fun round() = Round.start(orchard, listOf(linde, akazie, raps, elsewhere, dead), placements, hives)

    @Test
    fun `WA-05 a round goes through the active colonies of the apiary by hive number`() {
        val round = round()

        assertEquals(listOf(akazie.meta.id, raps.meta.id, linde.meta.id), round.colonies)
        assertEquals(akazie.meta.id, round.current)
        assertEquals(1, round.number)
        assertEquals(3, round.size)
    }

    @Test
    fun `WA-05 save and next and skip go on to the next colony, until the round is finished`() {
        val round = round().saved()
        assertEquals(raps.meta.id, round.current)
        assertEquals(2, round.number)

        val skipped = round.skip()
        assertEquals(linde.meta.id, skipped.current)

        val done = skipped.saved()
        assertTrue(done.finished)
        assertNull(done.current)
    }

    @Test
    fun `WA-06 scanning a colony of the round jumps to it, a colony of another apiary does not`() {
        val jumped = round().jumpTo(linde.meta.id)!!
        assertEquals(linde.meta.id, jumped.current)
        assertEquals(3, jumped.number)

        // After the jump the round goes on with the colonies not done yet.
        assertEquals(akazie.meta.id, jumped.saved().current)
        assertNull(round().jumpTo(elsewhere.meta.id))
    }

    @Test
    fun `WA-07 the summary lists the colonies inspected and skipped, a skipped one inspected later counts as inspected`() {
        val finished = round().skip().saved().saved()
        assertTrue(finished.finished)
        assertEquals(listOf(raps.meta.id, linde.meta.id), finished.inspected)
        assertEquals(listOf(akazie.meta.id), finished.skipped)

        val again = finished.jumpTo(akazie.meta.id)!!.saved()
        assertEquals(listOf(raps.meta.id, linde.meta.id, akazie.meta.id), again.inspected)
        assertEquals(emptyList<UUID>(), again.skipped)
        assertTrue(again.finished)
    }

    @Test
    fun `WA-05 an apiary without active colonies gives a finished round`() {
        val empty = Round.start(forest, listOf(dead), placements, hives)

        assertTrue(empty.finished)
        assertFalse(round().finished)
    }
}
