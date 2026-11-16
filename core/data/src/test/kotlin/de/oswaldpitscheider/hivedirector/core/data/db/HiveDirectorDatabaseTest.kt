package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HiveDirectorDatabaseTest {

    private lateinit var db: HiveDirectorDatabase

    @Before
    fun open() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), HiveDirectorDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun close() = db.close()

    private fun strings(sql: String, column: String = "name"): List<String> =
        db.openHelper.readableDatabase.query(sql).use { c ->
            buildList { while (c.moveToNext()) add(c.getString(c.getColumnIndexOrThrow(column))) }
        }

    @Test
    fun `the database has one table per synced record type`() {
        val tables = strings("SELECT name FROM sqlite_master WHERE type = 'table'").toSet()

        assertTrue(
            tables.toString(),
            tables.containsAll(
                listOf(
                    "apiary", "hive", "colony", "colony_placement", "inspection",
                    "treatment", "harvest_batch", "harvest_entry", "task", "person", "hive_stay", "hive_type_setting", "harvest_removal", "harvest_extraction", "harvest_container",
                ),
            ),
        )
    }

    @Test
    fun `every table has the common fields and syncedVersion`() {
        TABLES.forEach { table ->
            val columns = strings("PRAGMA table_info($table)")
            assertTrue(
                "$table: $columns",
                columns.containsAll(listOf("id", "version", "updatedAt", "updatedBy", "deletedAt", "syncedVersion")),
            )
        }
    }

    @Test
    fun `every reference column has an index`() {
        val references = mapOf(
            "hive_stay" to listOf("hiveId", "apiaryId"),
            "colony_placement" to listOf("colonyId", "hiveId"),
            "inspection" to listOf("colonyId", "hiveId", "personId"),
            "treatment" to listOf("colonyId", "personId"),
            "harvest_entry" to listOf("batchId", "colonyId"),
            "task" to listOf("colonyId", "apiaryId", "personId"),
            // AC-02: the apiaries of a contact are counted.
            "apiary" to listOf("contactId"),
            // ST-04, SA-08, SA-11: the stock and the sales of a batch are summed per item, sale and batch.
            "stock_booking" to listOf("itemId"),
            "harvest_filling" to listOf("jarItemId", "lidItemId", "labelItemId"),
            "booking" to listOf("subcategoryId"),
            "sale" to listOf("customerId"),
            "sale_line" to listOf("saleId", "productId", "batchId"),
            "honey_correction" to listOf("batchId"),
            "attachment" to listOf("bookingId"),
        )
        references.forEach { (table, columns) ->
            val indexed = strings("PRAGMA index_list($table)").flatMap { strings("PRAGMA index_info($it)") }
            assertTrue("$table indexes: $indexed", indexed.containsAll(columns))
        }
    }

    @Test
    fun `ADR 0017 no table declares a foreign key`() {
        TABLES.forEach { table ->
            assertEquals(table, emptyList<String>(), strings("PRAGMA foreign_key_list($table)", column = "table"))
        }
    }

    private companion object {
        val TABLES = listOf(
            "apiary", "hive", "colony", "colony_placement", "inspection",
            "treatment", "harvest_batch", "harvest_entry", "task", "person", "hive_stay", "vehicle", "time_entry", "trip", "contact",
            "stock_item", "stock_booking", "booking", "booking_subcategory", "product", "customer", "sale", "sale_line", "honey_correction",
        )
    }
}
