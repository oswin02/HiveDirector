package de.oswaldpitscheider.hivedirector.core.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.util.UUID

class DataStoreDeviceIdProviderTest {

    @TempDir
    lateinit var dir: File

    private var created = 0
    private val ids = IdGenerator { UUID(0L, (++created).toLong()) }

    private fun TestScope.store() =
        PreferenceDataStoreFactory.create(scope = backgroundScope) { File(dir, "settings.preferences_pb") }

    @Test
    fun `the device id is created on first use and then always the same`() = runTest {
        val devices = DataStoreDeviceIdProvider(store(), ids)

        val first = devices.deviceId()

        assertEquals(UUID(0L, 1L), first)
        assertEquals(first, devices.deviceId())
        assertEquals(1, created)
    }

    @Test
    fun `concurrent first calls agree on one id`() = runTest {
        val devices = DataStoreDeviceIdProvider(store(), ids)

        val all = (1..20).map { async { devices.deviceId() } }.awaitAll()

        assertEquals(1, all.toSet().size)
    }

    @Test
    fun `the device id survives a restart of the store`() = runTest {
        val firstJob = Job()
        val first = CoroutineScope(firstJob + StandardTestDispatcher(testScheduler))
        val before = DataStoreDeviceIdProvider(PreferenceDataStoreFactory.create(scope = first) { File(dir, "settings.preferences_pb") }, ids)
        val id = before.deviceId()
        firstJob.cancelAndJoin() // The file is released only when the first store has stopped.

        val after = DataStoreDeviceIdProvider(store(), ids)

        assertEquals(id, after.deviceId())
    }
}
