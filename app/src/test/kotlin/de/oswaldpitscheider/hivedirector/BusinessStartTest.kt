package de.oswaldpitscheider.hivedirector

import de.oswaldpitscheider.hivedirector.feature.sales.SalesRoute
import de.oswaldpitscheider.hivedirector.feature.money.MoneyRoute
import de.oswaldpitscheider.hivedirector.navigation.ExtendedViewViewModel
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
import de.oswaldpitscheider.hivedirector.core.testing.FakeViewMode
import de.oswaldpitscheider.hivedirector.feature.logbook.LogbookRoute
import de.oswaldpitscheider.hivedirector.feature.time.TimeRoute
import de.oswaldpitscheider.hivedirector.navigation.BusinessEntries
import de.oswaldpitscheider.hivedirector.navigation.BusinessStartScreen
import de.oswaldpitscheider.hivedirector.navigation.BusinessStartState
import de.oswaldpitscheider.hivedirector.navigation.BusinessStartViewModel
import de.oswaldpitscheider.hivedirector.navigation.NavArea
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The area Business, shown in the extended view (BU-01, BU-02, ADR 0083). */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "w411dp-h891dp")
class BusinessStartTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun text(id: Int) = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    @Test
    fun `BU-01 the bottom bar has the area Business after Breeding`() {
        val areas = NavArea.entries
        assertEquals(areas.indexOf(NavArea.BREEDING) + 1, areas.indexOf(NavArea.BUSINESS))
    }

    @Test
    fun `BU-01 TT-04 the business start page lists the module Time`() {
        assertEquals(listOf(TimeRoute), BusinessEntries.all.map { it.route }.filterIsInstance<TimeRoute>())

        composeRule.setContent { BusinessStartScreen(BusinessStartState(BusinessEntries.all), onOpen = {}) }

        composeRule.onNode(hasText(text(R.string.app_business_time))).assertExists()
    }

    @Test
    fun `BU-01 VL-06 the business start page lists the module Logbook`() {
        assertEquals(listOf(LogbookRoute), BusinessEntries.all.map { it.route }.filterIsInstance<LogbookRoute>())

        composeRule.setContent { BusinessStartScreen(BusinessStartState(BusinessEntries.all), onOpen = {}) }

        composeRule.onNode(hasText(text(R.string.app_business_logbook))).assertExists()
    }

    @Test
    fun `BU-15 a business folder without a sync for more than 14 days gives the start page a hint with the date of its last state`() = runBlocking {
        val last = TEST_CLOCK.now().minus(java.time.Duration.ofDays(15))
        val settings = FakeSettingsRepository().apply {
            businessFolder.value = "content://business"
            lastBusinessSync.value = last
        }
        val viewModel = BusinessStartViewModel(settings, TEST_CLOCK, FakeStockRepository())

        assertEquals(BusinessFolderHint(last), viewModel.state.first().folderHint)

        settings.lastBusinessSync.value = TEST_CLOCK.now()
        assertEquals(null, viewModel.state.first().folderHint)
    }

    @Test
    fun `BU-15 the hint on the start page leads to the sync screen`() {
        var opened: Any? = null
        val hint = BusinessFolderHint(java.time.Instant.parse("2026-10-01T08:00:00Z"))
        composeRule.setContent { BusinessStartScreen(BusinessStartState(emptyList(), hint), onOpen = { opened = it }) }

        composeRule.onNode(hasText(text(R.string.app_business_folder_stale_action))).performClick()

        assertEquals(SyncRoute, opened)
    }

    @Test
    fun `BU-13 without a connected business folder the start page says so, with it it does not`() = runBlocking {
        val settings = FakeSettingsRepository().apply { businessFolder.value = null }
        val viewModel = BusinessStartViewModel(settings, TEST_CLOCK, FakeStockRepository())

        assertTrue(viewModel.state.first().folderMissing)

        settings.businessFolder.value = "content://business"
        assertEquals(false, viewModel.state.first().folderMissing)
    }

    @Test
    fun `BU-13 LF-25 the hint about the missing folder is a line with one action that leads to the sync screen`() {
        var opened: Any? = null
        composeRule.setContent { BusinessStartScreen(BusinessStartState(emptyList(), folderMissing = true), onOpen = { opened = it }) }

        composeRule.onNode(hasText(text(R.string.app_business_folder_missing))).assertExists()
        composeRule.onNode(hasText(text(R.string.app_business_folder_connect))).performClick()

        assertEquals(SyncRoute, opened)
    }

    @Test
    fun `BU-01 ST-09 the business start page lists the module Stock`() {
        assertEquals(listOf(StockRoute()), BusinessEntries.all.map { it.route }.filterIsInstance<StockRoute>())

        composeRule.setContent { BusinessStartScreen(BusinessStartState(BusinessEntries.all), onOpen = {}) }

        composeRule.onNode(hasText(text(R.string.app_business_stock))).assertExists()
    }

    @Test
    fun `BU-01 MO-06 the business start page lists the module Income and expenses`() {
        assertEquals(listOf(MoneyRoute), BusinessEntries.all.map { it.route }.filterIsInstance<MoneyRoute>())

        composeRule.setContent { BusinessStartScreen(BusinessStartState(BusinessEntries.all), onOpen = {}) }

        composeRule.onNode(hasText(text(R.string.app_business_money))).assertExists()
    }

    @Test
    fun `BU-01 SA-07 the business start page lists the module Sales`() {
        assertEquals(listOf(SalesRoute), BusinessEntries.all.map { it.route }.filterIsInstance<SalesRoute>())

        composeRule.setContent { BusinessStartScreen(BusinessStartState(BusinessEntries.all), onOpen = {}) }

        composeRule.onNode(hasText(text(R.string.app_business_sales))).assertExists()
    }

    @Test
    fun `ST-10 the start page counts the active items at or below their minimum`() = runBlocking {
        val stock = FakeStockRepository()
        val viewModel = BusinessStartViewModel(FakeSettingsRepository(), TEST_CLOCK, stock)
        stock.items.value = listOf(stockItem("Glas", minimumMilli = 10_000), stockItem("Deckel", minimumMilli = 5_000), stockItem("Alt", minimumMilli = 1_000, active = false))
        stock.bookings.value = listOf(stockBooking(stock.items.value[0], 4_000), stockBooking(stock.items.value[1], 6_000))

        assertEquals(1, viewModel.state.first().lowStock)
    }

    @Test
    fun `ST-10 without items at or below their minimum the start page has no hint`() {
        composeRule.setContent { BusinessStartScreen(BusinessStartState(emptyList(), lowStock = 0), onOpen = {}) }

        composeRule.onAllNodes(hasText(text(R.string.app_business_low_stock_action))).assertCountEquals(0)
    }

    @Test
    fun `ST-10 the hint on the start page opens the stock list filtered to the low items`() {
        var opened: Any? = null
        composeRule.setContent { BusinessStartScreen(BusinessStartState(emptyList(), lowStock = 2), onOpen = { opened = it }) }

        composeRule.onNode(hasText(text(R.string.app_business_low_stock_action))).performClick()

        assertEquals(StockRoute(onlyLow = true), opened)
    }

    @Test
    fun `BU-02 ST-06 the stock choice of a filling follows the view`() = runBlocking {
        val view = FakeViewMode(extended = false)
        val extended = ExtendedViewViewModel(view)

        assertEquals(false, extended.extended.value)

        view.extended.value = true
        assertEquals(true, extended.extended.first { it })
    }
}
