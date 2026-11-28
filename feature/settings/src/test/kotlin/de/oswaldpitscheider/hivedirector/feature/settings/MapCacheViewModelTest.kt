package de.oswaldpitscheider.hivedirector.feature.settings

import de.oswaldpitscheider.hivedirector.core.testing.FakeMapCache
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

// AM-09: "Delete map cache" empties the tile cache and says how much space it freed.
class MapCacheViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    @Test
    fun `AM-09 deleting the map cache says how much was freed, once`() = runTest {
        val cache = FakeMapCache(freed = 4_200_000)
        val viewModel = MapCacheViewModel(cache)

        viewModel.delete()

        assertEquals(1, cache.cleared)
        assertEquals(MapCacheMessage.Freed(4_200_000), viewModel.message.value)
        viewModel.messageShown()
        assertNull(viewModel.message.value)
    }

    @Test
    fun `AM-09 a failure is said`() = runTest {
        val viewModel = MapCacheViewModel(FakeMapCache(freed = null))

        viewModel.delete()

        assertEquals(MapCacheMessage.Failed, viewModel.message.value)
    }
}
