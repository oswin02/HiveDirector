package de.oswaldpitscheider.hivedirector.core.model.sync

import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.apiary
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.colony
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.inspection
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.timeEntry
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.trip
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.vehicle
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate

// SY-09: what a notice names about a record. TT-08, ER-02: never what a person's hours and trips contain.
class RecordSubjectsTest {

    private fun items(vararg records: de.oswaldpitscheider.hivedirector.core.model.SyncedRecord) =
        records.associate { it.meta.id to SyncItem.Live(it) as SyncItem }

    @Test
    fun `SY-09 a record is named by its own name, a child by the name of its parent, with its date`() {
        val all = items(apiary, colony, inspection)

        assertEquals("Linde", RecordSubjects.of(SyncItem.Live(apiary), all).name)
        assertEquals("Akazie", RecordSubjects.of(SyncItem.Live(inspection), all).name)
        assertEquals(LocalDate.of(2026, 6, 1), RecordSubjects.of(SyncItem.Live(inspection), all).date)
    }

    @Test
    fun `SY-09 a vehicle is named, a deleted record has no name`() {
        val all = items(vehicle)

        assertEquals("Transporter", RecordSubjects.of(SyncItem.Live(vehicle), all).name)
        assertNull(RecordSubjects.of(SyncItem.Tombstone(RecordKind.of(vehicle), vehicle.meta.copy(deletedAt = SyncFixtures.AT)), all).name)
    }

    @Test
    fun `TT-08 ER-02 hours and trips are named by nothing, only by their date`() {
        val all = items(timeEntry, trip)

        assertNull(RecordSubjects.of(SyncItem.Live(timeEntry), all).name)
        assertNull(RecordSubjects.of(SyncItem.Live(trip), all).name)
        assertEquals(timeEntry.date, RecordSubjects.of(SyncItem.Live(timeEntry), all).date)
    }
}
