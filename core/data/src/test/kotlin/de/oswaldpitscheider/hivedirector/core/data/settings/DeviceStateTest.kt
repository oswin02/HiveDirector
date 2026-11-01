package de.oswaldpitscheider.hivedirector.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotice
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNoticeCodec
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.time.Instant
import java.time.LocalTime
import java.util.UUID

// SY-21: the sync state of this device lives apart from the settings, so the Android backup can leave it out.
class DeviceStateTest {

    @TempDir
    lateinit var dir: File

    private var created = 0L
    private val ids = IdGenerator { UUID(0L, ++created) }

    private val settingsFile get() = File(dir, "settings.preferences_pb")
    private val deviceFile get() = File(dir, "device.preferences_pb")

    private class Stores(val settings: DataStore<Preferences>, val device: DataStore<Preferences>, val job: Job)

    /** Both stores on their own job, so a test can stop them and open the files again, as after a restart. */
    private fun TestScope.open(): Stores {
        val job = Job()
        val scope = CoroutineScope(job + StandardTestDispatcher(testScheduler))
        val settings = settingsDataStore(scope) { settingsFile }
        return Stores(settings, deviceDataStore(settings, scope) { deviceFile }, job)
    }

    @Test
    fun `SY-21 the sync state is kept in the device store, not in the settings`() = runTest {
        val stores = open()
        val settings = DataStoreSettingsRepository(stores.settings, stores.device)

        settings.setSyncFolder("content://folder")
        settings.setLastSuccessfulSync(Instant.parse("2026-11-01T08:00:00Z"))
        settings.setSyncNotices(SyncNotices(listOf(SyncNotice.LongTimeNoSync), unread = true))
        settings.setReminderTime(LocalTime.of(7, 15))
        DataStoreDeviceIdProvider(stores.device, ids).deviceId()

        val inSettings = stores.settings.data.first().asMap().keys.map { it.name }.toSet()
        val inDevice = stores.device.data.first().asMap().keys.map { it.name }.toSet()
        assertEquals(setOf("reminderTime"), inSettings)
        assertEquals(setOf("deviceId", "syncFolder", "lastSuccessfulSyncMillis", "syncNotices"), inDevice)
        stores.job.cancelAndJoin()
    }

    @Test
    fun `SY-21 a restored app without the device store gets a new device ID and keeps its settings`() = runTest {
        val before = open()
        DataStoreSettingsRepository(before.settings, before.device).apply {
            setReminderTime(LocalTime.of(7, 15))
            setSyncFolder("content://folder")
        }
        val oldId = DataStoreDeviceIdProvider(before.device, ids).deviceId()
        before.job.cancelAndJoin()
        assertTrue(deviceFile.delete()) // The backup did not carry it.

        val after = open()
        val settings = DataStoreSettingsRepository(after.settings, after.device)

        assertEquals(LocalTime.of(7, 15), settings.reminderTime.first())
        assertNull(settings.syncFolder.first())
        assertNotEquals(oldId, DataStoreDeviceIdProvider(after.device, ids).deviceId())
        after.job.cancelAndJoin()
    }

    @Test
    fun `SY-21 an update moves the sync state out of the settings, but not the device ID`() = runTest {
        val notices = SyncNotices(listOf(SyncNotice.LongTimeNoSync), unread = true)
        val oldId = UUID(7L, 7L)
        val oldJob = Job()
        val old = PreferenceDataStoreFactory.create(scope = CoroutineScope(oldJob + StandardTestDispatcher(testScheduler))) { settingsFile }
        old.edit {
            it[stringPreferencesKey("deviceId")] = oldId.toString()
            it[stringPreferencesKey("syncFolder")] = "content://folder"
            it[longPreferencesKey("lastSuccessfulSyncMillis")] = 1_000L
            it[stringPreferencesKey("syncNotices")] = SyncNoticeCodec.encode(notices)
            it[stringPreferencesKey("reminderTime")] = "07:15"
        }
        oldJob.cancelAndJoin()

        val stores = open()
        val settings = DataStoreSettingsRepository(stores.settings, stores.device)

        assertEquals("content://folder", settings.syncFolder.first())
        assertEquals(Instant.ofEpochMilli(1_000L), settings.lastSuccessfulSync.first())
        assertEquals(notices, settings.syncNotices.first())
        assertEquals(LocalTime.of(7, 15), settings.reminderTime.first())
        assertNotEquals(oldId, DataStoreDeviceIdProvider(stores.device, ids).deviceId())
        assertEquals(setOf("reminderTime"), stores.settings.data.first().asMap().keys.map { it.name }.toSet())
        stores.job.cancelAndJoin()
    }
}
