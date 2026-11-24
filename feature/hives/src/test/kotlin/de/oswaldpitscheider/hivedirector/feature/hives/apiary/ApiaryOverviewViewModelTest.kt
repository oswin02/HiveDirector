package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import app.cash.turbine.test
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeContactRepository
import de.oswaldpitscheider.hivedirector.core.testing.contact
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
    private val contacts = FakeContactRepository(apiaries.apiaries)
    private val hives = FakeHiveRepository().apply { hives.value = emptyList() }
    private val computation = RecordingDispatcher()
    private val inspections = FakeInspectionRepository()
    private val viewModel = ApiaryOverviewViewModel(
        apiaries, contacts, hives, FakeColonyRepository(), inspections, FakeTreatmentRepository(), FakeSettingsRepository(), TEST_CLOCK, TEST_ZONE, computation,
    )

    @Test
    fun `AC-08 the apiaries are filtered by contact, and only contacts with apiaries are offered`() = runTest {
        val anna = contact("Anna")
        val bert = contact("Bert")
        val ute = contact("Ute")
        contacts.contacts.value = listOf(ute, bert, anna)
        apiaries.apiaries.value = listOf(apiary("Linde", contactId = anna.meta.id), apiary("Wiese", contactId = anna.meta.id), apiary("Bach", contactId = bert.meta.id), apiary("Hang"))

        viewModel.state.test {
            assertEquals(listOf("Bach", "Hang", "Linde", "Wiese"), awaitContent().map { it.name })
            assertEquals(listOf(anna.meta.id to "Anna", bert.meta.id to "Bert"), viewModel.contactFilter.value.options)

            viewModel.filterByContact(anna.meta.id)
            assertEquals(listOf("Linde", "Wiese"), awaitContent().map { it.name })
            assertEquals(anna.meta.id, viewModel.contactFilter.value.selected)

            viewModel.filterByContact(null)
            assertEquals(4, awaitContent().size)
        }
    }

    private suspend fun app.cash.turbine.ReceiveTurbine<ScreenState<List<ApiaryOverviewItem>>>.awaitContent(): List<ApiaryOverviewItem> {
        while (true) {
            val item = awaitItem()
            if (item is ScreenState.Content) return item.value
        }
    }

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
    fun `LO-01 the overview reads the latest inspection of each colony, not all inspections`() = runTest {
        viewModel.state.test {
            skipItems(1)
            apiaries.apiaries.value = listOf(apiary("Waldrand"))
            awaitItem()
        }
        assertEquals(0, inspections.allReads)
    }
}
