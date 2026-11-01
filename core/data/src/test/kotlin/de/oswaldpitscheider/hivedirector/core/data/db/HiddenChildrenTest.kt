package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

/**
 * SY-15: a live record whose parent is deleted can only arrive through sync.
 * It stays hidden in every query and does not bring the parent back.
 */
@RunWith(AndroidJUnit4::class)
class HiddenChildrenTest : DatabaseTest() {

    private val june1 = LocalDate.of(2026, 6, 1)

    /** A parent deleted on another device: only the parent is a tombstone, its children arrived live. */
    private fun deletedParent(table: String, extra: String): UUID {
        val id = UUID.randomUUID()
        db.openHelper.writableDatabase.execSQL(
            "INSERT INTO $table (id, version, updatedAt, updatedBy, deletedAt, $extra) VALUES (?, 2, 0, ?, 0, " +
                extra.split(", ").joinToString { "'x'" } + ")",
            arrayOf(id.toString(), device.toString()),
        )
        return id
    }

    private fun deletedColony() = deletedParent("colony", "name, status")

    private fun deletedBatch(): UUID {
        val id = deletedParent("harvest_batch", "code, date")
        return id
    }

    @Test
    fun `SY-15 placements of a deleted colony are hidden and do not occupy the hive`() = runTest {
        val colony = deletedColony()
        val hive = UUID.randomUUID()
        val placement = insertPlacement(colony, hive, june1)
        val dao = db.colonyPlacementDao()

        assertEquals(emptyList<Any>(), dao.observeAllLive().first())
        assertEquals(emptyList<Any>(), dao.observeLiveOpen().first())
        assertEquals(emptyList<Any>(), dao.observeLiveOfColony(colony).first())
        assertEquals(emptyList<Any>(), dao.observeLiveOfHive(hive).first())
        assertEquals(emptyList<Any>(), dao.findLiveOfHive(hive))
        assertEquals(emptyList<Any>(), dao.findOpenOfColony(colony))
        assertEquals(emptyList<Any>(), dao.findLiveOfColony(colony))
        assertFalse(db.hiveDao().hasOpenPlacement(hive))
        assertEquals("1", column("colony_placement", placement, "version"))
    }

    @Test
    fun `SY-15 inspections, treatments and reminders of a deleted colony are hidden`() = runTest {
        val colony = deletedColony()
        val inspection = insertInspection(colony, null, june1)
        val treatment = insertTreatment(colony, june1)
        val reminder = insertReminder(colony, june1)
        val general = insertReminder(null, june1)

        assertEquals(emptyList<Any>(), db.inspectionDao().observeAllLive().first())
        assertEquals(emptyList<Any>(), db.inspectionDao().observeLiveOfColony(colony).first())
        assertNull(db.inspectionDao().observeLive(inspection).first())
        assertNull(db.inspectionDao().findLive(inspection))
        assertEquals(emptyList<Any>(), db.treatmentDao().observeLive().first())
        assertEquals(emptyList<Any>(), db.treatmentDao().observeLiveOfColony(colony).first())
        assertNull(db.treatmentDao().observeLive(treatment).first())
        assertNull(db.treatmentDao().findLive(treatment))
        assertEquals(listOf(general), db.reminderDao().observeOpen().first().map { it.meta.id })
        assertNull(db.reminderDao().observeLive(reminder).first())
        assertNull(db.reminderDao().findLive(reminder))
    }

    @Test
    fun `SY-15 entries of a deleted batch are hidden, entries of a deleted colony stay (HV-09)`() = runTest {
        val batch = deletedBatch()
        val entry = insertHarvestEntry(batch, null, 1000)
        val dao = db.harvestEntryDao()

        assertEquals(emptyList<Any>(), dao.observeAllLive().first())
        assertEquals(emptyList<Any>(), dao.observeLiveOfBatch(batch).first())
        assertNull(dao.findLive(entry))
    }
}
