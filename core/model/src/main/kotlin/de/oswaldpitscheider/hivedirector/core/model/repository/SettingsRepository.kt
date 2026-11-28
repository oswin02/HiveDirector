package de.oswaldpitscheider.hivedirector.core.model.repository

import de.oswaldpitscheider.hivedirector.core.model.CalendarView
import de.oswaldpitscheider.hivedirector.core.model.DueSwitch
import de.oswaldpitscheider.hivedirector.core.model.LabelCodes
import de.oswaldpitscheider.hivedirector.core.model.RunningTimer
import de.oswaldpitscheider.hivedirector.core.model.ThemeMode
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotices
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncedFile
import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStation
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalTime
import java.util.UUID

/** Device-local settings. They are never part of the sync file (data model, "Device-Local Data"). */
interface SettingsRepository {
    /** Season default inspection intervals; [SeasonIntervals.DEFAULT] until changed (RM-03). */
    val seasonIntervals: Flow<SeasonIntervals>

    suspend fun setSeasonIntervals(value: SeasonIntervals)

    /** Time of day for due notifications; 08:00 until changed (RM-31). */
    val reminderTime: Flow<LocalTime>

    suspend fun setReminderTime(value: LocalTime)

    /** The grid of QR labels on an A4 page; [LabelPage.DEFAULT] until changed (QR-11). */
    val labelPage: Flow<LabelPage>

    suspend fun setLabelPage(value: LabelPage)

    /** QR-29: labels show the line with the app icon; on until switched off. */
    val labelAppLine: Flow<Boolean>

    suspend fun setLabelAppLine(on: Boolean)

    /** QR-30: labels show the hive type; off until switched on. */
    val labelTypeLine: Flow<Boolean>

    suspend fun setLabelTypeLine(on: Boolean)

    /** QR-49: whether new labels can be read with any camera or with HiveDirector only; any camera until changed. */
    val labelCodes: Flow<LabelCodes>

    suspend fun setLabelCodes(value: LabelCodes)

    /** BU-02, BU-17: whether this device shows the extended view; null until chosen or decided once (ADR 0083). */
    val extendedView: Flow<Boolean?>

    suspend fun setExtendedView(on: Boolean)

    /** BU-17: stores the first answer [on] only while no view is stored, so a choice made meanwhile is kept. */
    suspend fun initExtendedView(on: Boolean)

    /** Light, dark or like the system; like the system until chosen (LF-09). */
    val themeMode: Flow<ThemeMode>

    suspend fun setThemeMode(mode: ThemeMode)

    /** Android's dynamic colours instead of the honey colours; off until switched on (LF-01). */
    val wallpaperColours: Flow<Boolean>

    suspend fun setWallpaperColours(on: Boolean)

    /**
     * QR-55, QR-56: whether the beekeeper agreed to the data Google's scanning library sends; false until given.
     * Device state, so it is neither synced nor part of Android's backup (ADR 0066).
     */
    val scannerConsent: Flow<Boolean>

    suspend fun setScannerConsent(agreed: Boolean)

    /**
     * AT-07: whether the hint that attachments are lost with the phone without sync was shown. Device state, since it
     * concerns this phone.
     */
    val attachmentHintSeen: Flow<Boolean>

    suspend fun setAttachmentHintSeen()

    /** TT-03: the timer of the time tracking; null when none runs. Device state: it belongs to this phone. */
    val runningTimer: Flow<RunningTimer?>

    suspend fun setRunningTimer(timer: RunningTimer?)

    /** TT-08: whether the notice about the use of the hours was dismissed. Device state. */
    val timeNoticeSeen: Flow<Boolean>

    suspend fun setTimeNoticeSeen()

    /** Persisted SAF folder URI of the sync file; null until chosen. */
    val syncFolder: Flow<String?>

    suspend fun setSyncFolder(uri: String?)

    /**
     * BU-04: the connected person folders (SAF folder URI per person), besides the beekeeping folder. Device state, so
     * neither synced nor part of Android's backup.
     */
    val personFolders: Flow<Map<UUID, String>>

    suspend fun connectPersonFolder(person: UUID, uri: String)

    suspend fun disconnectPersonFolder(person: UUID)

    /** BU-10: the connected business folder (SAF folder URI); null until connected. Device state, like the person folders. */
    val businessFolder: Flow<String?>

    suspend fun connectBusinessFolder(uri: String)

    /** BU-14: forgets the folder and the date of its last sync. */
    suspend fun disconnectBusinessFolder()

    /** BU-15: end of the last successful sync of the business folder; null before the first one. */
    val lastBusinessSync: Flow<Instant?>

    suspend fun setLastBusinessSync(at: Instant)

    /** AT-13, ADR 0096: how far back a sync loads attachment files by itself; kept on this device only. */
    val attachmentLoadPeriod: Flow<de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentLoadPeriod>

    suspend fun setAttachmentLoadPeriod(period: de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentLoadPeriod)

    /** End of the last successful sync on this device, for the status display; null before the first one. */
    val lastSuccessfulSync: Flow<Instant?>

    suspend fun setLastSuccessfulSync(at: Instant)

    /** The notices of the last sync and whether the user has seen them (SY-20). */
    val syncNotices: Flow<SyncNotices>

    suspend fun setSyncNotices(value: SyncNotices)

    /** ADR 0039: the sync file after the last successful sync; null before it or after a failed one. Device state. */
    val lastSyncedFile: Flow<SyncedFile?>

    suspend fun setLastSyncedFile(value: SyncedFile?)

    /** WA-02: the person using this device ("This is me"); null until chosen. Device state, not in the backup. */
    val myPerson: Flow<UUID?>

    suspend fun setMyPerson(id: UUID?)

    /** WA-04: the due overview and the notification show only this device's person's tasks; off until switched on. */
    val onlyMine: Flow<Boolean>

    suspend fun setOnlyMine(on: Boolean)

    /** RM-44: the due overview and the notification list inspections; on until switched off on this device. */
    val inspectionReminders: Flow<Boolean>

    suspend fun setInspectionReminders(on: Boolean)

    /** RM-46: how many days ahead the due overview shows items on this device; null shows all. */
    val dueAheadDays: Flow<Int?>

    suspend fun setDueAheadDays(days: Int?)

    /** RM-46, WA-16: how many days of done tasks the due overview shows on this device; 14 until chosen. */
    val doneDays: Flow<Int>

    suspend fun setDoneDays(days: Int)

    /** LO-16: the name of the area of the bottom bar used last, opened at the next start; null until one was left. */
    val lastArea: Flow<String?>

    suspend fun setLastArea(name: String)

    /** CA-06: the switch of the area Due used last, the overview the first time. */
    val dueSwitch: Flow<DueSwitch>

    suspend fun setDueSwitch(value: DueSwitch)

    /** CA-07: the view of the calendar used last, the month the first time. */
    val calendarView: Flow<CalendarView>

    suspend fun setCalendarView(value: CalendarView)

    /** GD-08: the weather stations chosen on this device, up to 5, in the order of choosing. Not part of the sync. */
    val chosenWeatherStations: Flow<List<ChosenStation>>

    suspend fun setChosenWeatherStations(value: List<ChosenStation>)

    /** AM-11: the tile server for which the map note was shown; null until shown. Not part of the sync. */
    val mapNoteServer: Flow<String?>

    suspend fun setMapNoteServer(value: String)
}
