package de.oswaldpitscheider.hivedirector.feature.inspections.feeding

import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.model.FeedUnit
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeFeedingRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.colony
import de.oswaldpitscheider.hivedirector.core.testing.feeding
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.Locale

class FeedingsViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val feedings = FakeFeedingRepository()
    private val colonies = FakeColonyRepository()
    private val linde = colony("Linde").also { colonies.colonies.value = listOf(it) }
    private val akazie = colony("Akazie")

    @Test
    fun `FD-10 the year line sums the amounts of this year per unit, litres first, and is empty without an amount`() {
        feedings.feedings.value = listOf(
            feeding(linde, "2026-09-01", FeedKind.SYRUP_3_2, 5_000),
            feeding(linde, "2026-09-08", FeedKind.INVERT_SYRUP, 2_500),
            feeding(linde, "2026-10-01", FeedKind.FONDANT, 2_500),
            feeding(linde, "2025-12-31", FeedKind.SYRUP_1_1, 9_000),
            feeding(akazie, "2026-09-01", FeedKind.SYRUP_1_1, 4_000),
        )
        val line = ColonyFeedingsViewModel(linde.meta.id, feedings, TEST_CLOCK, TEST_ZONE)

        assertEquals(2026, line.state.value.year)
        assertEquals(listOf(FeedUnit.LITRE to 7_500, FeedUnit.KILOGRAM to 2_500), line.state.value.totals)

        feedings.feedings.value = listOf(feeding(linde, "2026-09-01", FeedKind.HONEY))
        assertEquals(emptyList<Pair<FeedUnit, Int>>(), line.state.value.totals)
    }

    @Test
    fun `FD-11 the list shows the colony's years newest first with the sums per feed, and follows new feedings`() {
        feedings.feedings.value = listOf(
            feeding(linde, "2026-09-01", FeedKind.SYRUP_3_2, 5_000),
            feeding(linde, "2026-10-01", FeedKind.FONDANT, 2_500),
            feeding(linde, "2025-04-01", FeedKind.SYRUP_1_1, 3_000),
            feeding(akazie, "2026-09-01", FeedKind.SYRUP_1_1, 4_000),
        )
        val list = FeedingsViewModel(linde.meta.id, feedings, colonies)

        assertEquals("Linde", list.state.value.colonyName)
        assertEquals(listOf(2026, 2025), list.state.value.years.map { it.year })
        assertEquals(
            listOf(Feeding.Total(FeedKind.SYRUP_3_2, FeedUnit.LITRE, 5_000), Feeding.Total(FeedKind.FONDANT, FeedUnit.KILOGRAM, 2_500)),
            list.state.value.years.first().totals,
        )

        feedings.feedings.value += feeding(linde, "2024-05-05", FeedKind.HONEY, 1_000)
        assertEquals(listOf(2026, 2025, 2024), list.state.value.years.map { it.year })
    }

    @Test
    fun `FD-11 a colony without feedings has no years and an unknown colony no name`() {
        val list = FeedingsViewModel(akazie.meta.id, feedings, colonies)

        assertEquals(emptyList<Feeding.Year>(), list.state.value.years)
        assertNull(list.state.value.colonyName)
    }

    @Test
    fun `FD-09 FD-10 an amount is written with at most two decimals and the separator of the language, with its unit`() {
        assertEquals("5", FeedAmounts.number(5_000, Locale.US))
        assertEquals("2.5", FeedAmounts.number(2_500, Locale.US))
        assertEquals("2,5", FeedAmounts.number(2_500, Locale.GERMANY))
        assertEquals("0,01", FeedAmounts.number(10, Locale.GERMANY))
        assertEquals("100", FeedAmounts.number(100_000, Locale.GERMANY))
        assertEquals("5,25", FeedAmounts.edit(5_250, Locale.GERMANY))
        assertEquals("5.25", FeedAmounts.edit(5_250, Locale.US))
        assertEquals("", FeedAmounts.edit(null, Locale.US))
    }
}
