package de.oswaldpitscheider.hivedirector.feature.time

import de.oswaldpitscheider.hivedirector.core.model.ActivityType
import de.oswaldpitscheider.hivedirector.core.model.PersonFilter
import de.oswaldpitscheider.hivedirector.core.model.RunningTimer
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.testing.FakeApiaryRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeColonyRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakePersonRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeSettingsRepository
import de.oswaldpitscheider.hivedirector.core.testing.FakeTimeEntryRepository
import de.oswaldpitscheider.hivedirector.core.testing.MainDispatcherExtension
import de.oswaldpitscheider.hivedirector.core.testing.TEST_CLOCK
import de.oswaldpitscheider.hivedirector.core.testing.TEST_ZONE
import de.oswaldpitscheider.hivedirector.core.testing.apiary
import de.oswaldpitscheider.hivedirector.core.testing.person
import de.oswaldpitscheider.hivedirector.core.testing.testMeta
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

// TT-03 to TT-05, TT-07, TT-08: the working time of a month or a year.
class TimeViewModelTest {

    @JvmField
    @RegisterExtension
    val main = MainDispatcherExtension()

    private val entries = FakeTimeEntryRepository()
    private val persons = FakePersonRepository()
    private val apiaries = FakeApiaryRepository().apply { apiaries.value = emptyList() }
    private val colonies = FakeColonyRepository()
    private val settings = FakeSettingsRepository()

    private class FakeExporter : TimeExporter {
        val exported = mutableListOf<Pair<List<TimeEntry>, String>>()
        var address: String? = "content://time/hours.csv"

        override suspend fun export(entries: List<TimeEntry>, name: String): String? {
            exported += entries to name
            return address
        }
    }

    private val exporter = FakeExporter()
    private val hans = person("Hans")
    private val anna = person("Anna")
    private val linde = apiary("Linde")
    private val viewModel by lazy { TimeViewModel(entries, persons, apiaries, colonies, settings, exporter, TEST_CLOCK, TEST_ZONE) }
    private val state get() = viewModel.state.value

    private fun entry(who: UUID, date: String, minutes: Int, activity: ActivityType = ActivityType.INSPECTION, apiary: UUID? = null) =
        TimeEntry(testMeta(), who, LocalDate.parse(date), minutes, activity, apiary)

    private fun setUp(me: UUID? = hans.meta.id) {
        persons.persons.value = listOf(hans, anna)
        apiaries.apiaries.value = listOf(linde)
        settings.myPerson.value = me
    }

    @Test
    fun `TT-04 the list opens on the current month with the entries of the device's person, newest first, and the sum`() {
        setUp()
        entries.entries.value = listOf(
            entry(hans.meta.id, "2026-10-02", 60),
            entry(hans.meta.id, "2026-10-20", 90, apiary = linde.meta.id),
            entry(hans.meta.id, "2026-09-30", 30),
            entry(anna.meta.id, "2026-10-21", 45),
        )

        assertEquals(YearMonth.of(2026, 10), state.month)
        assertEquals(listOf(LocalDate.parse("2026-10-20"), LocalDate.parse("2026-10-02")), state.rows.map { it.entry.date })
        assertEquals(listOf("Hans", "Hans"), state.rows.map { it.personName })
        assertEquals(listOf("Linde", null), state.rows.map { it.subject })
        assertEquals(150, state.totals.minutes)
    }

    @Test
    fun `TT-04 the month is changed back and forth, but not into the future`() {
        setUp()
        assertFalse(state.canGoNext)

        viewModel.previous()

        assertEquals(YearMonth.of(2026, 9), state.month)
        assertTrue(state.canGoNext)
        viewModel.next()
        assertEquals(YearMonth.of(2026, 10), state.month)
        assertFalse(state.canGoNext)
    }

    @Test
    fun `TT-04 the filter by person is offered only where entries of several persons are on the device`() {
        setUp()
        entries.entries.value = listOf(entry(hans.meta.id, "2026-10-02", 60))

        assertEquals(emptyList<Pair<UUID, String>>(), state.personOptions)

        entries.entries.value = entries.entries.value + entry(anna.meta.id, "2026-10-03", 30)

        assertEquals(listOf(anna.meta.id to "Anna", hans.meta.id to "Hans"), state.personOptions)
    }

    @Test
    fun `TT-04 the filter shows one person or all`() {
        setUp()
        entries.entries.value = listOf(entry(hans.meta.id, "2026-10-02", 60), entry(anna.meta.id, "2026-10-03", 30))

        viewModel.filter(PersonFilter.One(anna.meta.id))
        assertEquals(listOf("Anna"), state.rows.map { it.personName })

        viewModel.filter(PersonFilter.All)
        assertEquals(listOf("Anna", "Hans"), state.rows.map { it.personName })
        assertEquals(90, state.totals.minutes)
        assertEquals(setOf(hans.meta.id, anna.meta.id), state.totals.byPerson.keys)
    }

    @Test
    fun `TT-04 without This is me everything on the device is shown, but nothing can be added`() {
        setUp(me = null)
        entries.entries.value = listOf(entry(hans.meta.id, "2026-10-02", 60))

        assertTrue(state.thisIsMeMissing)
        assertFalse(state.canAdd)
        assertEquals(1, state.rows.size)

        settings.myPerson.value = hans.meta.id

        assertFalse(state.thisIsMeMissing)
        assertTrue(state.canAdd)
    }

    @Test
    fun `TT-05 the totals can be shown for the year`() {
        setUp()
        entries.entries.value = listOf(
            entry(hans.meta.id, "2026-10-02", 60, ActivityType.HARVEST),
            entry(hans.meta.id, "2026-03-02", 120, ActivityType.INSPECTION),
            entry(hans.meta.id, "2025-12-31", 500),
        )

        viewModel.showYear(true)

        assertEquals(2026, state.year)
        assertEquals(180, state.totals.minutes)
        assertEquals(mapOf(ActivityType.INSPECTION to 120, ActivityType.HARVEST to 60), state.totals.byActivity)
        viewModel.previous()
        assertEquals(2025, state.year)
        assertEquals(500, state.totals.minutes)
    }

    @Test
    fun `TT-03 a started timer is kept on the device and only one runs`() = runBlocking {
        setUp()

        viewModel.startTimer(ActivityType.TREATMENT, linde.meta.id)
        viewModel.startTimer(ActivityType.HARVEST, null)

        val timer = settings.runningTimer.value!!
        assertEquals(ActivityType.TREATMENT, timer.activity)
        assertEquals(linde.meta.id, timer.apiaryId)
        assertEquals(timer, state.timer)
    }

    @Test
    fun `TT-03 stopping the timer gives the elapsed minutes for the entry and clears the timer`() = runBlocking {
        setUp()
        settings.runningTimer.value = RunningTimer(TEST_CLOCK.now().minusSeconds(95 * 60L - 10), ActivityType.FEEDING, linde.meta.id)

        viewModel.stopTimer()

        assertEquals(TimerPrefill(95, ActivityType.FEEDING, linde.meta.id), state.stopped)
        assertNull(settings.runningTimer.value)
        viewModel.prefillHandled()
        assertNull(state.stopped)
    }

    @Test
    fun `TT-03 a timer older than 24 hours gives no minutes, the duration is asked for`() = runBlocking {
        setUp()
        settings.runningTimer.value = RunningTimer(TEST_CLOCK.now().minusSeconds(25 * 3600L), ActivityType.OTHER)

        viewModel.stopTimer()

        assertEquals(TimerPrefill(null, ActivityType.OTHER, null), state.stopped)
        assertNull(settings.runningTimer.value)
    }

    @Test
    fun `TT-07 the entries shown are exported for the month or the year, and the file is offered for sharing`() = runBlocking {
        setUp()
        entries.entries.value = listOf(entry(hans.meta.id, "2026-10-02", 60), entry(hans.meta.id, "2026-03-02", 120), entry(anna.meta.id, "2026-10-03", 30))

        viewModel.export()
        viewModel.showYear(true)
        viewModel.export()

        assertEquals(listOf(1, 2), exporter.exported.map { it.first.size })
        assertEquals(listOf("hours-2026-10", "hours-2026"), exporter.exported.map { it.second })
        assertEquals("content://time/hours.csv", state.shareAddress)
        viewModel.shared()
        assertNull(state.shareAddress)
    }

    @Test
    fun `TT-07 a CSV that could not be made says so`() = runBlocking {
        setUp()
        exporter.address = null

        viewModel.export()

        assertTrue(state.exportFailed)
        viewModel.shared()
        assertFalse(state.exportFailed)
    }

    @Test
    fun `TT-08 the notice about the use of the hours shows until it is dismissed, once for this device`() = runBlocking {
        setUp()
        assertTrue(state.noticeVisible)

        viewModel.dismissNotice()

        assertFalse(state.noticeVisible)
        assertTrue(settings.timeNoticeSeen.value)
    }

    @Suppress("unused")
    private val instant: Instant = TEST_CLOCK.now()
}
