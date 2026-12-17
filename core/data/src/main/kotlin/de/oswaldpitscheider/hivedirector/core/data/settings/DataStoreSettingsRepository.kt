package de.oswaldpitscheider.hivedirector.core.data.settings

import de.oswaldpitscheider.hivedirector.core.model.CalendarView
import de.oswaldpitscheider.hivedirector.core.model.DueSwitch
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.LabelCodes
import de.oswaldpitscheider.hivedirector.core.model.RunningTimer
import de.oswaldpitscheider.hivedirector.core.model.ThemeMode
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNoticeCodec
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotices
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncedFile
import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.net.URLDecoder
import java.net.URLEncoder
import java.time.Instant
import java.time.LocalTime
import java.util.UUID

/**
 * Device-local settings in DataStore Preferences (ADR 0006): the beekeeper's choices in [dataStore], the sync state
 * of this device in [device], which Android's backup leaves out (SY-21). Unreadable values fall back to their defaults.
 */
class DataStoreSettingsRepository(
    private val dataStore: DataStore<Preferences>,
    private val device: DataStore<Preferences>,
) : SettingsRepository {

    override val seasonIntervals: Flow<SeasonIntervals> = dataStore.read { prefs ->
        prefs[SettingsKeys.SEASON_INTERVALS]?.let(SeasonIntervalsText::parse) ?: SeasonIntervals.DEFAULT
    }

    override suspend fun setSeasonIntervals(value: SeasonIntervals) {
        dataStore.edit { it[SettingsKeys.SEASON_INTERVALS] = SeasonIntervalsText.format(value) }
    }

    override val reminderTime: Flow<LocalTime> = dataStore.read { prefs ->
        prefs[SettingsKeys.REMINDER_TIME]?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: DEFAULT_REMINDER_TIME
    }

    override suspend fun setReminderTime(value: LocalTime) {
        dataStore.edit { it[SettingsKeys.REMINDER_TIME] = value.toString() }
    }

    override val labelPage: Flow<LabelPage> = dataStore.read { prefs ->
        prefs[SettingsKeys.LABEL_PAGE]?.let(LabelPageText::parse) ?: LabelPage.DEFAULT
    }

    override suspend fun setLabelPage(value: LabelPage) {
        dataStore.edit { it[SettingsKeys.LABEL_PAGE] = LabelPageText.format(value) }
    }

    override val extendedView: Flow<Boolean?> = dataStore.read { it[SettingsKeys.EXTENDED_VIEW] }

    override suspend fun setExtendedView(on: Boolean) {
        dataStore.edit { it[SettingsKeys.EXTENDED_VIEW] = on }
    }

    // One edit reads and writes, so it cannot overwrite a choice stored in between.
    override suspend fun initExtendedView(on: Boolean) {
        dataStore.edit { if (SettingsKeys.EXTENDED_VIEW !in it) it[SettingsKeys.EXTENDED_VIEW] = on }
    }

    override val themeMode: Flow<ThemeMode> = dataStore.read { prefs ->
        prefs[SettingsKeys.THEME_MODE]?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } } ?: ThemeMode.SYSTEM
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[SettingsKeys.THEME_MODE] = mode.name }
    }

    override val wallpaperColours: Flow<Boolean> = dataStore.read { it[SettingsKeys.WALLPAPER_COLOURS] ?: false }

    override suspend fun setWallpaperColours(on: Boolean) {
        dataStore.edit { it[SettingsKeys.WALLPAPER_COLOURS] = on }
    }

    override val scannerConsent: Flow<Boolean> = device.read { it[DeviceKeys.SCANNER_CONSENT] ?: false }

    override val attachmentHintSeen: Flow<Boolean> = device.read { it[DeviceKeys.ATTACHMENT_HINT_SEEN] ?: false }

    override suspend fun setAttachmentHintSeen() {
        device.edit { it[DeviceKeys.ATTACHMENT_HINT_SEEN] = true }
    }

    override suspend fun setScannerConsent(agreed: Boolean) {
        device.edit { it[DeviceKeys.SCANNER_CONSENT] = agreed }
    }

    override val syncFolder: Flow<String?> = device.read { it[DeviceKeys.SYNC_FOLDER] }

    override suspend fun setSyncFolder(uri: String?) {
        device.edit { prefs ->
            if (uri == null) prefs.remove(DeviceKeys.SYNC_FOLDER) else prefs[DeviceKeys.SYNC_FOLDER] = uri
        }
    }

    override val runningTimer: Flow<RunningTimer?> = device.read { prefs ->
        val started = prefs[DeviceKeys.TIMER_STARTED]
        val activity = prefs[DeviceKeys.TIMER_ACTIVITY]?.let(ActivityType::fromCode)
        if (started == null || activity == null) {
            null
        } else {
            RunningTimer(Instant.ofEpochMilli(started), activity, prefs[DeviceKeys.TIMER_APIARY]?.let { runCatching { UUID.fromString(it) }.getOrNull() })
        }
    }

    override suspend fun setRunningTimer(timer: RunningTimer?) {
        device.edit { prefs ->
            if (timer == null) {
                prefs.remove(DeviceKeys.TIMER_STARTED)
                prefs.remove(DeviceKeys.TIMER_ACTIVITY)
                prefs.remove(DeviceKeys.TIMER_APIARY)
            } else {
                prefs[DeviceKeys.TIMER_STARTED] = timer.startedAt.toEpochMilli()
                prefs[DeviceKeys.TIMER_ACTIVITY] = timer.activity.code
                if (timer.apiaryId == null) prefs.remove(DeviceKeys.TIMER_APIARY) else prefs[DeviceKeys.TIMER_APIARY] = timer.apiaryId.toString()
            }
        }
    }

    override val timeNoticeSeen: Flow<Boolean> = device.read { it[DeviceKeys.TIME_NOTICE_SEEN] ?: false }

    override suspend fun setTimeNoticeSeen() {
        device.edit { it[DeviceKeys.TIME_NOTICE_SEEN] = true }
    }

    override val personFolders: Flow<Map<UUID, String>> = device.read { prefs -> parsePersonFolders(prefs[DeviceKeys.PERSON_FOLDERS]) }

    override suspend fun connectPersonFolder(person: UUID, uri: String) = editPersonFolders { it + (person to uri) }

    override suspend fun disconnectPersonFolder(person: UUID) = editPersonFolders { it - person }

    /** Reads and writes in one edit, so two changes at once cannot lose one. */
    private suspend fun editPersonFolders(change: (Map<UUID, String>) -> Map<UUID, String>) {
        device.edit { prefs ->
            val next = change(parsePersonFolders(prefs[DeviceKeys.PERSON_FOLDERS]))
            if (next.isEmpty()) prefs.remove(DeviceKeys.PERSON_FOLDERS) else prefs[DeviceKeys.PERSON_FOLDERS] = next.entries.joinToString("\n") { (id, uri) -> "$id $uri" }
        }
    }

    /** A URI holds no space (it is percent-encoded); a line that does not fit is ignored. */
    private fun parsePersonFolders(text: String?): Map<UUID, String> = text.orEmpty().lines().mapNotNull { line ->
        val id = line.substringBefore(' ', "").let { runCatching { UUID.fromString(it) }.getOrNull() }
        val uri = line.substringAfter(' ', "")
        if (id != null && uri.isNotEmpty()) id to uri else null
    }.toMap()

    override val businessFolder: Flow<String?> = device.read { it[DeviceKeys.BUSINESS_FOLDER] }

    override suspend fun connectBusinessFolder(uri: String) {
        device.edit { it[DeviceKeys.BUSINESS_FOLDER] = uri }
    }

    override suspend fun disconnectBusinessFolder() {
        device.edit { prefs ->
            prefs.remove(DeviceKeys.BUSINESS_FOLDER)
            prefs.remove(DeviceKeys.LAST_BUSINESS_SYNC)
        }
    }

    override val lastBusinessSync: Flow<Instant?> = device.read { prefs -> prefs[DeviceKeys.LAST_BUSINESS_SYNC]?.let(Instant::ofEpochMilli) }

    override suspend fun setLastBusinessSync(at: Instant) {
        device.edit { it[DeviceKeys.LAST_BUSINESS_SYNC] = at.toEpochMilli() }
    }

    override val attachmentLoadPeriod: Flow<de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentLoadPeriod> =
        device.read { prefs -> de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentLoadPeriod.fromCode(prefs[DeviceKeys.ATTACHMENT_LOAD_PERIOD]) }

    override suspend fun setAttachmentLoadPeriod(period: de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentLoadPeriod) {
        device.edit { it[DeviceKeys.ATTACHMENT_LOAD_PERIOD] = period.code }
    }

    override val lastSuccessfulSync: Flow<Instant?> = device.read { prefs ->
        prefs[DeviceKeys.LAST_SUCCESSFUL_SYNC]?.let(Instant::ofEpochMilli)
    }

    override suspend fun setLastSuccessfulSync(at: Instant) {
        device.edit { it[DeviceKeys.LAST_SUCCESSFUL_SYNC] = at.toEpochMilli() }
    }

    override val syncNotices: Flow<SyncNotices> = device.read { prefs ->
        prefs[DeviceKeys.SYNC_NOTICES]?.let(SyncNoticeCodec::decode) ?: SyncNotices.NONE
    }

    override suspend fun setSyncNotices(value: SyncNotices) {
        device.edit { it[DeviceKeys.SYNC_NOTICES] = SyncNoticeCodec.encode(value) }
    }

    override val lastSyncedFile: Flow<SyncedFile?> = device.read { prefs ->
        val fingerprint = prefs[DeviceKeys.SYNCED_FILE_FINGERPRINT]
        val lastSync = prefs[DeviceKeys.SYNCED_FILE_LAST_SYNC]
        if (fingerprint == null || lastSync == null) null else SyncedFile(fingerprint, Instant.ofEpochMilli(lastSync), yearHashesOf(prefs[DeviceKeys.SYNCED_YEAR_HASHES]), copyStampsOf(prefs[DeviceKeys.SYNCED_COPY_STAMPS]), copyStampsOf(prefs[DeviceKeys.SYNCED_SKIPPED_COPIES]), yearStampsOf(prefs[DeviceKeys.SYNCED_YEAR_STAMPS]))
    }

    override suspend fun setLastSyncedFile(value: SyncedFile?) {
        device.edit { prefs ->
            if (value == null) {
                prefs.remove(DeviceKeys.SYNCED_FILE_FINGERPRINT)
                prefs.remove(DeviceKeys.SYNCED_FILE_LAST_SYNC)
                prefs.remove(DeviceKeys.SYNCED_YEAR_HASHES)
                prefs.remove(DeviceKeys.SYNCED_COPY_STAMPS)
                prefs.remove(DeviceKeys.SYNCED_SKIPPED_COPIES)
                prefs.remove(DeviceKeys.SYNCED_YEAR_STAMPS)
            } else {
                prefs[DeviceKeys.SYNCED_YEAR_HASHES] = value.yearHashes.entries.sortedBy { it.key }.joinToString(",") { "${it.key}=${it.value}" }
                prefs[DeviceKeys.SYNCED_COPY_STAMPS] = value.copyStamps.toSortedMap().entries.joinToString(",") { "${URLEncoder.encode(it.key, "UTF-8")}=${URLEncoder.encode(it.value, "UTF-8")}" }
                prefs[DeviceKeys.SYNCED_SKIPPED_COPIES] = value.skippedCopies.toSortedMap().entries.joinToString(",") { "${URLEncoder.encode(it.key, "UTF-8")}=${URLEncoder.encode(it.value, "UTF-8")}" }
                prefs[DeviceKeys.SYNCED_YEAR_STAMPS] = value.yearStamps.toSortedMap().entries.joinToString(",") { "${it.key}=${URLEncoder.encode(it.value, "UTF-8")}" }
                prefs[DeviceKeys.SYNCED_FILE_FINGERPRINT] = value.fingerprint
                prefs[DeviceKeys.SYNCED_FILE_LAST_SYNC] = value.lastSyncAt.toEpochMilli()
            }
        }
    }

    override val myPerson: Flow<UUID?> = device.read { prefs ->
        prefs[DeviceKeys.MY_PERSON]?.let { runCatching { UUID.fromString(it) }.getOrNull() }
    }

    override suspend fun setMyPerson(id: UUID?) {
        device.edit { prefs -> if (id == null) prefs.remove(DeviceKeys.MY_PERSON) else prefs[DeviceKeys.MY_PERSON] = id.toString() }
    }

    override val labelAppLine: Flow<Boolean> = dataStore.read { it[SettingsKeys.LABEL_APP_LINE] ?: true }

    override suspend fun setLabelAppLine(on: Boolean) {
        dataStore.edit { it[SettingsKeys.LABEL_APP_LINE] = on }
    }

    override val labelTypeLine: Flow<Boolean> = dataStore.read { it[SettingsKeys.LABEL_TYPE_LINE] ?: false }

    override suspend fun setLabelTypeLine(on: Boolean) {
        dataStore.edit { it[SettingsKeys.LABEL_TYPE_LINE] = on }
    }

    override val labelCodes: Flow<LabelCodes> = dataStore.read { prefs ->
        prefs[SettingsKeys.LABEL_CODES]?.let { stored -> LabelCodes.entries.firstOrNull { it.name == stored } } ?: LabelCodes.ANY_CAMERA
    }

    override suspend fun setLabelCodes(value: LabelCodes) {
        dataStore.edit { it[SettingsKeys.LABEL_CODES] = value.name }
    }

    override val inspectionReminders: Flow<Boolean> = dataStore.read { it[SettingsKeys.INSPECTION_REMINDERS] ?: true }

    override suspend fun setInspectionReminders(on: Boolean) {
        dataStore.edit { it[SettingsKeys.INSPECTION_REMINDERS] = on }
    }

    override val dueAheadDays: Flow<Int?> = dataStore.read { it[SettingsKeys.DUE_AHEAD_DAYS] }

    override suspend fun setDueAheadDays(days: Int?) {
        dataStore.edit { if (days == null) it.remove(SettingsKeys.DUE_AHEAD_DAYS) else it[SettingsKeys.DUE_AHEAD_DAYS] = days }
    }

    override val doneDays: Flow<Int> = dataStore.read { it[SettingsKeys.DONE_DAYS] ?: 14 }

    override suspend fun setDoneDays(days: Int) {
        dataStore.edit { it[SettingsKeys.DONE_DAYS] = days }
    }

    override val onlyMine: Flow<Boolean> = dataStore.read { it[SettingsKeys.ONLY_MINE] ?: false }

    override suspend fun setOnlyMine(on: Boolean) {
        dataStore.edit { it[SettingsKeys.ONLY_MINE] = on }
    }

    override val lastArea: Flow<String?> = dataStore.read { it[SettingsKeys.LAST_AREA] }

    override suspend fun setLastArea(name: String) {
        dataStore.edit { it[SettingsKeys.LAST_AREA] = name }
    }

    override val dueSwitch: Flow<DueSwitch> = dataStore.read { prefs ->
        prefs[SettingsKeys.DUE_SWITCH]?.let { stored -> DueSwitch.entries.firstOrNull { it.name == stored } } ?: DueSwitch.OVERVIEW
    }

    override suspend fun setDueSwitch(value: DueSwitch) {
        dataStore.edit { it[SettingsKeys.DUE_SWITCH] = value.name }
    }

    override val calendarView: Flow<CalendarView> = dataStore.read { prefs ->
        prefs[SettingsKeys.CALENDAR_VIEW]?.let { stored -> CalendarView.entries.firstOrNull { it.name == stored } } ?: CalendarView.MONTH
    }

    override suspend fun setCalendarView(value: CalendarView) {
        dataStore.edit { it[SettingsKeys.CALENDAR_VIEW] = value.name }
    }

    override val chosenWeatherStations: Flow<List<ChosenStation>> = dataStore.read { prefs ->
        prefs[SettingsKeys.CHOSEN_WEATHER_STATIONS]?.let(::parseStations).orEmpty()
    }

    override suspend fun setChosenWeatherStations(value: List<ChosenStation>) {
        val text = value.take(ChosenStation.MAX).joinToString("\n") { "${it.code.clean()}\t${it.name.clean()}" }
        dataStore.edit { it[SettingsKeys.CHOSEN_WEATHER_STATIONS] = text }
    }

    override val mapNoteServer: Flow<String?> = dataStore.read { it[SettingsKeys.MAP_NOTE_SERVER] }

    override suspend fun setMapNoteServer(value: String) {
        dataStore.edit { it[SettingsKeys.MAP_NOTE_SERVER] = value }
    }

    private fun String.clean() = replace(Regex("[\\t\\r\\n]+"), " ").trim()

    /** One station per line, code and name separated by a tab; a line without a code and a name is left out. */
    private fun parseStations(text: String): List<ChosenStation> = text.lines().mapNotNull { line ->
        val parts = line.split('\t')
        if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) ChosenStation(parts[0], parts[1]) else null
    }.take(ChosenStation.MAX)

    private fun <T> DataStore<Preferences>.read(value: (Preferences) -> T): Flow<T> = data.map(value).distinctUntilChanged()

    companion object {
        /** RM-31. */
        val DEFAULT_REMINDER_TIME: LocalTime = LocalTime.of(8, 0)
    }
}

/** SY-24: the year hashes as stored, `2019=hash,2020=hash`; an entry that does not parse is left out, so that file is read again. */
private fun yearHashesOf(stored: String?): Map<Int, String> =
    stored.orEmpty().split(',').mapNotNull { entry -> entry.split('=', limit = 2).takeIf { it.size == 2 }?.let { (year, hash) -> year.toIntOrNull()?.let { it to hash } } }.toMap()

/** SY-39: the stamps of the year files as stored, `2019=stamp` with the stamp URL-encoded; an entry that does not parse is left out, so that file is read again. */
private fun yearStampsOf(stored: String?): Map<Int, String> =
    copyStampsOf(stored).mapNotNull { (year, stamp) -> year.toIntOrNull()?.let { it to stamp } }.toMap()

/** SY-26: the stamps of the merged conflict copies as stored, `name=stamp,name=stamp` with both URL-encoded; an entry that does not parse is left out, so that copy is read again. */
private fun copyStampsOf(stored: String?): Map<String, String> =
    stored.orEmpty().split(',').mapNotNull { entry ->
        entry.split('=', limit = 2).takeIf { it.size == 2 }?.let { (name, stamp) -> URLDecoder.decode(name, "UTF-8") to URLDecoder.decode(stamp, "UTF-8") }
    }.toMap()
