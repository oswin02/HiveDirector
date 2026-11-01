package de.oswaldpitscheider.hivedirector.core.data.settings

import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.time.LocalTime
import java.util.UUID

// Data model, device-local data: a damaged settings file is replaced with empty settings.
class SettingsDataStoreTest {

    @TempDir
    lateinit var dir: File

    private val ids = IdGenerator { UUID(0L, 42L) }

    @Test
    fun `a damaged settings file gives the default settings and a new device id instead of an error`() = runTest {
        val file = File(dir, "settings.preferences_pb").apply { writeText("this is not a settings file") }
        val store = settingsDataStore(scope = backgroundScope) { file }

        val settings = DataStoreSettingsRepository(store, store)
        val devices = DataStoreDeviceIdProvider(store, ids)

        assertEquals(SeasonIntervals.DEFAULT, settings.seasonIntervals.first())
        assertEquals(LocalTime.of(8, 0), settings.reminderTime.first())
        assertEquals(UUID(0L, 42L), devices.deviceId())
    }

    @Test
    fun `the new device id is kept after the damaged file was replaced`() = runTest {
        val file = File(dir, "settings.preferences_pb").apply { writeText("this is not a settings file") }
        val store = settingsDataStore(scope = backgroundScope) { file }
        val devices = DataStoreDeviceIdProvider(store, ids)

        val first = devices.deviceId()

        assertEquals(first, DataStoreDeviceIdProvider(store, IdGenerator { UUID(0L, 7L) }).deviceId())
    }
}
