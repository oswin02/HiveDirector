package de.oswaldpitscheider.hivedirector.core.data.sync

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.oswaldpitscheider.hivedirector.core.data.DatabaseTest
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.SyncedRecord
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncItem
import de.oswaldpitscheider.hivedirector.core.model.withMeta
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

// SY-04, SY-16: every table of records takes part in the sync, those of M26 included (#181).
@RunWith(AndroidJUnit4::class)
class SyncTablesTest : DatabaseTest() {

    private val store by lazy { RoomSyncStore(db) }

    private fun tables(): List<String> = db.openHelper.readableDatabase.query(
        "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT IN ('room_master_table', 'android_metadata', 'sqlite_sequence')",
    ).use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.getString(0)) } }

    /** A row with only its required columns, written directly, unsynced. */
    private fun insertRow(table: String) {
        val values = ContentValues()
        db.openHelper.readableDatabase.query("PRAGMA table_info($table)").use { cursor ->
            while (cursor.moveToNext()) {
                val name = cursor.getString(cursor.getColumnIndexOrThrow("name"))
                val type = cursor.getString(cursor.getColumnIndexOrThrow("type"))
                val required = cursor.getInt(cursor.getColumnIndexOrThrow("notnull")) == 1
                when {
                    name == "id" -> values.put(name, UUID.randomUUID().toString())
                    name == "version" -> values.put(name, 1)
                    required && type == "TEXT" -> values.put(name, "x")
                    required -> values.put(name, 0)
                }
            }
        }
        db.openHelper.writableDatabase.insert(table, SQLiteDatabase.CONFLICT_ABORT, values)
    }

    @Test
    fun `SY-04 SY-16 every table of records is in the version check and in the count of unsynced changes`() = runTest {
        val tables = tables()
        tables.forEach(::insertRow)

        assertEquals(tables.size, db.syncDao().versions().size)
        assertEquals(tables.size, store.observeUnsynced().first())
    }

    @Test
    fun `SY-16 HQ-12 a change from another device to quality records this device has is saved`() = runTest {
        val batchId = ids.newId()
        fun meta() = RecordMeta(ids.newId(), 1, now, device, null)
        val records: List<SyncedRecord> = listOf(
            HarvestAnalysis(meta(), batchId, LocalDate.of(2026, 9, 15), "Labor"),
            HarvestFilling(meta(), batchId, LocalDate.of(2026, 7, 20), 40, null, null, null, null),
            HarvestLiquefaction(meta(), batchId, LocalDate.of(2026, 8, 5), 38, null, null),
            HarvestCleaning(meta(), LocalDate.of(2026, 7, 12), setOf(CleaningItem.ROOM), emptySet(), "Spülmittel", null, null),
        )
        store.save(records.map { SyncItem.Live(it) }, LocalRecords.NONE, purgeBefore = now.minusSeconds(1))
        val read = store.read()

        val changed = records.map { it.withMeta(it.meta.copy(version = 2)) }
        store.save(changed.map { SyncItem.Live(it) }, read, purgeBefore = now.minusSeconds(1))

        assertEquals(changed.map { SyncItem.Live(it) }.toSet(), store.read().items.toSet())
    }
}
