package de.oswaldpitscheider.hivedirector.core.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import kotlinx.coroutines.flow.first
import java.util.UUID

/** The random device ID, created on first use and kept in the device-local settings. */
class DataStoreDeviceIdProvider(
    private val dataStore: DataStore<Preferences>,
    private val ids: IdGenerator,
) : DeviceIdProvider {

    override suspend fun deviceId(): UUID {
        dataStore.data.first()[SettingsKeys.DEVICE_ID]?.let { return UUID.fromString(it) }
        // DataStore runs edits one at a time, so concurrent first calls see the id the first edit wrote.
        var id: UUID? = null
        dataStore.edit { prefs ->
            id = prefs[SettingsKeys.DEVICE_ID]?.let(UUID::fromString) ?: ids.newId().also { prefs[SettingsKeys.DEVICE_ID] = it.toString() }
        }
        return checkNotNull(id)
    }
}
