package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import de.oswaldpitscheider.hivedirector.feature.hives.FakeApiaryRepository
import app.cash.turbine.test
import de.oswaldpitscheider.hivedirector.core.ui.state.ScreenState
import de.oswaldpitscheider.hivedirector.feature.hives.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.feature.hives.apiary
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

class ApiaryListViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val repository = FakeApiaryRepository()
    private val viewModel = ApiaryListViewModel(repository)

    @Test
    fun `the list is loading until the apiaries are read`() = runTest {
        viewModel.state.test {
            assertEquals(ScreenState.Loading, awaitItem())
        }
    }

    @Test
    fun `without apiaries the list is empty`() = runTest {
        viewModel.state.test {
            skipItems(1)
            repository.apiaries.value = emptyList()

            assertEquals(ScreenState.Empty, awaitItem())
        }
    }

    @Test
    fun `the apiaries are listed by name`() = runTest {
        val home = apiary("Home", locationText = "Behind the house")
        val forest = apiary("Forest")

        viewModel.state.test {
            skipItems(1)
            repository.apiaries.value = listOf(home, forest)

            assertEquals(ScreenState.Content(listOf(forest, home)), awaitItem())
        }
    }
}
