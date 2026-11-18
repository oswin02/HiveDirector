package de.oswaldpitscheider.hivedirector.feature.queens

import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.removal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// BT-08: the yield section of the colony.
class ColonyYieldViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val removals = FakeHarvestRemovalRepository()
    private val linde = colony("Linde")
    private val other = colony("Akazie")

    @Test
    fun `BT-08 the colony shows its last three years with a removal, newest first, with yield and quotient`() {
        removals.removals.value = listOf(
            removal(linde, "2026-06-01", 30), removal(other, "2026-06-01", 10),
            removal(linde, "2025-06-01", 12), removal(linde, "2024-06-01", 9), removal(linde, "2023-06-01", 5),
        )

        val state = ColonyYieldViewModel(linde.meta.id, removals).state.value

        assertEquals(listOf(2026, 2025, 2024), state.years.map { it.year })
        assertEquals(30_000, state.years.first().grams)
        assertEquals(1.5, state.years.first().quotient)
    }

    @Test
    fun `BT-08 a colony without a removal shows no years`() {
        removals.removals.value = listOf(removal(other, "2026-06-01", 10))

        assertEquals(emptyList<Any>(), ColonyYieldViewModel(linde.meta.id, removals).state.value.years)
    }
}
