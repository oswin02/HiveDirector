package de.oswaldpitscheider.hivedirector.navigation

import de.oswaldpitscheider.hivedirector.feature.calendar.CalendarRoute
import de.oswaldpitscheider.hivedirector.feature.hives.ApiariesRoute
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyListRoute
import de.oswaldpitscheider.hivedirector.feature.hives.ContactsRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.DueOverviewRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

// Screens and navigation, ADR 0078: the areas Bees, Due, Breeding, Business and More.
class TopLevelDestinationTest {

    @Test
    fun `LO-05 the bottom bar has the areas bees, due, breeding, business and more`() {
        assertEquals(listOf(NavArea.BEES, NavArea.DUE, NavArea.BREEDING, NavArea.BUSINESS, NavArea.MORE), NavArea.entries)
    }

    @Test
    fun `LO-05 CA-06 bees has the two views colonies and apiaries, due overview and calendar, every other area one`() {
        assertEquals(listOf(TopLevelDestination.COLONIES, TopLevelDestination.APIARIES), NavArea.BEES.views)
        // CA-06: Due has the two views "Overview" and "Calendar".
        assertEquals(listOf(TopLevelDestination.DUE, TopLevelDestination.CALENDAR), NavArea.DUE.views)
        assertEquals(listOf(TopLevelDestination.BREEDING), NavArea.BREEDING.views)
        assertEquals(listOf(TopLevelDestination.BUSINESS), NavArea.BUSINESS.views)
        assertEquals(listOf(TopLevelDestination.MORE), NavArea.MORE.views)
    }

    @Test
    fun `LO-17 bees is the area back leads to, on the colonies`() {
        assertEquals(TopLevelDestination.COLONIES, TopLevelDestination.START)
        assertEquals(NavArea.BEES, TopLevelDestination.START.area)
    }

    @Test
    fun `AC-17 the contacts get no entry in the bottom bar`() {
        assertEquals(false, TopLevelDestination.entries.any { it.root == ContactsRoute })
    }

    @Test
    fun `LO-05 every view has its own start screen`() {
        assertEquals(
            listOf(ColonyListRoute, ApiariesRoute, DueOverviewRoute, CalendarRoute, BreedingRoute, BusinessRoute, MoreRoute),
            TopLevelDestination.entries.map { it.root },
        )
    }

    @Test
    fun `BU-02 the simplified view leaves the area business out of the bar, the extended view shows every area`() {
        assertEquals(listOf(NavArea.BEES, NavArea.DUE, NavArea.BREEDING, NavArea.MORE), NavArea.shown(extended = false))
        assertEquals(NavArea.entries, NavArea.shown(extended = true))
    }

    @Test
    fun `CA-16 the calendar is a view of the area due, which the simplified view shows as the extended view does`() {
        assertEquals(NavArea.DUE, TopLevelDestination.CALENDAR.area)
        assertEquals(true, NavArea.DUE in NavArea.shown(extended = false))
        assertEquals(true, NavArea.DUE in NavArea.shown(extended = true))
    }
}
