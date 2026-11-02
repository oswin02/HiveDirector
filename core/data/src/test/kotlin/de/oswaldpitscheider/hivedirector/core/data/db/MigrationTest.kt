package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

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

    private companion object {
        const val DB_NAME = "migration-test"
    }
}
