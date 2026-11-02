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

    private companion object {
        const val DB_NAME = "migration-test"
    }
}
