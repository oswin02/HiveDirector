package de.oswaldpitscheider.hivedirector.navigation

import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.feature.hives.ApiariesRoute
import de.oswaldpitscheider.hivedirector.feature.hives.SharedPositionRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// AL-05: a place shared from a map app.
class AppNavigationViewModelTest {

    private val navigation = AppNavigationViewModel(FakeErrorLog())

    @Test
    fun `AL-05 a shared place with a position opens the choice of the apiary above the start screen`() {
        navigation.openSharedText("Hiebler\ngeo:46.7152,11.6562")

        assertEquals(listOf(ApiariesRoute, SharedPositionRoute(46.7152, 11.6562)), navigation.backStack.state.value.entries)
        assertFalse(navigation.noPositionShared.value)
    }

    @Test
    fun `AL-05 a shared text without a position shows a message, opens nothing, and the message can be closed`() {
        navigation.openSharedText("Dropped pin\nhttps://maps.app.goo.gl/AbCdEf123")

        assertEquals(listOf(ApiariesRoute), navigation.backStack.state.value.entries)
        assertTrue(navigation.noPositionShared.value)

        navigation.dismissNoPositionShared()

        assertFalse(navigation.noPositionShared.value)
    }

    @Test
    fun `AL-05 an empty shared text counts as without a position`() {
        navigation.openSharedText(null)

        assertTrue(navigation.noPositionShared.value)
    }
}
