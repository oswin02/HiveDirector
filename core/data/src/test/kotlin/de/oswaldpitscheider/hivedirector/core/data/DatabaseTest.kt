package de.oswaldpitscheider.hivedirector.core.data

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import org.junit.After
import org.junit.Before
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** Base for Robolectric tests against an in-memory database with a fixed clock, ids and device. */
abstract class DatabaseTest {

    protected lateinit var db: HiveDirectorDatabase

    protected var now: Instant = Instant.parse("2026-06-15T08:00:00Z")
    protected val clock = Clock { now }
    private var nextId = 1L

    /** When set, the next new record gets this id, e.g. to force a failing insert. */
    protected var forcedNextId: UUID? = null
    protected val ids = IdGenerator { forcedNextId?.also { forcedNextId = null } ?: UUID(0L, nextId++) }
    protected val device: UUID = UUID.fromString("0b6e1f2a-5c1d-4d8e-9a77-2f3c4b5d6e7f")
    protected val devices = DeviceIdProvider { device }

    @Before
    fun openDatabase() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), HiveDirectorDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDatabase() = db.close()

    protected fun later(seconds: Long = 60) {
        now = now.plusSeconds(seconds)
    }

    // Rows of tables whose DAOs come later (#8, #9), written directly.

    protected fun insertColony(name: String = "Linde"): UUID =
        insert("colony") {
            put("name", name)
            put("status", "ACTIVE")
        }

    protected fun insertPlacement(colonyId: UUID, hiveId: UUID, from: LocalDate, to: LocalDate? = null, deleted: Boolean = false): UUID =
        insert("colony_placement") {
            put("colonyId", colonyId.toString())
            put("hiveId", hiveId.toString())
            put("fromDate", from.toString())
            put("toDate", to?.toString())
            if (deleted) put("deletedAt", now.toEpochMilli())
        }

    protected fun insertInspection(colonyId: UUID, hiveId: UUID?, date: LocalDate): UUID =
        insert("inspection") {
            put("colonyId", colonyId.toString())
            put("hiveId", hiveId?.toString())
            put("date", date.toString())
        }

    protected fun insertTreatment(colonyId: UUID, date: LocalDate): UUID =
        insert("treatment") {
            put("colonyId", colonyId.toString())
            put("date", date.toString())
            put("product", "Oxalsäure")
            put("withdrawalDays", 0)
        }

    protected fun insertReminder(colonyId: UUID?, dueDate: LocalDate): UUID =
        insert("reminder") {
            put("colonyId", colonyId?.toString())
            put("dueDate", dueDate.toString())
            put("title", "Honigraum aufsetzen")
        }

    protected fun insertHarvestEntry(batchId: UUID, colonyId: UUID?, grams: Int): UUID =
        insert("harvest_entry") {
            put("batchId", batchId.toString())
            put("colonyId", colonyId?.toString())
            put("amountGrams", grams)
        }

    /** One column of one row, read directly. */
    protected fun column(table: String, id: UUID, column: String): String? =
        db.openHelper.readableDatabase.query("SELECT $column FROM $table WHERE id = ?", arrayOf(id.toString())).use {
            check(it.moveToFirst()) { "No row $id in $table" }
            it.getString(0)
        }

    protected fun setSyncedVersion(table: String, id: UUID, version: Int) {
        db.openHelper.writableDatabase.execSQL("UPDATE $table SET syncedVersion = ? WHERE id = ?", arrayOf<Any>(version, id.toString()))
    }

    private fun insert(table: String, values: ContentValues.() -> Unit): UUID {
        val id = UUID.randomUUID()
        val row = ContentValues().apply {
            put("id", id.toString())
            put("version", 1)
            put("updatedAt", now.toEpochMilli())
            put("updatedBy", device.toString())
            values()
        }
        db.openHelper.writableDatabase.insert(table, SQLiteDatabase.CONFLICT_ABORT, row)
        return id
    }
}
