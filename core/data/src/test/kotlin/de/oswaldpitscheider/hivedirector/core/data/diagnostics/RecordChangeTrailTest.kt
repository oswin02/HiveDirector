package de.oswaldpitscheider.hivedirector.core.data.diagnostics

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomFeedingRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.FeedingInput
import de.oswaldpitscheider.hivedirector.core.model.FeedKind
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomContactRepository
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomQueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenPlacing
import de.oswaldpitscheider.hivedirector.core.model.validation.QueenInput
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomInspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.data.repository.RoomColonyFormationRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyFormationInput
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyFormationRequest
import de.oswaldpitscheider.hivedirector.core.model.FormationKind
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ColonyInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ContactInput
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class RecordChangeTrailTest : DatabaseTest() {

    private val log = FakeErrorLog()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @After
    fun stop() = scope.cancel()

    private suspend fun awaitSteps(count: Int) = withTimeout(10_000) {
        while (log.steps.size < count) delay(10)
    }

    @Test
    fun `ER-08 a change of records leaves the kind of records in the trail, without their content`() = runBlocking {
        RecordChangeTrail(db, log).start(scope)
        delay(200)
        val colonies = RoomColonyRepository(db, clock, ids, devices) { ZoneOffset.UTC }
        val inspections = RoomInspectionRepository(db, clock, ids, devices) { ZoneOffset.UTC }

        val linde = (colonies.create(ColonyInput("Linde")) as WriteResult.Saved<Colony>).value
        awaitSteps(1)
        inspections.create(InspectionInput(colonyId = linde.meta.id, date = LocalDate.parse("2026-06-15"), notes = "Weiselzelle"))
        awaitSteps(2)

        assertEquals(listOf("Changed colony", "Changed inspection"), log.steps.toList())
        assertFalse(log.steps.any { it.contains("Linde") || it.contains("Weisel") })
    }

    @Test
    fun `AC-14 a change of a contact leaves its kind in the trail, without name, number or notes`() = runBlocking {
        RecordChangeTrail(db, log).start(scope)
        delay(200)
        val contacts = RoomContactRepository(db, clock, ids, devices)

        contacts.create(ContactInput("Anna Huber", "0471 123456", "Wiese hinter dem Hof"))
        awaitSteps(1)

        assertEquals(listOf("Changed contact"), log.steps.toList())
        assertFalse(log.steps.any { it.contains("Anna") || it.contains("0471") || it.contains("Wiese") })
    }

    @Test
    fun `QN-19 a change of a queen and her assignment leaves their kinds in the trail, without number, line or notes`() = runBlocking {
        val colonies = RoomColonyRepository(db, clock, ids, devices) { ZoneOffset.UTC }
        val linde = (colonies.create(ColonyInput("Linde")) as WriteResult.Saved<Colony>).value
        RecordChangeTrail(db, log).start(scope)
        delay(200)
        val queens = RoomQueenRepository(db, clock, ids, devices) { ZoneOffset.UTC }

        queens.create(QueenInput(studbookNumber = "BZ 7", year = 2025, line = "Troiseck", notes = "sanft"), QueenPlacing(linde.meta.id, LocalDate.parse("2026-06-15")))
        awaitSteps(1)

        // One transaction writes both tables, so they come as one step.
        assertEquals(listOf("Changed queen, queen_assignment"), log.steps.toList())
        assertFalse(log.steps.any { it.contains("BZ") || it.contains("Troiseck") || it.contains("sanft") || it.contains("Linde") })
    }

    @Test
    fun `CF-17 a formation leaves the kind of its records in the trail, without name, source or notes`() = runBlocking {
        val colonies = RoomColonyRepository(db, clock, ids, devices) { ZoneOffset.UTC }
        val mother = (colonies.create(ColonyInput("Mutter")) as WriteResult.Saved<Colony>).value
        RecordChangeTrail(db, log).start(scope)
        delay(200)
        val formations = RoomColonyFormationRepository(db, clock, ids, devices) { ZoneOffset.UTC }

        formations.form(
            ColonyFormationRequest(
                formation = ColonyFormationInput(FormationKind.BROOD_SPLIT, LocalDate.parse("2026-06-15"), mother.meta.id, broodFrames = 3, notes = "Brutableger vom Hang"),
                colonyName = "Ableger Hang",
            ),
        )
        awaitSteps(1)

        assertTrue(log.steps.any { it.contains("colony_formation") })
        assertFalse(log.steps.any { it.contains("Ableger") || it.contains("Hang") || it.contains("Mutter") })
    }

    @Test
    fun `FD-16 a feeding leaves its kind in the trail, without product, amount or notes`() = runBlocking {
        val colonies = RoomColonyRepository(db, clock, ids, devices) { ZoneOffset.UTC }
        val linde = (colonies.create(ColonyInput("Linde")) as WriteResult.Saved<Colony>).value
        RecordChangeTrail(db, log).start(scope)
        delay(200)
        val feedings = RoomFeedingRepository(db, clock, ids, devices) { ZoneOffset.UTC }

        feedings.create(FeedingInput(linde.meta.id, LocalDate.parse("2026-06-15"), FeedKind.SYRUP_3_2, null, "Apiinvert", 5_250, notes = "Herbst am Hang"))
        awaitSteps(1)

        assertEquals(listOf("Changed feeding"), log.steps.toList())
        assertFalse(log.steps.any { it.contains("Apiinvert") || it.contains("5") || it.contains("Hang") || it.contains("Linde") })
    }

    @Test
    fun `CA-18 an event leaves its kind in the trail, without title, notes, dates or time`() = runBlocking {
        RecordChangeTrail(db, log).start(scope)
        delay(200)
        val events = de.oswaldpitscheider.hivedirector.core.data.repository.RoomCalendarEventRepository(db, clock, ids, devices)

        events.create(
            de.oswaldpitscheider.hivedirector.core.model.validation.CalendarEventInput(
                "Vereinsabend", LocalDate.parse("2027-03-12"), startTime = java.time.LocalTime.of(20, 15), notes = "Gasthof Linde",
            ),
        )
        awaitSteps(1)

        assertEquals(listOf("Changed calendar_event"), log.steps.toList())
        assertFalse(log.steps.any { it.contains("Verein") || it.contains("2027") || it.contains("20") || it.contains("Gasthof") })
    }

    @Test
    fun `RS-22 series, mating nucs and stations leave only their kinds in the trail, without names, numbers, phone numbers or notes`() = runBlocking {
        RecordChangeTrail(db, log).start(scope)
        delay(200)
        val meta = { de.oswaldpitscheider.hivedirector.core.model.RecordMeta(ids.newId(), 1, now, device, null) }
        val station = de.oswaldpitscheider.hivedirector.core.model.MatingStation(
            meta(), "Kaltenbrunn", number = "B-07", droneColony = "BZ 3-2026", wardenName = "Max Muster", wardenPhone = "0471 999888", notes = "Anmeldung",
        )
        val series = de.oswaldpitscheider.hivedirector.core.model.RearingSeries(
            meta(), "Serie Lärche", LocalDate.parse("2027-05-20"), breederText = "Zucht Huber", matingStationId = station.meta.id, notes = "warm",
        )
        val cell = de.oswaldpitscheider.hivedirector.core.model.RearingCell(meta(), series.meta.id, label = "K-17")
        val store = de.oswaldpitscheider.hivedirector.core.data.sync.RoomSyncStore(db)

        store.save(
            listOf(station, series, cell).map { de.oswaldpitscheider.hivedirector.core.model.sync.SyncItem.Live(it) },
            de.oswaldpitscheider.hivedirector.core.data.sync.LocalRecords.NONE,
            purgeBefore = now.minusSeconds(1),
        )
        awaitSteps(1)

        assertEquals(listOf("Changed mating_station, rearing_cell, rearing_series"), log.steps.toList())
        val words = listOf("Kaltenbrunn", "B-07", "BZ", "Max", "0471", "Anmeldung", "Lärche", "Huber", "warm", "K-17", "2027")
        assertFalse(log.steps.any { step -> words.any { step.contains(it) } })
    }

    @Test
    fun `ST-13 MO-12 SA-14 every table of records is watched by the trail`() {
        val tables = db.openHelper.readableDatabase.query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT IN ('room_master_table', 'android_metadata', 'sqlite_sequence')",
        ).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.getString(0)) } }

        assertEquals(tables.toSet(), RecordChangeTrail.TABLES.toSet())
    }
}
