package de.oswaldpitscheider.hivedirector.navigation

import de.oswaldpitscheider.hivedirector.feature.hives.ApiariesRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.DueOverviewRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// Screens and navigation, ADR 0033: the areas Apiaries, Due and More.
class TopLevelDestinationTest {

    @Test
    fun `LO-05 the bottom bar has the areas apiaries, due and more`() {
        assertEquals(listOf(TopLevelDestination.APIARIES, TopLevelDestination.DUE, TopLevelDestination.MORE), TopLevelDestination.entries)
    }

    @Test
    fun `LO-05 apiaries is the start area`() {
        assertEquals(TopLevelDestination.APIARIES, TopLevelDestination.START)
    }

    @Test
    fun `LO-05 every area has its own start screen`() {
        assertEquals(listOf(ApiariesRoute, DueOverviewRoute, MoreRoute), TopLevelDestination.entries.map { it.root })
    }
}
