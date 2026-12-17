package de.oswaldpitscheider.hivedirector.core.data.settings

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import de.oswaldpitscheider.hivedirector.core.model.CalendarView
import de.oswaldpitscheider.hivedirector.core.model.DueSwitch
import de.oswaldpitscheider.hivedirector.core.model.LabelCodes
import de.oswaldpitscheider.hivedirector.core.model.ThemeMode
import de.oswaldpitscheider.hivedirector.core.model.calculation.LabelPage
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonIntervals
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeasonPeriod
import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStation
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotice
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncNotices
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncedFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.time.Instant
import java.time.LocalTime
import java.time.MonthDay

class DataStoreSettingsRepositoryTest {

    @TempDir
    lateinit var dir: File

    private fun TestScope.store() =
        PreferenceDataStoreFactory.create(scope = backgroundScope) { File(dir, "settings.preferences_pb") }

    private fun TestScope.device() =
        PreferenceDataStoreFactory.create(scope = backgroundScope) { File(dir, "device.preferences_pb") }

    @Test
    fun `CA-06 the switch of Due is the overview until the calendar is used, and an unreadable value falls back to it`() = runTest {
        val dataStore = store()
        val settings = DataStoreSettingsRepository(dataStore, device())

        assertEquals(DueSwitch.OVERVIEW, settings.dueSwitch.first())

        settings.setDueSwitch(DueSwitch.CALENDAR)
        assertEquals(DueSwitch.CALENDAR, settings.dueSwitch.first())

        dataStore.edit { it[stringPreferencesKey("dueSwitch")] = "WEEK" }
        assertEquals(DueSwitch.OVERVIEW, settings.dueSwitch.first())
    }

    @Test
    fun `CA-07 the calendar opens on the month until the agenda is used`() = runTest {
        val settings = DataStoreSettingsRepository(store(), device())

        assertEquals(CalendarView.MONTH, settings.calendarView.first())

        settings.setCalendarView(CalendarView.AGENDA)
        assertEquals(CalendarView.AGENDA, settings.calendarView.first())
    }

    @Test
    fun `LF-09 the theme mode is like the system until chosen, and an unreadable value falls back to it`() = runTest {
        val dataStore = store()
        val settings = DataStoreSettingsRepository(dataStore, device())

        assertEquals(ThemeMode.SYSTEM, settings.themeMode.first())

        settings.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, settings.themeMode.first())
        assertEquals("DARK", dataStore.data.first()[stringPreferencesKey("themeMode")])

        dataStore.edit { it[stringPreferencesKey("themeMode")] = "PURPLE" }
        assertEquals(ThemeMode.SYSTEM, settings.themeMode.first())
    }

    @Test
    fun `BU-17 the first answer is stored only while no view is chosen, a choice made meanwhile is kept`() = runTest {
        val settings = DataStoreSettingsRepository(store(), device())

        settings.setExtendedView(true)
        settings.initExtendedView(false)
        assertEquals(true, settings.extendedView.first())

        val fresh = DataStoreSettingsRepository(PreferenceDataStoreFactory.create(scope = backgroundScope) { File(dir, "other.preferences_pb") }, device())
        fresh.initExtendedView(false)
        assertEquals(false, fresh.extendedView.first())
    }

    @Test
    fun `LF-01 wallpaper colours are off until switched on, and kept in the settings store`() = runTest {
        val dataStore = store()
        val device = device()
        val settings = DataStoreSettingsRepository(dataStore, device)

        assertEquals(false, settings.wallpaperColours.first())

        settings.setWallpaperColours(true)

        assertEquals(true, settings.wallpaperColours.first())
        assertEquals(true, dataStore.data.first()[booleanPreferencesKey("wallpaperColours")])
        assertNull(device.data.first()[booleanPreferencesKey("wallpaperColours")])
    }

    @Test
    fun `RM-03 the season intervals are the default until changed, then the saved ones`() = runTest {
        val dataStore = store()
        val settings = DataStoreSettingsRepository(dataStore, device())
        val custom = SeasonIntervals(listOf(SeasonPeriod(MonthDay.of(3, 15), 10), SeasonPeriod(MonthDay.of(9, 1), 21)))

        assertEquals(SeasonIntervals.DEFAULT, settings.seasonIntervals.first())

        settings.setSeasonIntervals(custom)

        assertEquals(custom, settings.seasonIntervals.first())
        assertEquals("03-15:10,09-01:21", dataStore.data.first()[stringPreferencesKey("seasonIntervals")])
    }

    @Test
    fun `RM-41 a winter rest is stored as rest and read back`() = runTest {
        val dataStore = store()
        val settings = DataStoreSettingsRepository(dataStore, device())
        val withRest = SeasonIntervals(listOf(SeasonPeriod(MonthDay.of(3, 1), 10), SeasonPeriod(MonthDay.of(11, 15), null)))

        settings.setSeasonIntervals(withRest)

        assertEquals(withRest, settings.seasonIntervals.first())
        assertEquals("03-01:10,11-15:rest", dataStore.data.first()[stringPreferencesKey("seasonIntervals")])
    }

    @Test
    fun `RM-03 unreadable season intervals fall back to the default`() = runTest {
        val dataStore = store()
        val settings = DataStoreSettingsRepository(dataStore, device())

        for (broken in listOf("", "garbage", "04-01:0", "02-29:7", "13-01:7", "04-01:7,04-01:14", "11-01:rest")) {
            dataStore.edit { it[stringPreferencesKey("seasonIntervals")] = broken }
            assertEquals(SeasonIntervals.DEFAULT, settings.seasonIntervals.first(), broken)
        }
    }

    @Test
    fun `QR-11 the label page is the default until changed, then the saved one`() = runTest {
        val dataStore = store()
        val settings = DataStoreSettingsRepository(dataStore, device())
        val custom = LabelPage(labelWidthMm = 80, labelHeightMm = 80, marginMm = 15, gapMm = 8)

        assertEquals(LabelPage.DEFAULT, settings.labelPage.first())

        settings.setLabelPage(custom)

        assertEquals(custom, settings.labelPage.first())
        assertEquals("80,80,15,8", dataStore.data.first()[stringPreferencesKey("labelPage")])
    }

    @Test
    fun `QR-11 an unreadable label page falls back to the default`() = runTest {
        val dataStore = store()
        val settings = DataStoreSettingsRepository(dataStore, device())

        for (broken in listOf("", "garbage", "60,65,10", "3,4,60,65,10,0", "19,65,10,0", "200,200,10,0")) {
            dataStore.edit { it[stringPreferencesKey("labelPage")] = broken }
            assertEquals(LabelPage.DEFAULT, settings.labelPage.first(), broken)
        }
    }

    @Test
    fun `RM-31 the reminder time is 08 00 until changed`() = runTest {
        val dataStore = store()
        val settings = DataStoreSettingsRepository(dataStore, device())

        assertEquals(LocalTime.of(8, 0), settings.reminderTime.first())

        settings.setReminderTime(LocalTime.of(18, 30))

        assertEquals(LocalTime.of(18, 30), settings.reminderTime.first())

        dataStore.edit { it[stringPreferencesKey("reminderTime")] = "25:99" }

        assertEquals(LocalTime.of(8, 0), settings.reminderTime.first())
    }

    @Test
    fun `the sync folder is empty until chosen and can be cleared`() = runTest {
        val settings = DataStoreSettingsRepository(store(), device())

        assertNull(settings.syncFolder.first())

        settings.setSyncFolder("content://com.android.externalstorage.documents/tree/primary%3AHiveDirector")

        assertEquals("content://com.android.externalstorage.documents/tree/primary%3AHiveDirector", settings.syncFolder.first())

        settings.setSyncFolder(null)

        assertNull(settings.syncFolder.first())
    }

    @Test
    fun `the last successful sync is empty before the first one`() = runTest {
        val settings = DataStoreSettingsRepository(store(), device())
        val at = Instant.parse("2026-06-15T08:30:00.123Z")

        assertNull(settings.lastSuccessfulSync.first())

        settings.setLastSuccessfulSync(at)

        assertEquals(at, settings.lastSuccessfulSync.first())
    }

    @Test
    fun `SY-20 the notices of the last sync are kept until replaced`() = runTest {
        val settings = DataStoreSettingsRepository(store(), device())
        val notices = SyncNotices(listOf(SyncNotice.LongTimeNoSync), unread = true)

        assertEquals(SyncNotices.NONE, settings.syncNotices.first())

        settings.setSyncNotices(notices)

        assertEquals(notices, settings.syncNotices.first())
    }

    @Test
    fun `settings survive a restart of the store`() = runTest {
        val firstJob = Job()
        val first = CoroutineScope(firstJob + StandardTestDispatcher(testScheduler))
        val before = DataStoreSettingsRepository(PreferenceDataStoreFactory.create(scope = first) { File(dir, "settings.preferences_pb") }, device())
        before.setReminderTime(LocalTime.of(7, 15))
        firstJob.cancelAndJoin() // The file is released only when the first store has stopped.

        val after = DataStoreSettingsRepository(store(), device())

        assertEquals(LocalTime.of(7, 15), after.reminderTime.first())
    }

    @Test
    fun `QR-55 QR-56 the scanner consent starts as not given, is kept in the device state and can be withdrawn`() = runTest {
        val dataStore = store()
        val device = device()
        val settings = DataStoreSettingsRepository(dataStore, device)

        assertFalse(settings.scannerConsent.first())

        settings.setScannerConsent(true)

        assertTrue(settings.scannerConsent.first())
        assertEquals(true, device.data.first()[booleanPreferencesKey("scannerConsent")])
        assertNull(dataStore.data.first()[booleanPreferencesKey("scannerConsent")])
        settings.setScannerConsent(false)
        assertFalse(settings.scannerConsent.first())
    }

    @Test
    fun `AT-07 the hint about attachments without sync starts as not seen and is kept in the device state`() = runTest {
        val dataStore = store()
        val device = device()
        val settings = DataStoreSettingsRepository(dataStore, device)

        assertFalse(settings.attachmentHintSeen.first())

        settings.setAttachmentHintSeen()

        assertTrue(settings.attachmentHintSeen.first())
        assertEquals(true, device.data.first()[booleanPreferencesKey("attachmentHintSeen")])
        assertNull(dataStore.data.first()[booleanPreferencesKey("attachmentHintSeen")])
    }

    @Test
    fun `WA-02 this device's person is empty until chosen, kept in the device state and can be cleared`() = runTest {
        val dataStore = store()
        val device = device()
        val settings = DataStoreSettingsRepository(dataStore, device)
        val hans = java.util.UUID.fromString("00000000-0000-4000-8000-000000000011")

        assertNull(settings.myPerson.first())

        settings.setMyPerson(hans)

        assertEquals(hans, settings.myPerson.first())
        assertEquals(hans.toString(), device.data.first()[stringPreferencesKey("myPerson")])
        assertNull(dataStore.data.first()[stringPreferencesKey("myPerson")])
        settings.setMyPerson(null)
        assertNull(settings.myPerson.first())
    }

    @Test
    fun `ADR 0039 the last synced file is empty until set, kept in the device state and can be cleared`() = runTest {
        val dataStore = store()
        val device = device()
        val settings = DataStoreSettingsRepository(dataStore, device)
        val file = SyncedFile("3:abc", java.time.Instant.parse("2026-11-02T10:00:00Z"))

        assertNull(settings.lastSyncedFile.first())

        settings.setLastSyncedFile(file)

        assertEquals(file, DataStoreSettingsRepository(dataStore, device).lastSyncedFile.first())
        assertTrue(dataStore.data.first().asMap().isEmpty())
        settings.setLastSyncedFile(null)
        assertNull(settings.lastSyncedFile.first())
    }

    @Test
    fun `SY-39 the stamps of the year files are kept with the last synced file`() = runTest {
        val dataStore = store()
        val device = device()
        val file = SyncedFile("3:abc", java.time.Instant.parse("2026-11-02T10:00:00Z"), yearHashes = mapOf(2019 to "h"), yearStamps = mapOf(2019 to "120:1700000000000", 2020 to "a=b,c"))

        DataStoreSettingsRepository(dataStore, device).setLastSyncedFile(file)

        assertEquals(file, DataStoreSettingsRepository(dataStore, device).lastSyncedFile.first())
    }

    @Test
    fun `SY-26 the stamps of the merged conflict copies are kept with the last synced file`() = runTest {
        val dataStore = store()
        val device = device()
        val file = SyncedFile(
            "3:abc", java.time.Instant.parse("2026-11-02T10:00:00Z"), mapOf(2019 to "h"),
            mapOf("hivedirector-bees (1).json.gz" to "123:456", "hivedirector-bees (2).json.gz" to "7:8"),
        )

        DataStoreSettingsRepository(dataStore, device).setLastSyncedFile(file)

        assertEquals(file, DataStoreSettingsRepository(dataStore, device).lastSyncedFile.first())
    }

    @Test
    fun `WA-04 the due overview shows everything until limited to mine`() = runTest {
        val settings = DataStoreSettingsRepository(store(), device())

        assertEquals(false, settings.onlyMine.first())

        settings.setOnlyMine(true)

        assertEquals(true, settings.onlyMine.first())
    }

    @Test
    fun `RM-44 inspection reminders are on until they are switched off`() = runTest {
        val settings = DataStoreSettingsRepository(store(), device())

        assertEquals(true, settings.inspectionReminders.first())

        settings.setInspectionReminders(false)

        assertEquals(false, settings.inspectionReminders.first())
    }

    @Test
    fun `RM-46 the display period of the due overview is saved, all ahead and 14 days of done tasks until chosen`() = runTest {
        val settings = DataStoreSettingsRepository(store(), device())

        assertEquals(null, settings.dueAheadDays.first())
        assertEquals(14, settings.doneDays.first())

        settings.setDueAheadDays(30)
        settings.setDoneDays(90)

        assertEquals(30, settings.dueAheadDays.first())
        assertEquals(90, settings.doneDays.first())

        settings.setDueAheadDays(null)

        assertEquals(null, settings.dueAheadDays.first())
    }

    @Test
    fun `LO-16 the area used last is remembered, none until one was left`() = runTest {
        val settings = DataStoreSettingsRepository(store(), device())

        assertEquals(null, settings.lastArea.first())

        settings.setLastArea("DUE")

        assertEquals("DUE", settings.lastArea.first())
    }

    @Test
    fun `QR-29 QR-30 labels show the line with the app icon until switched off, and the type once switched on`() = runTest {
        val settings = DataStoreSettingsRepository(store(), device())

        assertEquals(true, settings.labelAppLine.first())
        assertEquals(false, settings.labelTypeLine.first())

        settings.setLabelAppLine(false)
        settings.setLabelTypeLine(true)

        assertEquals(false, settings.labelAppLine.first())
        assertEquals(true, settings.labelTypeLine.first())
    }

    @Test
    fun `QR-49 labels can be read with any camera until switched to the app only`() = runTest {
        val settings = DataStoreSettingsRepository(store(), device())

        assertEquals(LabelCodes.ANY_CAMERA, settings.labelCodes.first())

        settings.setLabelCodes(LabelCodes.APP_ONLY)

        assertEquals(LabelCodes.APP_ONLY, settings.labelCodes.first())
    }

    @Test
    fun `BU-04 the person folders are empty until connected, kept in the device state and can be disconnected one by one`() = runTest {
        val dataStore = store()
        val device = device()
        val settings = DataStoreSettingsRepository(dataStore, device)
        val hans = java.util.UUID.fromString("00000000-0000-4000-8000-000000000011")
        val anna = java.util.UUID.fromString("00000000-0000-4000-8000-000000000012")

        assertEquals(emptyMap<java.util.UUID, String>(), settings.personFolders.first())

        settings.connectPersonFolder(hans, "content://tree/hans%3A1")
        settings.connectPersonFolder(anna, "content://tree/anna")

        assertEquals(mapOf(hans to "content://tree/hans%3A1", anna to "content://tree/anna"), DataStoreSettingsRepository(dataStore, device).personFolders.first())
        assertTrue(dataStore.data.first().asMap().isEmpty())
        settings.disconnectPersonFolder(hans)
        assertEquals(mapOf(anna to "content://tree/anna"), settings.personFolders.first())
        settings.disconnectPersonFolder(anna)
        assertEquals(emptyMap<java.util.UUID, String>(), settings.personFolders.first())
    }

    @Test
    fun `BU-10 BU-15 the business folder and its last sync are empty until set, kept in the device state and cleared on disconnecting`() = runTest {
        val dataStore = store()
        val device = device()
        val settings = DataStoreSettingsRepository(dataStore, device)
        val at = Instant.parse("2026-08-01T08:00:00.123Z")

        assertEquals(null, settings.businessFolder.first())
        assertEquals(null, settings.lastBusinessSync.first())

        settings.connectBusinessFolder("content://tree/business")
        settings.setLastBusinessSync(at)

        val again = DataStoreSettingsRepository(dataStore, device)
        assertEquals("content://tree/business", again.businessFolder.first())
        assertEquals(at, again.lastBusinessSync.first())
        assertTrue(dataStore.data.first().asMap().isEmpty())
        settings.disconnectBusinessFolder()
        assertEquals(null, settings.businessFolder.first())
        assertEquals(null, settings.lastBusinessSync.first())
    }

    @Test
    fun `TT-03 the running timer is empty until started, kept in the device state and gone once stopped`() = runTest {
        val dataStore = store()
        val device = device()
        val settings = DataStoreSettingsRepository(dataStore, device)
        val apiary = java.util.UUID.fromString("00000000-0000-4000-8000-0000000000a1")
        val timer = de.oswaldpitscheider.hivedirector.core.model.RunningTimer(
            Instant.parse("2026-08-01T08:00:00.123Z"), de.oswaldpitscheider.hivedirector.core.model.ActivityType.HARVEST, apiary,
        )

        assertNull(settings.runningTimer.first())

        settings.setRunningTimer(timer)

        assertEquals(timer, DataStoreSettingsRepository(dataStore, device).runningTimer.first())
        assertTrue(dataStore.data.first().asMap().isEmpty())
        settings.setRunningTimer(timer.copy(apiaryId = null))
        assertNull(settings.runningTimer.first()?.apiaryId)
        settings.setRunningTimer(null)
        assertNull(settings.runningTimer.first())
    }

    @Test
    fun `TT-08 the notice about the use of the hours starts as not seen and is kept in the device state`() = runTest {
        val dataStore = store()
        val device = device()
        val settings = DataStoreSettingsRepository(dataStore, device)

        assertFalse(settings.timeNoticeSeen.first())

        settings.setTimeNoticeSeen()

        assertTrue(settings.timeNoticeSeen.first())
        assertEquals(true, device.data.first()[booleanPreferencesKey("timeNoticeSeen")])
        assertNull(dataStore.data.first()[booleanPreferencesKey("timeNoticeSeen")])
    }

    @Test
    fun `GD-08 the chosen weather stations start empty, keep their order and stop at five`() = runTest {
        val settings = DataStoreSettingsRepository(store(), device())

        assertEquals(emptyList<ChosenStation>(), settings.chosenWeatherStations.first())

        val six = (1..6).map { ChosenStation("S$it", "Station\t$it; with \"odd\" ,characters\n") }
        settings.setChosenWeatherStations(six)

        val read = settings.chosenWeatherStations.first()
        assertEquals(listOf("S1", "S2", "S3", "S4", "S5"), read.map { it.code })
        assertEquals("Station 1; with \"odd\" ,characters", read.first().name)
    }

    @Test
    fun `GD-08 the chosen weather stations are a setting of the device and an unreadable value gives none`() = runTest {
        val dataStore = store()
        val settings = DataStoreSettingsRepository(dataStore, device())
        settings.setChosenWeatherStations(listOf(ChosenStation("89190MS", "Bozen")))
        assertEquals(listOf(ChosenStation("89190MS", "Bozen")), settings.chosenWeatherStations.first())

        dataStore.edit { it[stringPreferencesKey("chosenWeatherStations")] = "\u0000\u0001 garbage" }
        assertEquals(emptyList<ChosenStation>(), settings.chosenWeatherStations.first())
    }

    @Test
    fun `AM-11 the tile server of the map note is empty until it was shown and then remembered`() = runTest {
        val settings = DataStoreSettingsRepository(store(), device())

        assertEquals(null, settings.mapNoteServer.first())
        settings.setMapNoteServer("tile.openstreetmap.org")
        assertEquals("tile.openstreetmap.org", settings.mapNoteServer.first())
    }
}
