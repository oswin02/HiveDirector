package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import de.oswaldpitscheider.hivedirector.core.model.ColonySelection
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.util.UUID

class ApiaryPagerViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val selection = ColonySelection()

    @Test
    fun `LO-18 the apiaries swipe while no colony is selected`() {
        val viewModel = ApiaryPagerViewModel(selection)
        assertTrue(viewModel.swipes.value)
    }

    @Test
    fun `LO-18 WA-08 the apiaries do not swipe while colonies are selected, and again once the selection is cleared`() {
        val viewModel = ApiaryPagerViewModel(selection)
        selection.toggle(UUID.randomUUID(), UUID.randomUUID())
        assertFalse(viewModel.swipes.value)

        selection.clear()
        assertTrue(viewModel.swipes.value)
    }
}
