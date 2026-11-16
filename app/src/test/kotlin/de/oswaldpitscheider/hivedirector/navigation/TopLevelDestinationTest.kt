package de.oswaldpitscheider.hivedirector.navigation

import de.oswaldpitscheider.hivedirector.feature.hives.ApiariesRoute
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyListRoute
import de.oswaldpitscheider.hivedirector.feature.hives.ContactsRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.DueOverviewRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// Screens and navigation, ADR 0054: the areas Colonies, Apiaries, Due, Business and More.
class TopLevelDestinationTest {

    @Test
    fun `LO-05 the bottom bar has the areas colonies, apiaries, due, business and more`() {
        assertEquals(
            listOf(TopLevelDestination.COLONIES, TopLevelDestination.APIARIES, TopLevelDestination.DUE, TopLevelDestination.BUSINESS, TopLevelDestination.MORE),
            TopLevelDestination.entries,
        )
    }

    @Test
    fun `LO-17 colonies is the area back leads to`() {
        assertEquals(TopLevelDestination.COLONIES, TopLevelDestination.START)
    }

    @Test
    fun `AC-17 the contacts get no entry in the bottom bar`() {
        assertEquals(false, TopLevelDestination.entries.any { it.root == ContactsRoute })
    }

    @Test
    fun `LO-05 every area has its own start screen`() {
        assertEquals(listOf(ColonyListRoute, ApiariesRoute, DueOverviewRoute, BusinessRoute, MoreRoute), TopLevelDestination.entries.map { it.root })
    }
}
