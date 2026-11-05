package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// AL-05: the apiaries offered for a position shared from a map app.
class SharedPositionViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val apiaries = FakeApiaryRepository()

    @Test
    fun `AL-05 the apiaries are offered in natural order of their names`() {
        apiaries.apiaries.value = listOf(apiary("Hof 10"), apiary("Hof 2"), apiary("Almwiese"))

        val state = SharedPositionViewModel(apiaries).state.value

        assertEquals(listOf("Almwiese", "Hof 2", "Hof 10"), state.apiaries.map { it.name })
        assertEquals(false, state.loading)
    }

    @Test
    fun `AL-05 without apiaries only a new one can be chosen`() {
        apiaries.apiaries.value = emptyList()

        val state = SharedPositionViewModel(apiaries).state.value

        assertTrue(state.apiaries.isEmpty())
        assertEquals(false, state.loading)
    }

    @Test
    fun `AL-05 until the apiaries are read the list is loading`() {
        assertEquals(true, SharedPositionViewModel(apiaries).state.value.loading)
    }
}
