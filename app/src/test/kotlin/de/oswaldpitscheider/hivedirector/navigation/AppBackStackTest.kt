package de.oswaldpitscheider.hivedirector.navigation

import androidx.navigation3.runtime.NavKey
import de.oswaldpitscheider.hivedirector.feature.hives.ApiariesRoute
import de.oswaldpitscheider.hivedirector.feature.hives.ColonyListRoute
import de.oswaldpitscheider.hivedirector.feature.reminders.DueOverviewRoute
import de.oswaldpitscheider.hivedirector.feature.scanner.ScannerRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// Screens and navigation: each tab keeps its history; back and the scan button as described there.
class AppBackStackTest {

    private data class Detail(val name: String) : NavKey

    private val shown = mutableListOf<NavKey>()
    private val backStack = AppBackStack { shown += it }

    @Test
    fun `the app starts in the apiaries area`() {
        assertEquals(NavigationState(TopLevelDestination.APIARIES, listOf(ApiariesRoute)), backStack.state.value)
    }

    @Test
    fun `navigating opens the screen in the current tab`() {
        backStack.navigate(Detail("colony"))

        assertEquals(listOf(ApiariesRoute, Detail("colony")), backStack.state.value.entries)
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

        backStack.select(TopLevelDestination.APIARIES)
        assertEquals(listOf(ApiariesRoute, Detail("colony")), backStack.state.value.entries)
        backStack.select(TopLevelDestination.DUE)
        assertEquals(listOf(DueOverviewRoute, Detail("hive")), backStack.state.value.entries)
    }

    @Test
    fun `tapping the active tab returns to its start screen`() {
        backStack.navigate(Detail("colony"))
        backStack.navigate(Detail("move"))

        backStack.select(TopLevelDestination.APIARIES)

        assertEquals(listOf(ApiariesRoute), backStack.state.value.entries)
    }

    @Test
    fun `back closes the current screen`() {
        backStack.navigate(Detail("colony"))

        val handled = backStack.back()

        assertTrue(handled)
        assertEquals(listOf(ApiariesRoute), backStack.state.value.entries)
    }

    @Test
    fun `back on the start screen of another tab goes to colonies with its history`() {
        backStack.navigate(Detail("colony"))
        backStack.select(TopLevelDestination.DUE)

        val handled = backStack.back()

        assertTrue(handled)
        assertEquals(
            NavigationState(TopLevelDestination.APIARIES, listOf(ApiariesRoute, Detail("colony"))),
            backStack.state.value,
        )
    }

    @Test
    fun `back on the colonies start screen leaves the app`() {
        val handled = backStack.back()

        assertFalse(handled)
        assertEquals(listOf(ApiariesRoute), backStack.state.value.entries)
    }

    @Test
    fun `the scanner opens on top of the current screen and back returns there`() {
        backStack.select(TopLevelDestination.DUE)

        backStack.navigate(ScannerRoute)
        assertEquals(listOf(DueOverviewRoute, ScannerRoute), backStack.state.value.entries)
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
    fun `RM-36 a notification opens its screen above the start screen of its tab`() {
        backStack.select(TopLevelDestination.DUE)
        backStack.navigate(Detail("hive"))

        backStack.open(TopLevelDestination.APIARIES, Detail("colony"))

        assertEquals(NavigationState(TopLevelDestination.APIARIES, listOf(ApiariesRoute, Detail("colony"))), backStack.state.value)
        assertTrue(backStack.back())
        assertEquals(listOf(ApiariesRoute), backStack.state.value.entries)
    }

    @Test
    fun `ER-08 every screen that comes to the front is reported once`() {
        backStack.navigate(Detail("colony"))
        backStack.select(TopLevelDestination.DUE)
        backStack.back()
        backStack.select(TopLevelDestination.APIARIES)

        assertEquals(listOf(Detail("colony"), DueOverviewRoute, Detail("colony"), ApiariesRoute), shown)
    }

    @Test
    fun `ER-08 the trail names the screen by its type, without the record it shows`() {
        assertEquals("ColonyList", screenName(ColonyListRoute))
        assertEquals("Detail", screenName(Detail("Linde")))
    }
}
