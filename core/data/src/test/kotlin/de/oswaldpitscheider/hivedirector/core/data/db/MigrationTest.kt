package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveStays
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/**
 * Every schema change adds a migration to [HiveDirectorDatabase.MIGRATIONS] and a test here
 * that creates the old version from its exported schema and migrates it.
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), HiveDirectorDatabase::class.java)

    @Test
    fun `the exported schema of the current version matches the entities`() {
        helper.createDatabase(DB_NAME, HiveDirectorDatabase.VERSION).close()

        helper.runMigrationsAndValidate(DB_NAME, HiveDirectorDatabase.VERSION, true)
    }

    @Test
    fun `a database created from the oldest schema opens with all migrations`() {
        helper.createDatabase(DB_NAME, 1).close()

        val db = Room.databaseBuilder(ApplicationProvider.getApplicationContext(), HiveDirectorDatabase::class.java, DB_NAME)
            .addMigrations(*HiveDirectorDatabase.MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        val version = db.openHelper.readableDatabase.version
        db.close()

        assertEquals(HiveDirectorDatabase.VERSION, version)
    }

    @Test
    fun `LO-08 migration 1 to 2 keeps the colonies and allows a colony without a name`() {
        helper.createDatabase(DB_NAME, 1).apply {
            execSQL(
                "INSERT INTO colony (name, status, id, version, updatedAt, updatedBy, syncedVersion) " +
                    "VALUES ('Linde', 'ACTIVE', 'c1', 3, 1000, 'd1', 2)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 2, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT name, status, version, updatedAt, updatedBy, syncedVersion FROM colony WHERE id = 'c1'").use {
            it.moveToFirst()
            assertEquals(listOf("Linde", "ACTIVE", "3", "1000", "d1", "2"), (0 until it.columnCount).map(it::getString))
        }
        db.execSQL("INSERT INTO colony (name, status, id, version, updatedAt, updatedBy) VALUES (NULL, 'ACTIVE', 'c2', 1, 1000, 'd1')")
        db.close()
    }

    @Test
    fun `WA-01 WA-02 WA-03 migration 2 to 3 turns reminders into tasks and adds persons`() {
        helper.createDatabase(DB_NAME, 2).apply {
            execSQL(
                "INSERT INTO reminder (colonyId, dueDate, title, notes, doneAt, id, version, updatedAt, updatedBy, syncedVersion) " +
                    "VALUES (NULL, '2026-11-10', 'Gläser', NULL, NULL, 'r1', 2, 1000, 'd1', 2)",
            )
            execSQL(
                "INSERT INTO treatment (colonyId, date, product, withdrawalDays, id, version, updatedAt, updatedBy) " +
                    "VALUES ('c1', '2026-11-01', 'Oxalsäure', 0, 't1', 1, 1000, 'd1')",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 3, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT title, dueDate, version, syncedVersion, apiaryId, personId FROM task WHERE id = 'r1'").use {
            it.moveToFirst()
            assertEquals(listOf("Gläser", "2026-11-10", "2", "2", null, null), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT personId FROM treatment WHERE id = 't1'").use {
            it.moveToFirst()
            assertEquals(null, it.getString(0))
        }
        db.execSQL("INSERT INTO person (name, active, id, version, updatedAt, updatedBy) VALUES ('Hans', 1, 'p1', 1, 1000, 'd1')")
        db.close()
    }

    @Test
    fun `WA-11 migration 3 to 4 turns the apiary of each live hive into an open stay`() {
        val hiveId = "00000000-0000-4000-8000-000000000002"
        helper.createDatabase(DB_NAME, 3).apply {
            // 1 760 000 000 000 ms is 2025-10-09 in UTC.
            execSQL(
                "INSERT INTO hive (number, name, apiaryId, status, id, version, updatedAt, updatedBy, syncedVersion) " +
                    "VALUES ('V-1', NULL, 'a1', 'ACTIVE', '$hiveId', 3, 1760000000000, 'd1', 3)",
            )
            execSQL(
                "INSERT INTO hive (number, apiaryId, status, id, version, updatedAt, updatedBy, deletedAt) " +
                    "VALUES ('V-2', 'a1', 'ACTIVE', 'h2', 2, 1000, 'd1', 1000)",
            )
            execSQL("INSERT INTO hive (number, status, id, version, updatedAt, updatedBy) VALUES ('V-3', 'ACTIVE', 'h3', 1, 1000, 'd1')")
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 4, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT id, hiveId, apiaryId, fromDate, toDate, version, updatedBy, syncedVersion FROM hive_stay").use {
            assertEquals(1, it.count)
            it.moveToFirst()
            val expectedId = HiveStays.convertedStayId(java.util.UUID.fromString(hiveId)).toString()
            assertEquals(listOf(expectedId, hiveId, "a1", "2025-10-09", null, "1", "d1", null), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT number, version, syncedVersion FROM hive WHERE id = '$hiveId'").use {
            it.moveToFirst()
            assertEquals(listOf("V-1", "3", "3"), (0 until it.columnCount).map(it::getString))
        }
        db.close()
    }

    @Test
    fun `HT-01 migration 4 to 5 keeps the hives without a type and adds the own hive types`() {
        helper.createDatabase(DB_NAME, 4).apply {
            execSQL("INSERT INTO hive (number, status, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('V-1', 'ACTIVE', 'h1', 2, 1000, 'd1', 2)")
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 5, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT number, type, ownTypeId, version, syncedVersion FROM hive WHERE id = 'h1'").use {
            it.moveToFirst()
            assertEquals(listOf("V-1", null, null, "2", "2"), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT COUNT(*) FROM own_hive_type").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
        db.close()
    }

    @Test
    fun `TP-01 migration 5 to 6 keeps the records and adds the templates`() {
        helper.createDatabase(DB_NAME, 5).apply {
            execSQL("INSERT INTO hive (number, status, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('V-1', 'ACTIVE', 'h1', 2, 1000, 'd1', 2)")
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 6, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT number, version, syncedVersion FROM hive WHERE id = 'h1'").use {
            it.moveToFirst()
            assertEquals(listOf("V-1", "2", "2"), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT COUNT(*) FROM template").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
        db.close()
    }

    @Test
    fun `HT-11 migration 6 to 7 keeps the own types with removal allowed and adds the settings of the predefined types`() {
        helper.createDatabase(DB_NAME, 6).apply {
            execSQL("INSERT INTO harvest_batch (code, date, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('2026-07-A', '2026-07-01', 'b1', 2, 1000, 'd1', 2)")
            execSQL("INSERT INTO own_hive_type (name, colour, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('Warré', 'OLIVE', 't1', 3, 1000, 'd1', 3)")
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 7, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT name, removalAllowed, combWeightGrams, version, syncedVersion FROM own_hive_type WHERE id = 't1'").use {
            it.moveToFirst()
            assertEquals(listOf("Warré", "1", null, "3", "3"), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT code, containerId, emptiedOn, version FROM harvest_batch WHERE id = 'b1'").use {
            it.moveToFirst()
            assertEquals(listOf("2026-07-A", null, null, "2"), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT COUNT(*) FROM hive_type_setting").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM harvest_removal").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM harvest_extraction").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM harvest_container").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
        db.close()
    }

    private companion object {
        const val DB_NAME = "migration-test"
    }

    @Test
    fun `HT-13 HT-14 HV-28 migration 7 to 8 gives the own types a prefix from their name and adds the container types`() {
        helper.createDatabase(DB_NAME, 7).apply {
            execSQL("INSERT INTO own_hive_type (name, colour, removalAllowed, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('Warré', 'OLIVE', 1, 't1', 3, 1000, 'd1', 3)")
            execSQL("INSERT INTO hive_type_setting (code, name, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('DADANT', 'Dadant 12', 's1', 2, 1000, 'd1', 2)")
            execSQL("INSERT INTO harvest_container (name, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('Eimer 1', 'c1', 1, 1000, 'd1', 1)")
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 8, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT name, prefix, labelWidthMm, labelHeightMm, version, syncedVersion FROM own_hive_type WHERE id = 't1'").use {
            it.moveToFirst()
            assertEquals(listOf("Warré", "WA-", null, null, "3", "3"), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT code, prefix, labelWidthMm, labelHeightMm, version FROM hive_type_setting WHERE id = 's1'").use {
            it.moveToFirst()
            assertEquals(listOf("DADANT", null, null, null, "2"), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT name, typeId, version FROM harvest_container WHERE id = 'c1'").use {
            it.moveToFirst()
            assertEquals(listOf("Eimer 1", null, "1"), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT COUNT(*) FROM container_type").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
        db.close()
    }

    @Test
    fun `HV-30 migration 8 to 9 keeps the tasks without a container`() {
        helper.createDatabase(DB_NAME, 8).apply {
            execSQL("INSERT INTO task (dueDate, title, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('2026-11-10', 'Rühren', 't1', 2, 1000, 'd1', 2)")
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 9, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT title, containerId, version, syncedVersion FROM task WHERE id = 't1'").use {
            it.moveToFirst()
            assertEquals(listOf("Rühren", null, "2", "2"), (0 until it.columnCount).map(it::getString))
        }
        db.close()
    }

    @Test
    fun `TR-03 AT-12 migration 9 to 10 keeps the treatments without a purchase and adds the attachments and the purchases empty`() {
        helper.createDatabase(DB_NAME, 9).apply {
            execSQL("INSERT INTO treatment (colonyId, date, product, withdrawalDays, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('c1', '2026-07-20', 'Oxalsäure', 0, 'r1', 3, 1000, 'd1', 3)")
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 10, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT product, purchaseId, version, syncedVersion FROM treatment WHERE id = 'r1'").use {
            it.moveToFirst()
            assertEquals(listOf("Oxalsäure", null, "3", "3"), (0 until it.columnCount).map(it::getString))
        }
        listOf("attachment", "medicine_purchase").forEach { table ->
            db.query("SELECT COUNT(*) FROM $table").use {
                it.moveToFirst()
                assertEquals(0, it.getInt(0))
            }
        }
        db.close()
    }

    @Test
    fun `BU-04 BU-09 migration 10 to 11 keeps the treatments and adds the vehicles, time entries and trips empty`() {
        helper.createDatabase(DB_NAME, 10).apply {
            execSQL("INSERT INTO treatment (colonyId, date, product, withdrawalDays, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('c1', '2026-07-20', 'Oxalsäure', 0, 'r1', 3, 1000, 'd1', 3)")
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 11, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT product, version FROM treatment WHERE id = 'r1'").use {
            it.moveToFirst()
            assertEquals(listOf("Oxalsäure", "3"), (0 until it.columnCount).map(it::getString))
        }
        listOf("vehicle", "time_entry", "trip").forEach { table ->
            db.query("SELECT COUNT(*) FROM $table").use {
                it.moveToFirst()
                assertEquals(0, it.getInt(0))
            }
        }
        db.close()
    }

    @Test
    fun `HQ-12 migration 11 to 12 keeps batches, extractions and attachments and adds the quality fields, the analyses, the fillings, the re-liquefyings and the cleanings empty`() {
        helper.createDatabase(DB_NAME, 11).apply {
            execSQL("INSERT INTO harvest_batch (code, date, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('2026-07-A', '2026-07-01', 'b1', 2, 1000, 'd1', 2)")
            execSQL("INSERT INTO harvest_extraction (batchId, date, amountGrams, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('b1', '2026-07-12', 38500, 'e1', 1, 1000, 'd1', 1)")
            execSQL("INSERT INTO attachment (purchaseId, kind, hash, mimeType, sizeBytes, position, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('p1', 'RECEIPT', 'h', 'application/pdf', 5, 0, 'a1', 1, 1000, 'd1', 1)")
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 12, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT code, qualityClass, qualityMark, version, syncedVersion FROM harvest_batch WHERE id = 'b1'").use {
            it.moveToFirst()
            assertEquals(listOf("2026-07-A", null, "0", "2", "2"), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT amountGrams, waterMilli FROM harvest_extraction WHERE id = 'e1'").use {
            it.moveToFirst()
            assertEquals(listOf("38500", null), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT kind, analysisId FROM attachment WHERE id = 'a1'").use {
            it.moveToFirst()
            assertEquals(listOf("RECEIPT", null), (0 until it.columnCount).map(it::getString))
        }
        listOf("harvest_analysis", "harvest_filling", "harvest_liquefaction", "harvest_cleaning").forEach { table ->
            db.query("SELECT COUNT(*) FROM $table").use {
                it.moveToFirst()
                assertEquals(0, it.getInt(0))
            }
        }
        db.close()
    }

    @Test
    fun `AC-13 migration 12 to 13 keeps the apiaries without a contact and adds the contacts empty`() {
        helper.createDatabase(DB_NAME, 12).apply {
            execSQL("INSERT INTO apiary (name, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('Linde', 'a1', 2, 1000, 'd1', 2)")
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 13, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT name, contactId, version, syncedVersion FROM apiary WHERE id = 'a1'").use {
            it.moveToFirst()
            assertEquals(listOf("Linde", null, "2", "2"), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT COUNT(*) FROM contact").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
        db.close()
    }

    @Test
    fun `ST-13 MO-11 SA-14 migration 13 to 14 keeps fillings and attachments without items and bookings and adds the new tables empty`() {
        helper.createDatabase(DB_NAME, 13).apply {
            execSQL("INSERT INTO harvest_filling (batchId, date, jars, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('b1', '2026-07-20', 40, 'f1', 2, 1000, 'd1', 2)")
            execSQL(
                "INSERT INTO attachment (kind, hash, mimeType, sizeBytes, position, id, version, updatedAt, updatedBy, syncedVersion) " +
                    "VALUES ('PHOTO', 'h', 'image/jpeg', 10, 0, 'p1', 1, 1000, 'd1', 1)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 14, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT jars, jarItemId, lidItemId, labelItemId, version, syncedVersion FROM harvest_filling WHERE id = 'f1'").use {
            it.moveToFirst()
            assertEquals(listOf("40", null, null, null, "2", "2"), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT bookingId FROM attachment WHERE id = 'p1'").use {
            it.moveToFirst()
            assertEquals(null, it.getString(0))
        }
        listOf("stock_item", "stock_booking", "booking", "booking_subcategory", "product", "customer", "sale", "sale_line", "honey_correction").forEach { table ->
            db.query("SELECT COUNT(*) FROM $table").use {
                it.moveToFirst()
                assertEquals(table, 0, it.getInt(0))
            }
        }
        db.close()
    }

    @Test
    fun `QN-15 migration 14 to 15 turns the queen fields of each live colony into a queen with an assignment`() {
        val device = "0b6e1f2a-5c1d-4d8e-9a77-2f3c4b5d6e7f"
        val c1 = "00000000-0000-4000-8000-0000000000c1"
        val c2 = "00000000-0000-4000-8000-0000000000c2"
        helper.createDatabase(DB_NAME, 14).apply {
            // 1 760 000 000 000 ms is 2025-10-09 in UTC.
            fun colony(id: String, year: String, marked: String, notes: String, deletedAt: String = "NULL") = execSQL(
                "INSERT INTO colony (name, queenYear, queenMarked, queenNotes, status, id, version, updatedAt, updatedBy, deletedAt, syncedVersion) " +
                    "VALUES ('Linde', $year, $marked, $notes, 'ACTIVE', '$id', 4, 1760000000000, '$device', $deletedAt, 4)",
            )
            colony(c1, "2024", "1", "'Calm'")
            colony(c2, "NULL", "NULL", "'Carnica'")
            colony("00000000-0000-4000-8000-0000000000c3", "NULL", "NULL", "NULL")
            colony("00000000-0000-4000-8000-0000000000c4", "2023", "0", "NULL", deletedAt = "1760000000000")
            execSQL("INSERT INTO colony_placement (colonyId, hiveId, fromDate, toDate, id, version, updatedAt, updatedBy) VALUES ('$c1', 'h1', '2025-04-20', NULL, 'p1', 1, 1000, 'd1')")
            execSQL("INSERT INTO colony_placement (colonyId, hiveId, fromDate, toDate, id, version, updatedAt, updatedBy) VALUES ('$c1', 'h2', '2025-06-01', NULL, 'p2', 1, 1000, 'd1')")
            execSQL("INSERT INTO colony_placement (colonyId, hiveId, fromDate, toDate, id, version, updatedAt, updatedBy, deletedAt) VALUES ('$c1', 'h3', '2024-03-01', NULL, 'p3', 1, 1000, 'd1', 1000)")
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 15, true, *HiveDirectorDatabase.MIGRATIONS)

        fun queenId(colony: String) = Queens.takenOverQueenId(UUID.fromString(colony)).toString()
        db.query("SELECT id, year, marked, notes, status, version, updatedAt, updatedBy, deletedAt, syncedVersion FROM queen ORDER BY notes").use {
            assertEquals(2, it.count)
            it.moveToFirst()
            assertEquals(listOf(queenId(c1), "2024", "1", "Calm", "ACTIVE", "1", "1760000000000", device, null, null), (0 until it.columnCount).map(it::getString))
            it.moveToNext()
            assertEquals(listOf(queenId(c2), null, null, "Carnica", "ACTIVE", "1", "1760000000000", device, null, null), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT id, colonyId, queenId, fromDate, toDate, version, syncedVersion FROM queen_assignment ORDER BY fromDate").use {
            assertEquals(2, it.count)
            it.moveToFirst()
            assertEquals(
                listOf(Queens.takenOverAssignmentId(UUID.fromString(c1)).toString(), c1, queenId(c1), "2025-04-20", null, "1", null),
                (0 until it.columnCount).map(it::getString),
            )
            it.moveToNext()
            assertEquals(listOf(c2, queenId(c2), "2025-10-09"), (1..3).map(it::getString))
        }
        db.query("SELECT name, version, syncedVersion FROM colony WHERE id = '$c1'").use {
            it.moveToFirst()
            assertEquals(listOf("Linde", "4", "4"), (0 until it.columnCount).map(it::getString))
        }
        db.close()
    }

    @Test
    fun `BT-09 BT-10 BT-12 migration 15 to 16 adds the empty test tables and the exclusion of the colony, and keeps the colonies`() {
        helper.createDatabase(DB_NAME, 15).apply {
            execSQL(
                "INSERT INTO colony (name, status, id, version, updatedAt, updatedBy, syncedVersion) " +
                    "VALUES ('Linde', 'ACTIVE', 'c1', 4, 1760000000000, 'd1', 4)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 16, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT name, breedingExclusion, version, syncedVersion FROM colony").use {
            it.moveToFirst()
            assertEquals(listOf("Linde", null, "4", "4"), (0 until it.columnCount).map(it::getString))
        }
        listOf("needle_test", "sugar_test").forEach { table -> db.query("SELECT COUNT(*) FROM $table").use { it.moveToFirst(); assertEquals(0, it.getInt(0)) } }
        db.close()
    }

    @Test
    fun `BT-01 BT-03 migration 16 to 17 adds the empty trait columns to inspections and templates and keeps their rows`() {
        helper.createDatabase(DB_NAME, 16).apply {
            execSQL(
                "INSERT INTO inspection (colonyId, date, strength, id, version, updatedAt, updatedBy, syncedVersion) " +
                    "VALUES ('c1', '2026-06-01', 4, 'i1', 3, 1760000000000, 'd1', 3)",
            )
            execSQL(
                "INSERT INTO template (kind, name, position, quickAction, queenSeen, id, version, updatedAt, updatedBy) " +
                    "VALUES ('INSPECTION', 'Kurz', 0, 0, 1, 't1', 1, 1760000000000, 'd1')",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 17, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT strength, gentleness, calmness, swarmTendency, version, syncedVersion FROM inspection").use {
            it.moveToFirst()
            assertEquals(listOf("4", null, null, null, "3", "3"), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT name, gentleness, calmness, swarmTendency FROM template").use {
            it.moveToFirst()
            assertEquals(listOf("Kurz", null, null, null), (0 until it.columnCount).map(it::getString))
        }
        db.close()
    }

    @Test
    fun `BT-06 migration 17 to 18 adds the empty assessment table and keeps the colonies`() {
        helper.createDatabase(DB_NAME, 17).apply {
            execSQL("INSERT INTO colony (name, status, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('Linde', 'ACTIVE', 'c1', 4, 1760000000000, 'd1', 4)")
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 18, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT COUNT(*) FROM breeding_assessment").use { it.moveToFirst(); assertEquals(0, it.getInt(0)) }
        db.query("SELECT name, version FROM colony").use { it.moveToFirst(); assertEquals(listOf("Linde", "4"), (0 until it.columnCount).map(it::getString)) }
        db.close()
    }

    @Test
    fun `KO-01 migration 18 to 19 adds the empty result table and keeps the queens`() {
        helper.createDatabase(DB_NAME, 18).apply {
            execSQL("INSERT INTO queen (status, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('ACTIVE', 'q1', 2, 1760000000000, 'd1', 2)")
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 19, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT COUNT(*) FROM koerung_result").use { it.moveToFirst(); assertEquals(0, it.getInt(0)) }
        db.query("SELECT id, version FROM queen").use { it.moveToFirst(); assertEquals(listOf("q1", "2"), (0 until it.columnCount).map(it::getString)) }
        db.close()
    }

    @Test
    fun `KO-05 migration 19 to 20 adds the empty owner column to the attachments and keeps them`() {
        helper.createDatabase(DB_NAME, 19).apply {
            execSQL(
                "INSERT INTO attachment (inspectionId, kind, hash, mimeType, sizeBytes, position, id, version, updatedAt, updatedBy, syncedVersion) " +
                    "VALUES ('i1', 'PHOTO', '" + "a".repeat(64) + "', 'image/jpeg', 100, 0, 'a1', 2, 1760000000000, 'd1', 2)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 20, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT id, koerungId, inspectionId FROM attachment").use { it.moveToFirst(); assertEquals(listOf("a1", null, "i1"), (0 until it.columnCount).map(it::getString)) }
        db.close()
    }

    @Test
    fun `CF-09 migration 20 to 21 adds the empty formation table and keeps the colonies`() {
        helper.createDatabase(DB_NAME, 20).apply {
            execSQL("INSERT INTO colony (name, status, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('Linde', 'ACTIVE', 'c1', 4, 1760000000000, 'd1', 4)")
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 21, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT COUNT(*) FROM colony_formation").use { it.moveToFirst(); assertEquals(0, it.getInt(0)) }
        db.query("SELECT name, version FROM colony").use { it.moveToFirst(); assertEquals(listOf("Linde", "4"), (0 until it.columnCount).map(it::getString)) }
        db.close()
    }

    @Test
    fun `migration 21 to 22 adds the empty comb columns to inspections and templates and keeps their rows`() {
        helper.createDatabase(DB_NAME, 21).apply {
            execSQL(
                "INSERT INTO inspection (colonyId, date, strength, id, version, updatedAt, updatedBy, syncedVersion) " +
                    "VALUES ('c1', '2026-06-01', 4, 'i1', 3, 1760000000000, 'd1', 3)",
            )
            execSQL(
                "INSERT INTO template (kind, name, position, quickAction, queenSeen, id, version, updatedAt, updatedBy) " +
                    "VALUES ('INSPECTION', 'Kurz', 0, 0, 1, 't1', 1, 1760000000000, 'd1')",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 22, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT strength, combsChange, foundationChange, broodCombsChange, foodCombsChange, version, syncedVersion FROM inspection").use {
            it.moveToFirst()
            assertEquals(listOf("4", null, null, null, null, "3", "3"), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT name, combsChange, foundationChange, broodCombsChange, foodCombsChange FROM template").use {
            it.moveToFirst()
            assertEquals(listOf("Kurz", null, null, null, null), (0 until it.columnCount).map(it::getString))
        }
        db.close()
    }

    @Test
    fun `CB-08 migration 22 to 23 turns the combs of live inspections into records of their own and drops the comb columns`() {
        helper.createDatabase(DB_NAME, 22).apply {
            execSQL(
                "INSERT INTO inspection (colonyId, hiveId, date, strength, personId, foundationChange, broodCombsChange, id, version, updatedAt, updatedBy, syncedVersion) " +
                    "VALUES ('c1', 'h1', '2026-06-01', 4, 'p1', 2, -1, '6f1c2a52-8f0e-4d55-9a65-0e2f6b3c1d11', 3, 1760000000000, 'd1', 3)",
            )
            execSQL("INSERT INTO inspection (colonyId, date, queenSeen, id, version, updatedAt, updatedBy) VALUES ('c1', '2026-06-02', 1, 'i2', 1, 1760000000000, 'd1')")
            execSQL(
                "INSERT INTO inspection (colonyId, date, combsChange, id, version, updatedAt, updatedBy, deletedAt) " +
                    "VALUES ('c1', '2026-06-03', 1, 'i3', 2, 1760000000000, 'd1', 1760000000000)",
            )
            execSQL(
                "INSERT INTO template (kind, name, position, quickAction, queenSeen, foundationChange, id, version, updatedAt, updatedBy) " +
                    "VALUES ('INSPECTION', 'Kurz', 0, 0, 1, 1, 't1', 1, 1760000000000, 'd1')",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 23, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query(
            "SELECT id, version, updatedAt, updatedBy, deletedAt, syncedVersion, colonyId, hiveId, date, combsChange, foundationChange, broodCombsChange, " +
                "foodCombsChange, droneFramesChange, honeySupersChange, droneBroodCut, personId, notes FROM comb_change",
        ).use {
            assertEquals(1, it.count)
            it.moveToFirst()
            assertEquals(
                listOf(
                    java.util.UUID.nameUUIDFromBytes("comb-change:6f1c2a52-8f0e-4d55-9a65-0e2f6b3c1d11".toByteArray()).toString(), "1", "1760000000000", "d1", null, null, "c1", "h1",
                    "2026-06-01", null, "2", "-1", null, null, null, "0", "p1", null,
                ),
                (0 until it.columnCount).map(it::getString),
            )
        }
        db.query("SELECT id, strength, queenSeen, version, syncedVersion FROM inspection ORDER BY date").use {
            assertEquals(3, it.count)
            it.moveToFirst()
            assertEquals(listOf("6f1c2a52-8f0e-4d55-9a65-0e2f6b3c1d11", "4", null, "3", "3"), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT name, queenSeen FROM template").use {
            it.moveToFirst()
            assertEquals(listOf("Kurz", "1"), (0 until it.columnCount).map(it::getString))
        }
        listOf("inspection", "template").forEach { table ->
            db.query("PRAGMA table_info(`$table`)").use {
                val columns = buildList { while (it.moveToNext()) add(it.getString(it.getColumnIndexOrThrow("name"))) }
                assertTrue(columns.none { name -> name.endsWith("Change") })
            }
        }
        db.close()
    }

    @Test
    fun `RM-42 migration 23 to 24 adds the skipped inspection to the colonies, empty, and keeps them`() {
        helper.createDatabase(DB_NAME, 23).apply {
            execSQL(
                "INSERT INTO colony (name, status, id, version, updatedAt, updatedBy, syncedVersion) " +
                    "VALUES ('Linde', 'ACTIVE', 'c1', 4, 1760000000000, 'd1', 4)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 24, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT name, inspectionSkippedOn, version, syncedVersion FROM colony").use {
            it.moveToFirst()
            assertEquals(listOf("Linde", null, "4", "4"), (0 until it.columnCount).map(it::getString))
        }
        db.close()
    }

    @Test
    fun `TT-06 migration 24 to 25 adds the creating device to time entries and trips, empty, and keeps them`() {
        helper.createDatabase(DB_NAME, 24).apply {
            execSQL(
                "INSERT INTO time_entry (personId, date, durationMinutes, activity, id, version, updatedAt, updatedBy, syncedVersion) " +
                    "VALUES ('p1', '2026-06-01', 90, 'INSPECTION', 't1', 2, 1760000000000, 'd1', 2)",
            )
            execSQL(
                "INSERT INTO trip (personId, vehicleId, date, distanceKm, id, version, updatedAt, updatedBy, syncedVersion) " +
                    "VALUES ('p1', 'v1', '2026-06-01', 12, 'r1', 3, 1760000000000, 'd1', 3)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 25, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT durationMinutes, createdBy, version, syncedVersion FROM time_entry").use {
            it.moveToFirst()
            assertEquals(listOf("90", null, "2", "2"), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT distanceKm, createdBy, version, syncedVersion FROM trip").use {
            it.moveToFirst()
            assertEquals(listOf("12", null, "3", "3"), (0 until it.columnCount).map(it::getString))
        }
        db.close()
    }

    @Test
    fun `FD-15 migration 25 to 26 adds the feedings table and the feeding columns of the templates, empty, and keeps the templates`() {
        helper.createDatabase(DB_NAME, 25).apply {
            execSQL(
                "INSERT INTO template (kind, name, position, quickAction, product, dose, id, version, updatedAt, updatedBy, syncedVersion) " +
                    "VALUES ('TREATMENT', 'Oxal', 0, 1, 'Oxalsäure', '50 ml', 't1', 4, 1760000000000, 'd1', 4)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 26, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT name, product, feed, unit, amountMilli, version, syncedVersion FROM template").use {
            it.moveToFirst()
            assertEquals(listOf("Oxal", "Oxalsäure", null, null, null, "4", "4"), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT COUNT(*) FROM feeding").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
        db.close()
    }

    @Test
    fun `CA-17 migration 26 to 27 adds the table of events, empty, and keeps the feedings`() {
        helper.createDatabase(DB_NAME, 26).apply {
            execSQL(
                "INSERT INTO feeding (colonyId, date, feed, unit, id, version, updatedAt, updatedBy, syncedVersion) " +
                    "VALUES ('c1', '2026-09-01', 'FONDANT', 'KILOGRAM', 'f1', 3, 1760000000000, 'd1', 3)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 27, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT COUNT(*) FROM calendar_event").use {
            it.moveToFirst()
            assertEquals(0, it.getInt(0))
        }
        db.query("SELECT feed, version FROM feeding").use {
            it.moveToFirst()
            assertEquals(listOf("FONDANT", "3"), (0 until it.columnCount).map(it::getString))
        }
        db.close()
    }

    @Test
    fun `RS-21 migration 27 to 28 adds stations, series and mating nucs empty, and no task, queen or formation names a series`() {
        helper.createDatabase(DB_NAME, 27).apply {
            execSQL(
                "INSERT INTO task (colonyId, dueDate, title, id, version, updatedAt, updatedBy, syncedVersion) " +
                    "VALUES ('c1', '2027-05-19', 'Anbrüter', 't1', 2, 1760000000000, 'd1', 2)",
            )
            execSQL(
                "INSERT INTO queen (status, id, version, updatedAt, updatedBy, syncedVersion) VALUES ('ACTIVE', 'q1', 1, 1760000000000, 'd1', 1)",
            )
            execSQL(
                "INSERT INTO colony_formation (colonyId, kind, date, queenGiven, id, version, updatedAt, updatedBy, syncedVersion) " +
                    "VALUES ('c1', 'FLYING_SPLIT', '2027-05-31', 'CELL', 'f1', 1, 1760000000000, 'd1', 1)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 28, true, *HiveDirectorDatabase.MIGRATIONS)

        listOf("mating_station", "rearing_series", "rearing_cell").forEach { table ->
            db.query("SELECT COUNT(*) FROM $table").use {
                it.moveToFirst()
                assertEquals(table, 0, it.getInt(0))
            }
        }
        db.query("SELECT matingStationId, matingStationName, droneColony FROM rearing_series").use { assertEquals(0, it.count) }
        db.query("SELECT title, version, rearingSeriesId, rearingStep FROM task").use {
            it.moveToFirst()
            assertEquals(listOf("Anbrüter", "2", null, null), (0 until it.columnCount).map(it::getString))
        }
        db.query("SELECT rearingSeriesId FROM queen UNION ALL SELECT rearingSeriesId FROM colony_formation").use {
            assertEquals(2, it.count)
            while (it.moveToNext()) assertNull(it.getString(0))
        }
        db.close()
    }

    @Test
    fun `VL-10 migration 28 to 29 keeps the trips, none of them at home`() {
        helper.createDatabase(DB_NAME, 28).apply {
            execSQL(
                "INSERT INTO trip (personId, vehicleId, date, distanceKm, fromText, id, version, updatedAt, updatedBy, syncedVersion) " +
                    "VALUES ('p1', 'v1', '2026-12-01', 12, 'Zuhause', 'x1', 2, 1760000000000, 'd1', 2)",
            )
            close()
        }

        val db = helper.runMigrationsAndValidate(DB_NAME, 29, true, *HiveDirectorDatabase.MIGRATIONS)

        db.query("SELECT fromText, fromHome, toHome, version FROM trip").use {
            it.moveToFirst()
            assertEquals(listOf("Zuhause", "0", "0", "2"), (0 until it.columnCount).map(it::getString))
        }
        db.close()
    }
}
