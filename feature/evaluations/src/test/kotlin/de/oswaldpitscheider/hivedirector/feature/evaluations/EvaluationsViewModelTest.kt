package de.oswaldpitscheider.hivedirector.feature.evaluations

import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.diagnostics.Steps
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeBookingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeCustomerRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestExtractionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHoneyStockRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeProductRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSaleRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTimeEntryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.batchStock
import de.oswaldpitscheider.hivedirector.core.testing.product
import de.oswaldpitscheider.hivedirector.core.testing.sale
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate
import java.util.UUID

// EV-01 to EV-08, EV-11: the figures of a year as the screen shows them.
@OptIn(ExperimentalCoroutinesApi::class)
class EvaluationsViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val colonies = FakeColonyRepository()
    private val hives = FakeHiveRepository()
    private val apiaries = FakeApiaryRepository()
    private val harvest = FakeHarvestRepository()
    private val extractions = FakeHarvestExtractionRepository()
    private val treatments = FakeTreatmentRepository()
    private val times = FakeTimeEntryRepository()
    private val bookings = FakeBookingRepository()
    private val products = FakeProductRepository()
    private val sales = FakeSaleRepository(products)
    private val customers = FakeCustomerRepository()
    private val honey = FakeHoneyStockRepository()
    private val settings = FakeSettingsRepository()
    private val log = FakeErrorLog()

    private val hiveA = UUID(1, 1)
    private val hiveB = UUID(1, 2)
    private val meadow = Apiary(testMeta(), "Wiese")
    private val forest = Apiary(testMeta(), "Wald")
    private val c1 = Colony(testMeta(), "Anna")
    private val c2 = Colony(testMeta(), "Berta")
    private val june = batch("L26A01", "2026-06-10")
    private val last = batch("L25A01", "2025-06-10")

    init {
        apiaries.apiaries.value = listOf(meadow, forest)
        colonies.colonies.value = listOf(c1, c2)
        colonies.placements.value = listOf(
            ColonyPlacement(testMeta(), c1.meta.id, hiveA, LocalDate.of(2025, 1, 1)),
            ColonyPlacement(testMeta(), c2.meta.id, hiveB, LocalDate.of(2025, 1, 1)),
        )
        hives.stays.value = listOf(
            HiveStay(testMeta(), hiveA, meadow.meta.id, LocalDate.of(2025, 1, 1)),
            HiveStay(testMeta(), hiveB, forest.meta.id, LocalDate.of(2025, 1, 1)),
        )
        harvest.batches.value = listOf(june, last)
        harvest.entries.value = listOf(
            HarvestEntry(testMeta(), june.meta.id, c1.meta.id, Grams(12_000)),
            HarvestEntry(testMeta(), june.meta.id, c2.meta.id, Grams(8_000)),
            HarvestEntry(testMeta(), last.meta.id, c1.meta.id, Grams(5_000)),
        )
    }

    private fun viewModel() = EvaluationsViewModel(
        colonies, hives, apiaries, harvest, extractions, treatments, times, bookings, sales, products, customers, honey, settings,
        log, TEST_CLOCK, TEST_ZONE, UnconfinedTestDispatcher(),
    )

    @Test
    fun `EV-01 the current year is chosen and the years with records are offered`() {
        val state = viewModel().state.value

        assertEquals(2026, state.year)
        assertEquals(listOf(2026, 2025), state.years)
        assertFalse(state.loading)
    }

    @Test
    fun `EV-02 the yield of the year is shown with the history of the last five years`() {
        val state = viewModel().state.value

        assertEquals(20_000L, state.yield.totalGrams)
        assertEquals(mapOf(2022 to 0L, 2023 to 0L, 2024 to 0L, 2025 to 5_000L, 2026 to 20_000L), state.yieldHistory)
    }

    @Test
    fun `EV-01 another year shows its figures`() {
        val edit = viewModel()

        edit.setYear(2025)

        assertEquals(5_000L, edit.state.value.yield.totalGrams)
    }

    @Test
    fun `EV-01 the apiary filter keeps the rows of one apiary and its sums`() {
        val edit = viewModel()
        assertEquals(setOf("Wiese", "Wald"), edit.state.value.apiaries.map { it.second }.toSet())

        edit.setApiary(meadow.meta.id)

        val yield = edit.state.value.yield
        assertEquals(listOf(meadow.meta.id), yield.perApiary.map { it.apiaryId })
        assertEquals(listOf(c1.meta.id), yield.perColony.map { it.colonyId })
        assertEquals(12_000L, yield.totalGrams)

        edit.setApiary(null)
        assertEquals(20_000L, edit.state.value.yield.totalGrams)
    }

    @Test
    fun `EV-03 the winter figures of the year and the series are shown`() {
        colonies.colonies.value = listOf(c1, c2.copy(status = de.oswaldpitscheider.hivedirector.core.model.ColonyStatus.DEAD))
        colonies.placements.value = colonies.placements.value.map { if (it.colonyId == c2.meta.id) it.copy(to = LocalDate.of(2026, 1, 20)) else it }

        val state = viewModel().state.value

        assertEquals(listOf(2, 1), listOf(state.winter.intoWinter, state.winter.losses))
        assertEquals(500, state.winterSeries[2026])
        assertEquals(setOf(2022, 2023, 2024, 2025, 2026), state.winterSeries.keys)
    }

    @Test
    fun `EV-11 BU-13 without the business folder the money, cost and sales say so instead of showing zero`() {
        val state = viewModel().state.value

        assertTrue(state.folderMissing)
        assertNull(state.money)
        assertNull(state.cost)
        assertNull(state.sales)
    }

    @Test
    fun `EV-06 EV-07 EV-08 with the business folder money, cost per kilogram, sales and the stock are shown`() {
        settings.businessFolder.value = "content://folder"
        bookings.bookings.value = listOf(Booking(testMeta(), BookingType.EXPENSE, LocalDate.of(2026, 3, 1), BookingCategory.MATERIAL, null, 40_000))
        val jars = product("Honig 500 g")
        products.products.value = listOf(jars)
        sales.sales.value = listOf(sale(jars, june.meta.id, 10, 800, "2026-07-01"))
        honey.stocks.value = listOf(batchStock(june, looseGrams = 1_000))

        val state = viewModel().state.value

        assertFalse(state.folderMissing)
        assertEquals(8_000L, state.money?.totals?.incomeCents)
        assertEquals(2_000L, state.cost?.centsPerKg)
        assertEquals(8_000L, state.sales?.totalCents)
        assertEquals(listOf("L26A01"), state.stock?.map { it.batch.code })
    }

    @Test
    fun `EV-05 EV-11 the hours need time entries and name how many persons were counted`() {
        assertNull(viewModel().state.value.hours)

        val person = UUID(4, 1)
        times.entries.value = listOf(TimeEntry(testMeta(), person, LocalDate.of(2026, 5, 1), 90, ActivityType.INSPECTION, apiaryId = meadow.meta.id))

        val hours = viewModel().state.value.hours
        assertNotNull(hours)
        assertEquals(90, hours?.totalMinutes)
        assertEquals(setOf(person), hours?.persons)
    }

    @Test
    fun `EV-04 the treatments of the year are listed`() {
        treatments.treatments.value = listOf(
            de.oswaldpitscheider.hivedirector.core.model.Treatment(testMeta(), c1.meta.id, LocalDate.of(2026, 8, 1), null, "Oxalsäure", null, 0),
        )

        assertEquals(listOf("Oxalsäure"), viewModel().state.value.treatments.map { it.product })
    }

    @Test
    fun `EV-10 sharing a table is logged as a step without content, a failure as an error of its area`() {
        val edit = viewModel()

        edit.csvShared()
        edit.csvFailed(java.io.IOException("disk full"))

        assertEquals(listOf(Steps.EVALUATION_SHARED), log.steps)
        assertEquals(listOf(ErrorArea.EVALUATIONS), log.errors.map { it.first })
    }

    @Test
    fun `EV-01 the chooser offers the current year and every earlier year with records, the newest first`() {
        val old = batch("L19A01", "2019-06-10")
        harvest.batches.value = listOf(june, last, old)
        treatments.treatments.value = listOf(
            de.oswaldpitscheider.hivedirector.core.model.Treatment(testMeta(), c1.meta.id, LocalDate.of(2021, 8, 1), null, "Oxalsäure", null, 0),
        )
        settings.businessFolder.value = "content://folder"
        bookings.bookings.value = listOf(Booking(testMeta(), BookingType.EXPENSE, LocalDate.of(2017, 3, 1), BookingCategory.MATERIAL, null, 40_000))

        val edit = viewModel()

        // 2025: a batch and the placements; 2022 to 2024 and 2018, 2020: nothing.
        assertEquals(listOf(2026, 2025, 2021, 2019, 2017), edit.state.value.years)
        edit.setYear(2019)
        assertEquals(2019, edit.state.value.year)
        // The charts over the years keep the last five.
        assertEquals(setOf(2022, 2023, 2024, 2025, 2026), edit.state.value.yieldHistory.keys)
    }

    @Test
    fun `EV-02 the table per colony shows the 20 best colonies until all are asked for, and the chart the 10 best apiaries`() {
        val many = (1..25).map { Colony(testMeta(), "Volk $it") }
        val stands = (1..12).map { Apiary(testMeta(), "Stand $it") }
        val boxes = (1..25).map { UUID(8, it.toLong()) }
        colonies.colonies.value = many
        apiaries.apiaries.value = stands
        colonies.placements.value = many.mapIndexed { i, c -> ColonyPlacement(testMeta(), c.meta.id, boxes[i], LocalDate.of(2025, 1, 1)) }
        hives.stays.value = boxes.mapIndexed { i, hive -> HiveStay(testMeta(), hive, stands[i % 12].meta.id, LocalDate.of(2025, 1, 1)) }
        harvest.entries.value = many.mapIndexed { i, c -> HarvestEntry(testMeta(), june.meta.id, c.meta.id, Grams(1_000 * (i + 1))) }

        val edit = viewModel()
        val state = edit.state.value

        assertEquals(25, state.yield.perColony.size)
        assertEquals(20, state.shownColonies.size)
        assertEquals(25_000L, state.shownColonies.first().grams)
        assertEquals(5, state.hiddenColonies)
        assertEquals(10, state.chartApiaries.size)
        assertEquals(state.yield.perApiary.take(10), state.chartApiaries)

        edit.showAllColonies()

        assertEquals(25, edit.state.value.shownColonies.size)
        assertEquals(0, edit.state.value.hiddenColonies)
    }
}
