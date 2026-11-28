package de.oswaldpitscheider.hivedirector.core.data.map

import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class MapLibreMapCacheTest {
    @get:Rule
    val folder = TemporaryFolder()
    private val log = FakeErrorLog()

    @Test
    fun `AM-09 emptying the cache returns the space freed`() = runTest {
        val file = folder.newFile().apply { writeBytes(ByteArray(1_000)) }
        val cache = MapLibreMapCache({ file }, log) { file.writeBytes(ByteArray(100)); null }

        assertEquals(900L, cache.clear())
    }

    @Test
    fun `AM-09 without a cache file nothing is freed`() = runTest {
        val cache = MapLibreMapCache({ folder.root.resolve("none") }, log) { null }

        assertEquals(0L, cache.clear())
    }

    @Test
    fun `AM-09 a failure gives no result and reaches the error log`() = runTest {
        val cache = MapLibreMapCache({ folder.root.resolve("none") }, log) { "disk full" }

        assertEquals(null, cache.clear())
        assertEquals(ErrorArea.MAP, log.problems.single().first)
    }
}
