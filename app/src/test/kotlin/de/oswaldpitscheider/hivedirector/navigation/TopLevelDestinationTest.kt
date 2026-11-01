package de.oswaldpitscheider.hivedirector.navigation

import de.oswaldpitscheider.hivedirector.feature.hives.ColonyListRoute
import de.oswaldpitscheider.hivedirector.feature.hives.HiveListRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.DueOverviewRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// Screens and navigation: bottom navigation with Colonies, Hives, Due and More.
class TopLevelDestinationTest {

    @Test
    fun `the bottom bar has four tabs in the order colonies, hives, due, more`() {
        assertEquals(
            listOf(
                TopLevelDestination.COLONIES,
                TopLevelDestination.HIVES,
                TopLevelDestination.DUE,
                TopLevelDestination.MORE,
            ),
            TopLevelDestination.entries,
        )
    }

    @Test
    fun `colonies is the start tab`() {
        assertEquals(TopLevelDestination.COLONIES, TopLevelDestination.START)
    }

    @Test
    fun `every tab has its own start screen`() {
        val roots = TopLevelDestination.entries.map { it.root }

        assertEquals(listOf(ColonyListRoute, HiveListRoute, DueOverviewRoute, MoreRoute), roots)
    }
}
