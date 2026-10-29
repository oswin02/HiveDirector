package de.oswaldpitscheider.hivedirector.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// The parent is the target of the hard reference (data model, "References"; ADR 0010).
// Soft references never count as parent.
class ReferencesTest {

    private val ids = SequentialIdGenerator()
    private val device = UUID.fromString("0b6e1f2a-5c1d-4d8e-9a77-2f3c4b5d6e7f")
    private val day = LocalDate.of(2026, 5, 1)

    private fun meta() = RecordMeta.create(ids.newId(), Instant.parse("2026-05-01T08:00:00Z"), device)

    private val colonyId = ids.newId()
    private val hiveId = ids.newId()
    private val batchId = ids.newId()

    @Test
    fun `apiary, hive, colony and batch have no parent`() {
        val apiaryId = ids.newId()

        assertNull(Apiary(meta(), name = "Home").parentId)
        assertNull(Hive(meta(), number = HiveNumber("V-1"), apiaryId = apiaryId).parentId)
        assertNull(Colony(meta(), name = "Queen Anne").parentId)
        assertNull(HarvestBatch(meta(), code = "2026-07-A", date = day).parentId)
    }

    @Test
    fun `the colony is the parent of a placement, not the hive`() {
        val placement = ColonyPlacement(meta(), colonyId = colonyId, hiveId = hiveId, from = day)

        assertEquals(colonyId, placement.parentId)
    }

    @Test
    fun `the colony is the parent of an inspection, not the hive`() {
        val inspection = Inspection(meta(), colonyId = colonyId, hiveId = hiveId, date = day)

        assertEquals(colonyId, inspection.parentId)
    }

    @Test
    fun `the colony is the parent of a treatment`() {
        val treatment = Treatment(meta(), colonyId = colonyId, date = day, product = "Oxalic acid", withdrawalDays = 0)

        assertEquals(colonyId, treatment.parentId)
    }

    @Test
    fun `the colony is the parent of a colony reminder`() {
        val reminder = Reminder(meta(), colonyId = colonyId, dueDate = day, title = "Add super")

        assertEquals(colonyId, reminder.parentId)
    }

    @Test
    fun `a general reminder has no parent`() {
        val reminder = Reminder(meta(), dueDate = day, title = "Order jars")

        assertNull(reminder.parentId)
    }

    @Test
    fun `the batch is the parent of a harvest entry, not the colony`() {
        val entry = HarvestEntry(meta(), batchId = batchId, colonyId = colonyId, amount = Grams(12_500))

        assertEquals(batchId, entry.parentId)
    }
}
