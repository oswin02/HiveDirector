package de.oswaldpitscheider.hivedirector.feature.evaluations

import de.oswaldpitscheider.hivedirector.core.model.HiveStay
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
import de.oswaldpitscheider.hivedirector.core.testing.fastestMillis
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.LocalDate

/** EV-12 with the reference data of a large operation, with ten years of harvest, hours, bookings and sales. */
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
            stays.value = data.hives.mapNotNull { hive -> hive.apiaryId?.let { HiveStay(testMeta(), hive.meta.id, it, LocalDate.of(2016, 1, 1)) } }
        }
        val apiaries = FakeApiaryRepository().apply { apiaries.value = data.apiaries }
        val harvest = FakeHarvestRepository().apply {
            batches.value = data.harvestBatches
            entries.value = data.harvestEntries
        }
        val treatments = FakeTreatmentRepository().apply { treatments.value = data.treatments }
        val times = FakeTimeEntryRepository().apply { entries.value = data.timeEntries }
        val bookings = FakeBookingRepository().apply { bookings.value = data.bookings }
        val products = FakeProductRepository().apply { products.value = listOf(data.jars) }
        val sales = FakeSaleRepository(products).apply { sales.value = data.sales }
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
