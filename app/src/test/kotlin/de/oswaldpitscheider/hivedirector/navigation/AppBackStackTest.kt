package de.oswaldpitscheider.hivedirector.navigation

import de.oswaldpitscheider.hivedirector.feature.calendar.CalendarRoute
import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.feature.hives.ApiariesRoute
import de.oswaldpitscheider.hivedirector.feature.hives.ApiaryColoniesRoute
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyDetailRoute
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyListRoute
import de.oswaldpitscheider.hivedirector.feature.hives.HiveDetailRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.DueOverviewRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.ScannerRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

// Screens and navigation: each tab keeps its history; back and the scan button as described there.
class AppBackStackTest {

    private data class Detail(val name: String) : NavKey

    private val shown = mutableListOf<NavKey>()
    private val backStack = AppBackStack { shown += it }

    @Test
    fun `the app starts in the colonies area`() {
        assertEquals(NavigationState(TopLevelDestination.COLONIES, listOf(ColonyListRoute)), backStack.state.value)
    }

    @Test
    fun `LO-16 the area to open on is shown while nothing else was opened yet, and reported`() {
        backStack.start(TopLevelDestination.DUE)

        assertEquals(NavigationState(TopLevelDestination.DUE, listOf(DueOverviewRoute)), backStack.state.value)
        assertEquals(listOf<NavKey>(DueOverviewRoute), shown)
    }

    @Test
    fun `LO-16 an area to open on that arrives late changes nothing once something was opened`() {
        backStack.open(TopLevelDestination.COLONIES, Detail("colony"))

        backStack.start(TopLevelDestination.DUE)

        assertEquals(NavigationState(TopLevelDestination.COLONIES, listOf(ColonyListRoute, Detail("colony"))), backStack.state.value)
    }

    @Test
    fun `LO-16 choosing an area first is not overridden by the area to open on`() {
        backStack.select(TopLevelDestination.MORE)

        backStack.start(TopLevelDestination.DUE)

        assertEquals(TopLevelDestination.MORE, backStack.state.value.selected)
    }

    @Test
    fun `navigating opens the screen in the current tab`() {
        backStack.navigate(Detail("colony"))

        assertEquals(listOf(ColonyListRoute, Detail("colony")), backStack.state.value.entries)
    }

    @Test
    fun `selecting a tab shows its start screen`() {
        backStack.select(TopLevelDestination.DUE)

        assertEquals(NavigationState(TopLevelDestination.DUE, listOf(DueOverviewRoute)), backStack.state.value)
    }

    @Test
    fun `each tab keeps its history when switching tabs`() {
        backStack.navigate(Detail("colony"))
        backStack.select(TopLevelDestination.DUE)
        backStack.navigate(Detail("hive"))

        backStack.select(TopLevelDestination.COLONIES)
        assertEquals(listOf(ColonyListRoute, Detail("colony")), backStack.state.value.entries)
        backStack.select(TopLevelDestination.DUE)
        assertEquals(listOf(DueOverviewRoute, Detail("hive")), backStack.state.value.entries)
    }

    @Test
    fun `tapping the active tab returns to its start screen`() {
        backStack.navigate(Detail("colony"))
        backStack.navigate(Detail("move"))

        backStack.select(TopLevelDestination.COLONIES)

        assertEquals(listOf(ColonyListRoute), backStack.state.value.entries)
    }

    @Test
    fun `back closes the current screen`() {
        backStack.navigate(Detail("colony"))

        val handled = backStack.back()

        assertTrue(handled)
        assertEquals(listOf(ColonyListRoute), backStack.state.value.entries)
    }

    @Test
    fun `back on the start screen of another tab goes to colonies with its history`() {
        backStack.navigate(Detail("colony"))
        backStack.select(TopLevelDestination.DUE)

        val handled = backStack.back()

        assertTrue(handled)
        assertEquals(
            NavigationState(TopLevelDestination.COLONIES, listOf(ColonyListRoute, Detail("colony"))),
            backStack.state.value,
        )
    }

    @Test
    fun `back on the colonies start screen leaves the app`() {
        val handled = backStack.back()

        assertFalse(handled)
        assertEquals(listOf(ColonyListRoute), backStack.state.value.entries)
    }

    @Test
    fun `the scanner opens on top of the current screen and back returns there`() {
        backStack.select(TopLevelDestination.DUE)

        backStack.navigate(ScannerRoute())
        assertEquals(listOf(DueOverviewRoute, ScannerRoute()), backStack.state.value.entries)
        backStack.back()
        assertEquals(listOf(DueOverviewRoute), backStack.state.value.entries)
    }

    @Test
    fun `the scan button is shown on the start screens of the tabs only`() {
        TopLevelDestination.entries.forEach { tab ->
            backStack.select(tab)
            assertTrue(backStack.state.value.showsScanButton, "$tab")
        }

        backStack.navigate(Detail("hive"))
        assertFalse(backStack.state.value.showsScanButton)
    }

    @Test
    fun `LS-02 the scan button is also shown on the colony list of an apiary, not on its other screens`() {
        backStack.select(TopLevelDestination.APIARIES)
        backStack.navigate(ApiaryColoniesRoute(UUID.randomUUID()))
        assertTrue(backStack.state.value.showsScanButton)

        backStack.navigate(Detail("colony"))
        assertFalse(backStack.state.value.showsScanButton)
    }

    @Test
    fun `LS-02 QR-57 the scan button is also shown on the colony detail and the hive detail and opens the scanner without an apiary`() {
        backStack.select(TopLevelDestination.APIARIES)
        backStack.navigate(ApiaryColoniesRoute(UUID.randomUUID()))
        backStack.navigate(ColonyDetailRoute(UUID.randomUUID()))
        assertTrue(backStack.state.value.showsScanButton)
        assertEquals(ScannerRoute(null), backStack.state.value.scanRoute)

        backStack.navigate(HiveDetailRoute(UUID.randomUUID(), fromScan = true))
        assertTrue(backStack.state.value.showsScanButton)
        assertEquals(ScannerRoute(null), backStack.state.value.scanRoute)
    }

    @Test
    fun `QR-57 the scan button on the colony list of an apiary opens the scanner for that apiary`() {
        val apiaryId = UUID.randomUUID()
        assertEquals(ScannerRoute(), backStack.state.value.scanRoute)

        backStack.select(TopLevelDestination.APIARIES)
        backStack.navigate(ApiaryColoniesRoute(apiaryId))

        assertEquals(ScannerRoute(apiaryId), backStack.state.value.scanRoute)
    }

    @Test
    fun `LO-18 the scan button opens the scanner for the apiary shown after swiping, not the one the page was opened with`() {
        val opened = UUID.randomUUID()
        val swipedTo = UUID.randomUUID()
        backStack.select(TopLevelDestination.APIARIES)
        backStack.navigate(ApiaryColoniesRoute(opened, listOf(opened, swipedTo)))

        backStack.showApiary(swipedTo)
        assertEquals(ScannerRoute(swipedTo), backStack.state.value.scanRoute)

        backStack.navigate(Detail("colony"))
        backStack.back()
        backStack.showApiary(opened)
        assertEquals(ScannerRoute(opened), backStack.state.value.scanRoute)
    }

    @Test
    fun `LO-18 an apiary shown on a page does not leak to the next apiary page`() {
        val first = UUID.randomUUID()
        val second = UUID.randomUUID()
        backStack.select(TopLevelDestination.APIARIES)
        backStack.navigate(ApiaryColoniesRoute(first))
        backStack.showApiary(UUID.randomUUID())
        backStack.back()
        backStack.navigate(ApiaryColoniesRoute(second))

        assertEquals(ScannerRoute(second), backStack.state.value.scanRoute)
    }

    @Test
    fun `RM-36 a notification opens its screen above the start screen of its tab`() {
        backStack.select(TopLevelDestination.DUE)
        backStack.navigate(Detail("hive"))

        backStack.open(TopLevelDestination.COLONIES, Detail("colony"))

        assertEquals(NavigationState(TopLevelDestination.COLONIES, listOf(ColonyListRoute, Detail("colony"))), backStack.state.value)
        assertTrue(backStack.back())
        assertEquals(listOf(ColonyListRoute), backStack.state.value.entries)
    }

    @Test
    fun `ER-08 every screen that comes to the front is reported once`() {
        backStack.navigate(Detail("colony"))
        backStack.select(TopLevelDestination.DUE)
        backStack.back()
        backStack.select(TopLevelDestination.COLONIES)

        assertEquals(listOf(Detail("colony"), DueOverviewRoute, Detail("colony"), ColonyListRoute), shown)
    }

    @Test
    fun `ER-08 the trail names the screen by its type, without the record it shows`() {
        assertEquals("ColonyList", screenName(ColonyListRoute))
        assertEquals("Detail", screenName(Detail("Linde")))
    }

    @Test
    fun `LO-15 each view of bees keeps its own history`() {
        backStack.navigate(Detail("colony"))

        backStack.select(TopLevelDestination.APIARIES)
        assertEquals(listOf(ApiariesRoute), backStack.state.value.entries)
        backStack.navigate(Detail("apiary"))
        backStack.select(TopLevelDestination.COLONIES)

        assertEquals(listOf(ColonyListRoute, Detail("colony")), backStack.state.value.entries)
        backStack.select(TopLevelDestination.APIARIES)
        assertEquals(listOf(ApiariesRoute, Detail("apiary")), backStack.state.value.entries)
    }

    @Test
    fun `LO-16 LO-05 bees opens on the view used last, and a tap on bees from another area returns to it`() {
        backStack.select(TopLevelDestination.APIARIES)
        backStack.navigate(Detail("apiary"))
        backStack.select(TopLevelDestination.DUE)

        backStack.selectArea(NavArea.BEES)

        assertEquals(NavigationState(TopLevelDestination.APIARIES, listOf(ApiariesRoute, Detail("apiary"))), backStack.state.value)
        assertEquals(NavArea.BEES, backStack.state.value.area)
    }

    @Test
    fun `LS-01 a tap on the area that is shown returns to the start screen of its view`() {
        backStack.select(TopLevelDestination.APIARIES)
        backStack.navigate(Detail("apiary"))

        backStack.selectArea(NavArea.BEES)

        assertEquals(NavigationState(TopLevelDestination.APIARIES, listOf(ApiariesRoute)), backStack.state.value)
    }

    @Test
    fun `LO-17 back on the start screen of another area goes to bees on the view used last, back on bees leaves the app`() {
        backStack.select(TopLevelDestination.APIARIES)
        backStack.selectArea(NavArea.BREEDING)

        assertTrue(backStack.back())
        assertEquals(TopLevelDestination.APIARIES, backStack.state.value.selected)

        assertFalse(backStack.back())
    }

    @Test
    fun `CA-06 each switch of due keeps its own history`() {
        backStack.select(TopLevelDestination.DUE)
        backStack.navigate(Detail("task"))

        backStack.select(TopLevelDestination.CALENDAR)
        assertEquals(listOf(CalendarRoute), backStack.state.value.entries)
        backStack.navigate(Detail("event"))
        backStack.select(TopLevelDestination.DUE)

        assertEquals(listOf(DueOverviewRoute, Detail("task")), backStack.state.value.entries)
        backStack.select(TopLevelDestination.CALENDAR)
        assertEquals(listOf(CalendarRoute, Detail("event")), backStack.state.value.entries)
    }

    @Test
    fun `CA-06 a tap on due from another area opens the switch used last, the overview the first time`() {
        backStack.selectArea(NavArea.DUE)
        assertEquals(TopLevelDestination.DUE, backStack.state.value.selected)

        backStack.select(TopLevelDestination.CALENDAR)
        backStack.navigate(Detail("event"))
        backStack.selectArea(NavArea.BEES)
        backStack.selectArea(NavArea.DUE)

        assertEquals(NavigationState(TopLevelDestination.CALENDAR, listOf(CalendarRoute, Detail("event"))), backStack.state.value)
        assertEquals(NavArea.DUE, backStack.state.value.area)
    }

    @Test
    fun `CA-06 the switch used last that was stored on the device is where a tap on due opens`() {
        backStack.setLastDue(TopLevelDestination.CALENDAR)

        backStack.selectArea(NavArea.DUE)

        assertEquals(TopLevelDestination.CALENDAR, backStack.state.value.selected)
    }

    @Test
    fun `LO-17 back on the calendar leads to bees like on every start screen of another area`() {
        backStack.select(TopLevelDestination.CALENDAR)

        assertTrue(backStack.back())
        assertEquals(NavArea.BEES, backStack.state.value.area)
    }
}
