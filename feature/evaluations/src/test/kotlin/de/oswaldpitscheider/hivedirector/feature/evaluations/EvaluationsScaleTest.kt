package de.oswaldpitscheider.hivedirector.feature.evaluations

import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeBookingRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeCustomerRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestExtractionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHarvestRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHoneyStockRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeProductRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSaleRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTimeEntryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.ReferenceData
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.batch
import de.oswaldpitscheider.hivedirector.core.testing.fastestMillis
import de.oswaldpitscheider.hivedirector.core.testing.product
import de.oswaldpitscheider.hivedirector.core.testing.sale
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate

/** EV-12 with the reference data of a large operation, plus a year of harvest, hours, bookings and sales. */
@OptIn(ExperimentalCoroutinesApi::class)
class EvaluationsScaleTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val data = ReferenceData()

    @Test
    fun `EV-12 the figures of a year are calculated in less than 500 ms with the reference data`() {
        val colonies = FakeColonyRepository().apply {
            colonies.value = data.colonies
            placements.value = data.placements
        }
        val hives = FakeHiveRepository().apply {
            stays.value = data.hives.mapNotNull { hive -> hive.apiaryId?.let { HiveStay(testMeta(), hive.meta.id, it, LocalDate.of(2023, 1, 1)) } }
        }
        val apiaries = FakeApiaryRepository().apply { apiaries.value = data.apiaries }
        val batch = batch("L26A01", "2026-06-10")
        val harvest = FakeHarvestRepository().apply {
            batches.value = listOf(batch)
            entries.value = data.colonies.map { HarvestEntry(testMeta(), batch.meta.id, it.meta.id, Grams(15_000)) }
        }
        val treatments = FakeTreatmentRepository().apply { treatments.value = data.treatments }
        val times = FakeTimeEntryRepository().apply {
            entries.value = (0 until 5_000).map {
                TimeEntry(testMeta(), java.util.UUID(9, (it % 5).toLong()), LocalDate.of(2026, 1 + it % 10, 1 + it % 27), 60, ActivityType.entries[it % 9], colonyId = data.colonies[it % 1000].meta.id)
            }
        }
        val bookings = FakeBookingRepository().apply {
            bookings.value = (0 until 2_000).map { Booking(testMeta(), BookingType.EXPENSE, LocalDate.of(2026, 1 + it % 10, 1 + it % 27), BookingCategory.MATERIAL, null, 1_000 + it) }
        }
        val products = FakeProductRepository()
        val jars = product("Honig 500 g")
        products.products.value = listOf(jars)
        val sales = FakeSaleRepository(products).apply { sales.value = (0 until 1_000).map { sale(jars, batch.meta.id, 5, 800, "2026-07-%02d".format(1 + it % 28)) } }
        val settings = FakeSettingsRepository().apply { businessFolder.value = "content://folder" }

        var state: EvaluationsState? = null
        val millis = fastestMillis {
            state = EvaluationsViewModel(
                colonies, hives, apiaries, harvest, FakeHarvestExtractionRepository(), treatments, times, bookings, sales, products,
                FakeCustomerRepository(), FakeHoneyStockRepository(), settings, FakeErrorLog(), TEST_CLOCK, TEST_ZONE, UnconfinedTestDispatcher(),
            ).state.value
        }

        assertEquals(15_000_000L, state?.yield?.totalGrams)
        assertTrue(millis < 500, "$millis ms")
    }
}
