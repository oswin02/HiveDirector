package de.oswaldpitscheider.hivedirector.core.data.settings

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/** Keys in the settings, which Android's backup carries. Renaming one loses the stored value. */
internal object SettingsKeys {
    val SEASON_INTERVALS = stringPreferencesKey("seasonIntervals")
    val REMINDER_TIME = stringPreferencesKey("reminderTime")
    val LABEL_PAGE = stringPreferencesKey("labelPage")
    val WALLPAPER_COLOURS = booleanPreferencesKey("wallpaperColours")
    val THEME_MODE = stringPreferencesKey("themeMode")
    val EXTENDED_VIEW = booleanPreferencesKey("extendedView")
    val ONLY_MINE = booleanPreferencesKey("onlyMine")
    val INSPECTION_REMINDERS = booleanPreferencesKey("inspectionReminders")
    val DUE_AHEAD_DAYS = intPreferencesKey("dueAheadDays")
    val DONE_DAYS = intPreferencesKey("doneDays")
    val LAST_AREA = stringPreferencesKey("lastArea")
    val DUE_SWITCH = stringPreferencesKey("dueSwitch")
    val CALENDAR_VIEW = stringPreferencesKey("calendarView")
    val LABEL_APP_LINE = booleanPreferencesKey("labelAppLine")
    val LABEL_TYPE_LINE = booleanPreferencesKey("labelTypeLine")
    val LABEL_CODES = stringPreferencesKey("labelCodes")

    /** GD-08: code and name per line, separated by a tab. */
    val CHOSEN_WEATHER_STATIONS = stringPreferencesKey("chosenWeatherStations")

    /** AM-11. */
    val MAP_NOTE_SERVER = stringPreferencesKey("mapNoteServer")
}

/** Keys in the device state, which Android's backup leaves out (SY-21). Renaming one loses the stored value. */
internal object DeviceKeys {
    val DEVICE_ID = stringPreferencesKey("deviceId")
    val SYNC_FOLDER = stringPreferencesKey("syncFolder")
    val LAST_SUCCESSFUL_SYNC = longPreferencesKey("lastSuccessfulSyncMillis")
    val SYNC_NOTICES = stringPreferencesKey("syncNotices")
    val MY_PERSON = stringPreferencesKey("myPerson")

    /** TT-03: the running timer as three fields; all or none. */
    val TIMER_STARTED = longPreferencesKey("timerStartedMillis")
    val TIMER_ACTIVITY = stringPreferencesKey("timerActivity")
    val TIMER_APIARY = stringPreferencesKey("timerApiary")
    val TIME_NOTICE_SEEN = booleanPreferencesKey("timeNoticeSeen")

    /** One line per connected person folder: the person ID, a space, the folder URI (BU-04). */
    val PERSON_FOLDERS = stringPreferencesKey("personFolders")
    val BUSINESS_FOLDER = stringPreferencesKey("businessFolder")
    val LAST_BUSINESS_SYNC = longPreferencesKey("lastBusinessSyncMillis")
    val ATTACHMENT_LOAD_PERIOD = stringPreferencesKey("attachmentLoadPeriod")
    val SCANNER_CONSENT = booleanPreferencesKey("scannerConsent")
    val ATTACHMENT_HINT_SEEN = booleanPreferencesKey("attachmentHintSeen")
    val SYNCED_FILE_FINGERPRINT = stringPreferencesKey("syncedFileFingerprint")
    val SYNCED_FILE_LAST_SYNC = longPreferencesKey("syncedFileLastSyncMillis")
    val SYNCED_YEAR_HASHES = stringPreferencesKey("syncedYearHashes")
    val SYNCED_COPY_STAMPS = stringPreferencesKey("syncedCopyStamps")
    val SYNCED_SKIPPED_COPIES = stringPreferencesKey("syncedSkippedCopies")
    val SYNCED_YEAR_STAMPS = stringPreferencesKey("syncedYearStamps")

    /** Kept in the settings before 0.8.0 and moved into the device state by [deviceDataStore]. */
    val MOVED_FROM_SETTINGS = listOf(SYNC_FOLDER, LAST_SUCCESSFUL_SYNC, SYNC_NOTICES)
}
