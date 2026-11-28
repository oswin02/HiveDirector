package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.CalendarView
import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStation
import de.oswaldpitscheider.hivedirector.core.model.DueSwitch
import de.oswaldpitscheider.hivedirector.core.model.LabelCodes
import de.oswaldpitscheider.hivedirector.core.model.RunningTimer
import de.oswaldpitscheider.hivedirector.core.model.ThemeMode
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotices
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncedFile
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant
import java.time.LocalTime
import java.util.UUID

/** In-memory device settings, starting with the defaults. */
class FakeSettingsRepository : SettingsRepository {
    override val seasonIntervals = MutableStateFlow(SeasonIntervals.DEFAULT)

    override suspend fun setSeasonIntervals(value: SeasonIntervals) {
        seasonIntervals.value = value
    }

    override val reminderTime = MutableStateFlow(LocalTime.of(8, 0))

    override suspend fun setReminderTime(value: LocalTime) {
        reminderTime.value = value
    }

    override val labelPage = MutableStateFlow(LabelPage.DEFAULT)

    override suspend fun setLabelPage(value: LabelPage) {
        labelPage.value = value
    }

    override val extendedView = MutableStateFlow<Boolean?>(null)

    override suspend fun setExtendedView(on: Boolean) {
        extendedView.value = on
    }

    override suspend fun initExtendedView(on: Boolean) {
        extendedView.compareAndSet(null, on)
    }

    override val themeMode = MutableStateFlow(ThemeMode.SYSTEM)

    override suspend fun setThemeMode(mode: ThemeMode) {
        themeMode.value = mode
    }

    override val wallpaperColours = MutableStateFlow(false)

    override suspend fun setWallpaperColours(on: Boolean) {
        wallpaperColours.value = on
    }

    override val syncFolder = MutableStateFlow<String?>(null)

    override suspend fun setSyncFolder(uri: String?) {
        syncFolder.value = uri
    }

    override val runningTimer = MutableStateFlow<RunningTimer?>(null)

    override suspend fun setRunningTimer(timer: RunningTimer?) {
        runningTimer.value = timer
    }

    override val timeNoticeSeen = MutableStateFlow(false)

    override suspend fun setTimeNoticeSeen() {
        timeNoticeSeen.value = true
    }

    override val personFolders = MutableStateFlow<Map<UUID, String>>(emptyMap())

    override suspend fun connectPersonFolder(person: UUID, uri: String) {
        personFolders.value = personFolders.value + (person to uri)
    }

    override suspend fun disconnectPersonFolder(person: UUID) {
        personFolders.value = personFolders.value - person
    }

    override val businessFolder = MutableStateFlow<String?>(null)

    override suspend fun connectBusinessFolder(uri: String) {
        businessFolder.value = uri
    }

    override suspend fun disconnectBusinessFolder() {
        businessFolder.value = null
        lastBusinessSync.value = null
    }

    override val attachmentLoadPeriod = MutableStateFlow(de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentLoadPeriod.DEFAULT)

    override suspend fun setAttachmentLoadPeriod(period: de.oswaldpitscheider.hivedirector.core.model.sync.AttachmentLoadPeriod) {
        attachmentLoadPeriod.value = period
    }

    override val lastBusinessSync = MutableStateFlow<Instant?>(null)

    override suspend fun setLastBusinessSync(at: Instant) {
        lastBusinessSync.value = at
    }

    override val lastSuccessfulSync = MutableStateFlow<Instant?>(null)

    override suspend fun setLastSuccessfulSync(at: Instant) {
        lastSuccessfulSync.value = at
    }

    override val syncNotices = MutableStateFlow(SyncNotices.NONE)

    override suspend fun setSyncNotices(value: SyncNotices) {
        syncNotices.value = value
    }

    override val lastSyncedFile = MutableStateFlow<SyncedFile?>(null)

    override suspend fun setLastSyncedFile(value: SyncedFile?) {
        lastSyncedFile.value = value
    }

    override val attachmentHintSeen = MutableStateFlow(false)

    override suspend fun setAttachmentHintSeen() {
        attachmentHintSeen.value = true
    }

    override val scannerConsent = MutableStateFlow(false)

    override suspend fun setScannerConsent(agreed: Boolean) {
        scannerConsent.value = agreed
    }

    override val myPerson = MutableStateFlow<UUID?>(null)

    override suspend fun setMyPerson(id: UUID?) {
        myPerson.value = id
    }

    override val labelAppLine = MutableStateFlow(true)

    override suspend fun setLabelAppLine(on: Boolean) {
        labelAppLine.value = on
    }

    override val labelTypeLine = MutableStateFlow(false)

    override suspend fun setLabelTypeLine(on: Boolean) {
        labelTypeLine.value = on
    }

    override val labelCodes = MutableStateFlow(LabelCodes.ANY_CAMERA)

    override suspend fun setLabelCodes(value: LabelCodes) {
        labelCodes.value = value
    }

    override val inspectionReminders = MutableStateFlow(true)

    override suspend fun setInspectionReminders(on: Boolean) {
        inspectionReminders.value = on
    }

    override val dueAheadDays = MutableStateFlow<Int?>(null)

    override suspend fun setDueAheadDays(days: Int?) {
        dueAheadDays.value = days
    }

    override val doneDays = MutableStateFlow(14)

    override suspend fun setDoneDays(days: Int) {
        doneDays.value = days
    }

    override val onlyMine = MutableStateFlow(false)

    override suspend fun setOnlyMine(on: Boolean) {
        onlyMine.value = on
    }

    override val lastArea = MutableStateFlow<String?>(null)

    override suspend fun setLastArea(name: String) {
        lastArea.value = name
    }

    override val dueSwitch = MutableStateFlow(DueSwitch.OVERVIEW)

    override suspend fun setDueSwitch(value: DueSwitch) {
        dueSwitch.value = value
    }

    override val calendarView = MutableStateFlow(CalendarView.MONTH)

    override suspend fun setCalendarView(value: CalendarView) {
        calendarView.value = value
    }

    override val chosenWeatherStations = MutableStateFlow<List<ChosenStation>>(emptyList())

    override suspend fun setChosenWeatherStations(value: List<ChosenStation>) {
        chosenWeatherStations.value = value.take(ChosenStation.MAX)
    }

    override val mapNoteServer = MutableStateFlow<String?>(null)

    override suspend fun setMapNoteServer(value: String) {
        mapNoteServer.value = value
    }
}
