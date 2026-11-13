package de.oswaldpitscheider.hivedirector

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.testing.FakePremiumAccess
import de.oswaldpitscheider.hivedirector.feature.logbook.LogbookRoute
import de.oswaldpitscheider.hivedirector.feature.time.TimeRoute
import de.oswaldpitscheider.hivedirector.navigation.BusinessEntries
import de.oswaldpitscheider.hivedirector.navigation.BusinessStartScreen
import de.oswaldpitscheider.hivedirector.navigation.BusinessStartState
import de.oswaldpitscheider.hivedirector.navigation.BusinessStartViewModel
import de.oswaldpitscheider.hivedirector.navigation.TopLevelDestination
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The area Business and its gate (BU-01, BU-02, ADR 0071). */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class BusinessStartTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun text(id: Int) = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test
    fun `BU-01 the bottom bar has the area Business after Due`() {
        val areas = TopLevelDestination.entries
        assertEquals(areas.indexOf(TopLevelDestination.DUE) + 1, areas.indexOf(TopLevelDestination.BUSINESS))
    }

    @Test
    fun `BU-01 TT-04 the business start page lists the module Time`() {
        assertEquals(listOf(TimeRoute), BusinessEntries.all.map { it.route }.filterIsInstance<TimeRoute>())

        composeRule.setContent { BusinessStartScreen(BusinessStartState.Open(BusinessEntries.all), onOpen = {}) }

        composeRule.onNode(hasText(text(R.string.business_time))).assertExists()
    }

    @Test
    fun `BU-01 VL-06 the business start page lists the module Logbook`() {
        assertEquals(listOf(LogbookRoute), BusinessEntries.all.map { it.route }.filterIsInstance<LogbookRoute>())

        composeRule.setContent { BusinessStartScreen(BusinessStartState.Open(BusinessEntries.all), onOpen = {}) }

        composeRule.onNode(hasText(text(R.string.business_logbook))).assertExists()
    }

    @Test
    fun `BU-02 an open gate shows the area, a closed one the page about the subscription`() = runBlocking {
        val premium = FakePremiumAccess(open = true)
        val viewModel = BusinessStartViewModel(premium)

        assertTrue(viewModel.state.first() is BusinessStartState.Open)

        premium.open.value = false

        assertEquals(BusinessStartState.Locked, viewModel.state.first())
    }

    @Test
    fun `BU-02 the open area says at its top that it is a preview of a paid subscription`() {
        composeRule.setContent { BusinessStartScreen(BusinessStartState.Open(emptyList()), onOpen = {}) }

        composeRule.onNode(hasText(text(R.string.business_preview), substring = true)).assertExists()
    }

    @Test
    fun `BU-02 the locked area shows only the page about the subscription`() {
        composeRule.setContent { BusinessStartScreen(BusinessStartState.Locked, onOpen = {}) }

        composeRule.onNode(hasText(text(R.string.business_locked), substring = true)).assertExists()
        composeRule.onAllNodes(hasText(text(R.string.business_preview), substring = true)).assertCountEquals(0)
    }
}
