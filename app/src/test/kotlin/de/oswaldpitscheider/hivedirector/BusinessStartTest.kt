package de.oswaldpitscheider.hivedirector

import de.oswaldpitscheider.hivedirector.feature.sales.SalesRoute
import de.oswaldpitscheider.hivedirector.feature.money.MoneyRoute
import de.oswaldpitscheider.hivedirector.navigation.BusinessGateViewModel
import de.oswaldpitscheider.hivedirector.feature.stock.StockRoute
import de.oswaldpitscheider.hivedirector.core.testing.stockItem
import de.oswaldpitscheider.hivedirector.core.testing.stockBooking
import de.oswaldpitscheider.hivedirector.core.testing.FakeStockRepository
import androidx.compose.ui.test.performClick
import de.oswaldpitscheider.hivedirector.feature.sync.SyncRoute
import de.oswaldpitscheider.hivedirector.core.model.sync.BusinessFolderHint
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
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
        val viewModel = BusinessStartViewModel(premium, FakeSettingsRepository(), TEST_CLOCK, FakeStockRepository())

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

    @Test
    fun `BU-15 a business folder without a sync for more than 14 days gives the start page a hint with the date of its last state`() = runBlocking {
        val last = TEST_CLOCK.now().minus(java.time.Duration.ofDays(15))
        val settings = FakeSettingsRepository().apply {
            businessFolder.value = "content://business"
            lastBusinessSync.value = last
        }
        val viewModel = BusinessStartViewModel(FakePremiumAccess(open = true), settings, TEST_CLOCK, FakeStockRepository())

        assertEquals(BusinessFolderHint(last), (viewModel.state.first() as BusinessStartState.Open).folderHint)

        settings.lastBusinessSync.value = TEST_CLOCK.now()
        assertEquals(null, (viewModel.state.first() as BusinessStartState.Open).folderHint)
    }

    @Test
    fun `BU-15 the hint on the start page leads to the sync screen`() {
        var opened: Any? = null
        val hint = BusinessFolderHint(java.time.Instant.parse("2026-10-01T08:00:00Z"))
        composeRule.setContent { BusinessStartScreen(BusinessStartState.Open(emptyList(), hint), onOpen = { opened = it }) }

        composeRule.onNode(hasText(text(R.string.business_folder_stale_action))).performClick()

        assertEquals(SyncRoute, opened)
    }

    @Test
    fun `BU-13 without a connected business folder the start page says so, with it it does not`() = runBlocking {
        val settings = FakeSettingsRepository().apply { businessFolder.value = null }
        val viewModel = BusinessStartViewModel(FakePremiumAccess(open = true), settings, TEST_CLOCK, FakeStockRepository())

        assertTrue((viewModel.state.first() as BusinessStartState.Open).folderMissing)

        settings.businessFolder.value = "content://business"
        assertEquals(false, (viewModel.state.first() as BusinessStartState.Open).folderMissing)
    }

    @Test
    fun `BU-13 LF-25 the hint about the missing folder is a line with one action that leads to the sync screen`() {
        var opened: Any? = null
        composeRule.setContent { BusinessStartScreen(BusinessStartState.Open(emptyList(), folderMissing = true), onOpen = { opened = it }) }

        composeRule.onNode(hasText(text(R.string.business_folder_missing))).assertExists()
        composeRule.onNode(hasText(text(R.string.business_folder_connect))).performClick()

        assertEquals(SyncRoute, opened)
    }

    @Test
    fun `BU-01 ST-09 the business start page lists the module Stock`() {
        assertEquals(listOf(StockRoute()), BusinessEntries.all.map { it.route }.filterIsInstance<StockRoute>())

        composeRule.setContent { BusinessStartScreen(BusinessStartState.Open(BusinessEntries.all), onOpen = {}) }

        composeRule.onNode(hasText(text(R.string.business_stock))).assertExists()
    }

    @Test
    fun `BU-01 MO-06 the business start page lists the module Income and expenses`() {
        assertEquals(listOf(MoneyRoute), BusinessEntries.all.map { it.route }.filterIsInstance<MoneyRoute>())

        composeRule.setContent { BusinessStartScreen(BusinessStartState.Open(BusinessEntries.all), onOpen = {}) }

        composeRule.onNode(hasText(text(R.string.business_money))).assertExists()
    }

    @Test
    fun `BU-01 SA-07 the business start page lists the module Sales`() {
        assertEquals(listOf(SalesRoute), BusinessEntries.all.map { it.route }.filterIsInstance<SalesRoute>())

        composeRule.setContent { BusinessStartScreen(BusinessStartState.Open(BusinessEntries.all), onOpen = {}) }

        composeRule.onNode(hasText(text(R.string.business_sales))).assertExists()
    }

    @Test
    fun `ST-10 the start page counts the active items at or below their minimum`() = runBlocking {
        val stock = FakeStockRepository()
        val viewModel = BusinessStartViewModel(FakePremiumAccess(open = true), FakeSettingsRepository(), TEST_CLOCK, stock)
        stock.items.value = listOf(stockItem("Glas", minimumMilli = 10_000), stockItem("Deckel", minimumMilli = 5_000), stockItem("Alt", minimumMilli = 1_000, active = false))
        stock.bookings.value = listOf(stockBooking(stock.items.value[0], 4_000), stockBooking(stock.items.value[1], 6_000))

        assertEquals(1, (viewModel.state.first() as BusinessStartState.Open).lowStock)
    }

    @Test
    fun `ST-10 without items at or below their minimum the start page has no hint`() {
        composeRule.setContent { BusinessStartScreen(BusinessStartState.Open(emptyList(), lowStock = 0), onOpen = {}) }

        composeRule.onAllNodes(hasText(text(R.string.business_low_stock_action))).assertCountEquals(0)
    }

    @Test
    fun `ST-10 the hint on the start page opens the stock list filtered to the low items`() {
        var opened: Any? = null
        composeRule.setContent { BusinessStartScreen(BusinessStartState.Open(emptyList(), lowStock = 2), onOpen = { opened = it }) }

        composeRule.onNode(hasText(text(R.string.business_low_stock_action))).performClick()

        assertEquals(StockRoute(onlyLow = true), opened)
    }

    @Test
    fun `BU-02 ST-06 the gate for the stock choice of a filling follows the premium access`() = runBlocking {
        val premium = FakePremiumAccess(open = false)
        val gate = BusinessGateViewModel(premium)

        assertEquals(false, gate.open.value)

        premium.open.value = true
        assertEquals(true, gate.open.first { it })
    }
}

