package de.oswaldpitscheider.hivedirector.core.data.settings

import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/** Keys in the device-local settings. Renaming one loses the stored value. */
internal object SettingsKeys {
    val DEVICE_ID = stringPreferencesKey("deviceId")
    val SEASON_INTERVALS = stringPreferencesKey("seasonIntervals")
    val REMINDER_TIME = stringPreferencesKey("reminderTime")
    val LABEL_PAGE = stringPreferencesKey("labelPage")
    val SYNC_FOLDER = stringPreferencesKey("syncFolder")
    val LAST_SUCCESSFUL_SYNC = longPreferencesKey("lastSuccessfulSyncMillis")
    val SYNC_NOTICES = stringPreferencesKey("syncNotices")
}
