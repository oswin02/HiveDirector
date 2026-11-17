package de.oswaldpitscheider.hivedirector.core.model.calculation

import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// EV-03: the winter from 1 November of the year before to 31 March of the chosen year.
class WinterFiguresTest {

    private val hiveA = UUID(1, 1)
    private val hiveB = UUID(1, 2)
    private val apiaryA = UUID(2, 1)
    private val apiaryB = UUID(2, 2)

    private val stays = listOf(
        HiveStay(testMeta(), hiveA, apiaryA, LocalDate.of(2024, 1, 1)),
        HiveStay(testMeta(), hiveB, apiaryB, LocalDate.of(2024, 1, 1)),
    )

    private val colonies = mutableListOf<Colony>()
    private val placements = mutableListOf<ColonyPlacement>()

    private fun colony(status: ColonyStatus, hive: UUID, from: String = "2024-05-01", to: String? = null): UUID {
        val colony = Colony(testMeta(), null, status = status)
        colonies += colony
        placements += ColonyPlacement(testMeta(), colony.meta.id, hive, LocalDate.parse(from), to?.let(LocalDate::parse))
        return colony.meta.id
    }

    private fun figures(year: Int = 2026) = WinterFigures.of(year, colonies, placements, stays)

    @Test
    fun `EV-03 colonies in a hive on 1 November go into the winter, those that died or absconded in it are losses`() {
        colony(ColonyStatus.ACTIVE, hiveA)
        colony(ColonyStatus.DEAD, hiveA, to = "2026-02-10")
        colony(ColonyStatus.ABSCONDED, hiveB, to = "2025-12-24")
        colony(ColonyStatus.ACTIVE, hiveB)

        val winter = figures()

        assertEquals(listOf(4, 2, 0), listOf(winter.intoWinter, winter.losses, winter.merged))
        assertEquals(500, winter.lossPermille)
    }

    @Test
    fun `EV-03 merged colonies are shown separately and are no loss`() {
        colony(ColonyStatus.ACTIVE, hiveA)
        colony(ColonyStatus.MERGED, hiveA, to = "2026-03-01")

        val winter = figures()

        assertEquals(listOf(2, 0, 1), listOf(winter.intoWinter, winter.losses, winter.merged))
        assertEquals(0, winter.lossPermille)
    }

    @Test
    fun `EV-03 a colony that ended outside the winter or was not in a hive on 1 November does not count as a loss`() {
        colony(ColonyStatus.DEAD, hiveA, to = "2025-09-30")
        colony(ColonyStatus.DEAD, hiveA, to = "2026-04-01")
        colony(ColonyStatus.DEAD, hiveA, from = "2025-11-02", to = "2026-01-15")
        colony(ColonyStatus.ACTIVE, hiveA)

        val winter = figures()

        // The first one left its hive before the winter and the third came after 1 November; the second died after 31 March.
        assertEquals(listOf(2, 0, 0), listOf(winter.intoWinter, winter.losses, winter.merged))
    }

    @Test
    fun `EV-03 the winters are counted per apiary of the hive on 1 November`() {
        colony(ColonyStatus.DEAD, hiveA, to = "2026-01-10")
        colony(ColonyStatus.ACTIVE, hiveA)
        colony(ColonyStatus.ACTIVE, hiveB)

        val winter = figures()

        assertEquals(listOf(apiaryA to listOf(2, 1, 0), apiaryB to listOf(1, 0, 0)), winter.perApiary.map { it.apiaryId to listOf(it.intoWinter, it.losses, it.merged) })
        assertEquals(listOf<Int?>(500, 0), winter.perApiary.map { it.lossPermille })
    }

    @Test
    fun `EV-03 without colonies in the winter there is no rate, and the series lists the last winters`() {
        assertNull(figures().lossPermille)

        colony(ColonyStatus.DEAD, hiveA, to = "2025-01-20")
        colony(ColonyStatus.ACTIVE, hiveA)

        assertEquals(mapOf(2024 to null, 2025 to 500, 2026 to 0), WinterFigures.series(2024..2026, colonies, placements, stays))
    }
}
