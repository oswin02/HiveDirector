package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.data.sync.LocalRecords
import de.oswaldpitscheider.hivedirector.core.data.sync.RoomSyncStore
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.SyncedRecord
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate

/** The records of queen rearing as the screens read them; they arrive here through the sync store. */
@RunWith(AndroidJUnit4::class)
class RoomRearingRepositoryTest : DatabaseTest() {

    private val rearing by lazy { RoomRearingRepository(db) }
    private val stations by lazy { RoomMatingStationRepository(db) }

    private fun meta(deletedAt: Instant? = null) = RecordMeta(ids.newId(), 1, now, device, deletedAt)

    private suspend fun stored(vararg records: SyncedRecord) =
        RoomSyncStore(db).save(records.map { SyncItem.Live(it) }, LocalRecords.NONE, purgeBefore = Instant.EPOCH)

    @Test
    fun `RS-03 live series newest day of grafting first, a deleted one is gone`() = runTest {
        val older = RearingSeries(meta(), "2027-1", LocalDate.of(2027, 5, 20))
        val newer = RearingSeries(meta(), "2027-2", LocalDate.of(2027, 6, 10))
        val deleted = RearingSeries(meta(deletedAt = now), "2027-3", LocalDate.of(2027, 7, 1))
        stored(older, newer, deleted)

        assertEquals(listOf(newer, older), rearing.observeSeries().first())
        assertEquals(older, rearing.observeSeries(older.meta.id).first())
        assertNull(rearing.observeSeries(deleted.meta.id).first())
    }

    @Test
    fun `RS-08 RS-21 the mating nucs of a series are shown while the series is live, a deleted nuc is gone`() = runTest {
        val series = RearingSeries(meta(), "2027-1", LocalDate.of(2027, 5, 20))
        val gone = RearingSeries(meta(deletedAt = now), "2027-0", LocalDate.of(2027, 5, 1))
        val nuc = RearingCell(meta(), series.meta.id, label = "K-1")
        val deletedNuc = RearingCell(meta(deletedAt = now), series.meta.id, label = "K-2")
        val orphan = RearingCell(meta(), gone.meta.id, label = "K-3")
        stored(series, gone, nuc, deletedNuc, orphan)

        assertEquals(listOf(nuc), rearing.observeCells(series.meta.id).first())
        assertEquals(emptyList<RearingCell>(), rearing.observeCells(gone.meta.id).first())
        assertEquals(listOf(nuc), rearing.observeAllCells().first())
    }

    @Test
    fun `RS-04 the live tasks of a series by date`() = runTest {
        val series = RearingSeries(meta(), "2027-1", LocalDate.of(2027, 5, 20))
        val graft = Task(meta(), null, LocalDate.of(2027, 5, 20), "Umlarven", rearingSeriesId = series.meta.id, rearingStep = RearingStep.GRAFT)
        val prepare = Task(meta(), null, LocalDate.of(2027, 5, 19), "Anbrüter", rearingSeriesId = series.meta.id, rearingStep = RearingStep.STARTER_PREPARE)
        val other = Task(meta(), null, LocalDate.of(2027, 5, 18), "Mähen")
        val deleted = Task(meta(deletedAt = now), null, LocalDate.of(2027, 5, 21), "Zählen", rearingSeriesId = series.meta.id, rearingStep = RearingStep.ACCEPTANCE)
        stored(series, graft, prepare, other, deleted)

        assertEquals(listOf(prepare, graft), rearing.observeTasks(series.meta.id).first())
    }

    @Test
    fun `RS-23 live mating stations by name`() = runTest {
        val b = MatingStation(meta(), "Kaltenbrunn")
        val a = MatingStation(meta(), "Albions")
        val deleted = MatingStation(meta(deletedAt = now), "Alt")
        stored(b, a, deleted)

        assertEquals(listOf(a, b), stations.observeAll().first())
        assertEquals(b, stations.observe(b.meta.id).first())
        assertNull(stations.observe(deleted.meta.id).first())
    }
}
