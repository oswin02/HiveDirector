package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import app.cash.turbine.test
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeHiveRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeInspectionRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTreatmentRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.RecordingDispatcher
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class ApiaryOverviewViewModelTest {
    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val apiaries = FakeApiaryRepository()
    private val hives = FakeHiveRepository().apply { hives.value = emptyList() }
    private val computation = RecordingDispatcher()
    private val viewModel = ApiaryOverviewViewModel(
        apiaries, hives, FakeColonyRepository(), FakeInspectionRepository(), FakeTreatmentRepository(), FakeSettingsRepository(), TEST_CLOCK, TEST_ZONE, computation,
    )

    @Test
    fun `LO-04 the overview lists the apiaries, built off the main thread (LO-01)`() = runTest {
        viewModel.state.test {
            skipItems(1)
            apiaries.apiaries.value = listOf(apiary("Waldrand"), apiary("Obstwiese"))

            assertEquals(listOf("Obstwiese", "Waldrand"), (awaitItem() as ScreenState.Content).value.map { it.name })
        }
        assertTrue(computation.dispatched > 0)
    }

    @Test
    fun `LO-05 with no apiary or exactly one, Apiaries starts with the colony list`() = runTest {
        viewModel.startsWithColonies.test {
            skipItems(1)
            apiaries.apiaries.value = emptyList()
            assertEquals(true, awaitItem())
            apiaries.apiaries.value = listOf(apiary("Obstwiese"))
            expectNoEvents()
            apiaries.apiaries.value = listOf(apiary("Obstwiese"), apiary("Waldrand"))
            assertEquals(false, awaitItem())
        }
    }
}
