package de.oswaldpitscheider.hivedirector.core.data.settings

import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import java.io.File

/**
 * The settings store, carried by Android's backup. A damaged file is replaced with empty settings, so
 * every setting falls back to its default instead of every read and write failing
 * (data model: "Device-Local Data").
 */
fun settingsDataStore(
    scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
    file: () -> File,
): DataStore<Preferences> = PreferenceDataStoreFactory.create(
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
    scope = scope,
    produceFile = file,
)

/**
 * The device state: device ID and sync state, left out of Android's backup (SY-21, ADR 0026).
 * A damaged file is replaced, which gives a new device ID. On the first start after an update it
 * takes over the sync state from [settings]; the old device ID is dropped there, not moved, because
 * a settings file restored from an old backup may carry another phone's ID.
 */
fun deviceDataStore(
    settings: DataStore<Preferences>,
    scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
    file: () -> File,
): DataStore<Preferences> = PreferenceDataStoreFactory.create(
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
    migrations = listOf(SyncStateFromSettings(settings)),
    scope = scope,
    produceFile = file,
)

private class SyncStateFromSettings(private val settings: DataStore<Preferences>) : DataMigration<Preferences> {
    private val keys = DeviceKeys.MOVED_FROM_SETTINGS + DeviceKeys.DEVICE_ID

    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        settings.data.first().asMap().keys.any { it in keys }

    override suspend fun migrate(currentData: Preferences): Preferences {
        val old = settings.data.first()
        return currentData.toMutablePreferences().apply {
            for (key in DeviceKeys.MOVED_FROM_SETTINGS) {
                @Suppress("UNCHECKED_CAST")
                key as Preferences.Key<Any>
                if (!contains(key)) old[key]?.let { set(key, it) }
            }
        }.toPreferences()
    }

    override suspend fun cleanUp() {
        settings.edit { prefs -> keys.forEach { prefs.remove(it) } }
    }
}
