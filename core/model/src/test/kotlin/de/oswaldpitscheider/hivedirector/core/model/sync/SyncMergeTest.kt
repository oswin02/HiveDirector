package de.oswaldpitscheider.hivedirector.core.model.sync

import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.SyncedRecord
import de.oswaldpitscheider.hivedirector.core.model.withMeta
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.DEVICE_A
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.DEVICE_B
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.batch
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.colony
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.entry
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.inspection
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.treatment
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant
import java.util.UUID

// Sync format, "Merge" and "Tests – Merge".
class SyncMergeTest {

    private val t9: Instant = Instant.parse("2026-10-20T09:00:00Z")
    private val t10: Instant = Instant.parse("2026-10-20T10:00:00Z")
    private val t11: Instant = Instant.parse("2026-10-20T11:00:00Z")

    private fun <T : SyncedRecord> T.at(version: Int, at: Instant, by: UUID = DEVICE_A): T =
        withMeta(RecordMeta(meta.id, version, at, by, null))

    private fun <T : SyncedRecord> T.deletedAt(version: Int, at: Instant, by: UUID = DEVICE_A): T =
        withMeta(RecordMeta(meta.id, version, at, by, at))

    private fun live(vararg records: SyncedRecord) = records.map { SyncItem.Live(it) }

    private fun tombstone(record: SyncedRecord) = SyncItem.Tombstone(RecordKind.of(record), record.meta)

    private fun merge(local: List<SyncItem>, remote: List<SyncItem>, base: Map<UUID, Int> = emptyMap()) =
        SyncMerge.merge(local, remote, base)

    private fun subject(record: SyncedRecord, name: String?) =
        RecordSubject(RecordKind.of(record), record.meta.id, name, (record as? Inspection)?.date)

    private val renamed = colony.copy(name = "Robinie")

    @Test
    fun `QN-15 two devices that convert the same colony merge into one queen and one assignment, without a notice`() {
        val placementStart = java.time.LocalDate.of(2026, 5, 1)
        fun converted() = live(
            *de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
                .takenOver(colony.meta.id, 2025, true, "Carnica", t9, DEVICE_A, listOf(placementStart))!!.toList().toTypedArray(),
        )

        val result = merge(converted(), converted())

        assertEquals(converted(), result.items)
        assertEquals(emptyList<SyncNotice>(), result.notices)
    }

    @Test
    fun `the higher version wins`() {
        val result = merge(live(colony.at(2, t9)), live(renamed.at(3, t9)), base = mapOf(colony.meta.id to 2))

        assertEquals(live(renamed.at(3, t9)), result.items)
        assertEquals(emptyList<SyncNotice>(), result.notices)
    }

    @Test
    fun `with equal versions the later timestamp wins`() {
        val result = merge(live(colony.at(2, t10)), live(renamed.at(2, t9)), base = mapOf(colony.meta.id to 1))

        assertEquals(live(colony.at(2, t10)), result.items)
    }

    @Test
    fun `with equal version and timestamp the higher device ID wins`() {
        val fromA = colony.at(2, t10, DEVICE_A)
        val fromB = renamed.at(2, t10, DEVICE_B)

        assertEquals(live(fromB), merge(live(fromA), live(fromB), base = mapOf(colony.meta.id to 1)).items)
        assertEquals(live(fromB), merge(live(fromB), live(fromA), base = mapOf(colony.meta.id to 1)).items)
    }

    @Test
    fun `a record on one side only is taken over as it is`() {
        val result = merge(live(colony), listOf(SyncFixtures.tombstone))

        assertEquals(setOf(SyncItem.Live(colony), SyncFixtures.tombstone), result.items.toSet())
        assertEquals(emptyList<SyncNotice>(), result.notices)
    }

    @Test
    fun `SY-09 a change later than the deletion wins and cancels it, with a notice`() {
        val result = merge(live(renamed.at(3, t11)), live(colony.deletedAt(3, t10)), base = mapOf(colony.meta.id to 2))

        assertEquals(live(renamed.at(3, t11)), result.items)
        assertEquals(listOf(SyncNotice.DeletionCancelled(subject(colony, "Robinie"), restored = 0)), result.notices)
    }

    @Test
    fun `SY-09 a change before a later deletion is lost, with a notice, and the content stays locally`() {
        val result = merge(live(renamed.at(3, t10)), listOf(tombstone(colony.deletedAt(3, t11))), base = mapOf(colony.meta.id to 2))

        assertEquals(live(renamed.deletedAt(3, t11)), result.items)
        assertEquals(listOf(SyncNotice.ChangeLostToDeletion(subject(colony, "Robinie"))), result.notices)
    }

    @Test
    fun `a deletion of a record not changed here since the last sync needs no notice`() {
        val result = merge(live(colony.at(2, t9)), listOf(tombstone(colony.deletedAt(3, t11))), base = mapOf(colony.meta.id to 2))

        assertEquals(live(colony.deletedAt(3, t11)), result.items)
        assertEquals(emptyList<SyncNotice>(), result.notices)
    }

    @Test
    fun `SY-17 both sides changed since the last sync - the winner is kept, with a change overwritten notice`() {
        val result = merge(live(colony.at(3, t10)), live(renamed.at(4, t9)), base = mapOf(colony.meta.id to 2))

        assertEquals(live(renamed.at(4, t9)), result.items)
        assertEquals(listOf(SyncNotice.ChangeOverwritten(subject(colony, "Robinie"))), result.notices)
    }

    @Test
    fun `only one side changed since the last sync - no notice`() {
        val result = merge(live(colony.at(2, t9)), live(renamed.at(3, t10)), base = mapOf(colony.meta.id to 2))

        assertEquals(emptyList<SyncNotice>(), result.notices)
    }

    @Test
    fun `a record created on both sides without a last sync and with different content gets a notice`() {
        val result = merge(live(colony.at(1, t9)), live(renamed.at(1, t10)))

        assertEquals(listOf(SyncNotice.ChangeOverwritten(subject(colony, "Robinie"))), result.notices)
    }

    @Test
    fun `two tombstones - the higher version wins and the local content stays`() {
        val result = merge(live(colony.deletedAt(3, t9)), listOf(tombstone(colony.deletedAt(4, t10))))

        assertEquals(live(colony.deletedAt(4, t10)), result.items)
        assertEquals(emptyList<SyncNotice>(), result.notices)
    }

    // Cascade restore (SY-18, ADR 0010)

    private val colonyDeleted = colony.deletedAt(3, t10)
    private val inspectionDeleted = inspection.deletedAt(2, t10)
    private val treatmentOnItsOwn = treatment.deletedAt(2, t9)
    private val colonyEdited = renamed.at(3, t11, DEVICE_B)

    @Test
    fun `SY-18 a cancelled deletion of a colony restores the children deleted in the same cascade`() {
        // Device B: edited the colony offline. The file: device A deleted it with its inspection.
        val local = live(colonyEdited, inspection.at(1, SyncFixtures.AT), treatment.at(1, SyncFixtures.AT))
        val remote = listOf(tombstone(colonyDeleted), tombstone(inspectionDeleted), tombstone(treatmentOnItsOwn))

        val result = merge(local, remote, base = mapOf(colony.meta.id to 2, inspection.meta.id to 1, treatment.meta.id to 1))

        val restored = inspection.withMeta(RecordMeta(inspection.meta.id, 3, t11, DEVICE_B, null))
        assertEquals(setOf(SyncItem.Live(colonyEdited), SyncItem.Live(restored), SyncItem.Live(treatment.deletedAt(2, t9))), result.items.toSet())
        assertEquals(listOf(SyncNotice.DeletionCancelled(subject(colony, "Robinie"), restored = 1)), result.notices)
    }

    @Test
    fun `AT-09 SY-18 a cancelled deletion of a colony also restores the photos of its inspections, deleted in the same cascade`() {
        val photo = SyncFixtures.photo.copy(inspectionId = inspection.meta.id)
        val photoDeleted = photo.deletedAt(2, t10)
        val local = live(colonyEdited, inspection.at(1, SyncFixtures.AT), photo.at(1, SyncFixtures.AT))
        val remote = listOf(tombstone(colonyDeleted), tombstone(inspectionDeleted), tombstone(photoDeleted))

        val result = merge(local, remote, base = mapOf(colony.meta.id to 2, inspection.meta.id to 1, photo.meta.id to 1))

        val restored = photo.withMeta(RecordMeta(photo.meta.id, 3, t11, DEVICE_B, null))
        assertEquals(SyncItem.Live(restored), result.items.single { it.meta.id == photo.meta.id })
        assertEquals(listOf(SyncNotice.DeletionCancelled(subject(colony, "Robinie"), restored = 2)), result.notices)
    }

    @Test
    fun `SY-18 children deleted on their own stay deleted when the parent's deletion is cancelled`() {
        val local = live(colonyEdited, treatment.at(1, SyncFixtures.AT))
        val remote = listOf(tombstone(colonyDeleted), tombstone(treatmentOnItsOwn))

        val result = merge(local, remote, base = mapOf(colony.meta.id to 2, treatment.meta.id to 1))

        assertEquals(SyncItem.Live(treatment.deletedAt(2, t9)), result.items.single { it.meta.id == treatment.meta.id })
    }

    @Test
    fun `SY-18 a cancelled deletion of a harvest batch restores its entries`() {
        val batchEdited = batch.copy(code = "2026-07-B").at(3, t11, DEVICE_B)
        val local = live(batchEdited, entry.at(1, SyncFixtures.AT))
        val remote = listOf(tombstone(batch.deletedAt(3, t10)), tombstone(entry.deletedAt(2, t10)))

        val result = merge(local, remote, base = mapOf(batch.meta.id to 2, entry.meta.id to 1))

        val restored = entry.withMeta(RecordMeta(entry.meta.id, 3, t11, DEVICE_B, null))
        assertEquals(SyncItem.Live(restored), result.items.single { it.meta.id == entry.meta.id })
        assertEquals(listOf(SyncNotice.DeletionCancelled(RecordSubject(RecordKind.HARVEST_BATCH, batch.meta.id, "2026-07-B", null), 1)), result.notices)
    }

    @Test
    fun `a restored child wins on a third device that still has only the tombstone`() {
        // Device B's result, as written to the file.
        val written = merge(
            live(colonyEdited, inspection.at(1, SyncFixtures.AT)),
            listOf(tombstone(colonyDeleted), tombstone(inspectionDeleted)),
            base = mapOf(colony.meta.id to 2, inspection.meta.id to 1),
        ).items.map { it.asInFile() }

        // Device C synced the deletion earlier and keeps the content of its tombstones.
        val third = merge(live(colonyDeleted, inspectionDeleted), written, base = mapOf(colony.meta.id to 3, inspection.meta.id to 2))

        assertEquals(written.toSet(), third.items.toSet())
        assertEquals(listOf(SyncNotice.DeletionCancelled(subject(colony, "Robinie"), restored = 1)), third.notices)
    }

    // Symmetry and idempotence

    private val scenarios: List<Pair<List<SyncItem>, List<SyncItem>>> = listOf(
        live(colony.at(2, t9)) to live(renamed.at(3, t10)),
        live(colony.at(2, t10, DEVICE_A)) to live(renamed.at(2, t10, DEVICE_B)),
        live(renamed.at(3, t11)) to listOf(tombstone(colony.deletedAt(3, t10))),
        live(renamed.at(3, t10)) to listOf(tombstone(colony.deletedAt(3, t11))),
        live(colonyEdited, inspection.at(1, SyncFixtures.AT)) to listOf(tombstone(colonyDeleted), tombstone(inspectionDeleted)),
    )

    /** As the file sees the items: deleted records without content. */
    private fun List<SyncItem>.common() = map { it.asInFile() }.toSet()

    @Test
    fun `the merge is symmetric, apart from the notices`() {
        scenarios.forEach { (a, b) ->
            assertEquals(merge(a, b).items.common(), merge(b, a).items.common())
        }
    }

    @Test
    fun `merging the result with either input again changes nothing`() {
        scenarios.forEach { (a, b) ->
            val result = merge(a, b).items
            assertEquals(result.common(), merge(result, a).items.common())
            assertEquals(result.common(), merge(result, b).items.common())
        }
    }

    @Test
    fun `the winner of a merge takes the common fields and keeps every other field, for every record kind`() {
        val records = (SyncFixtures.file.items + SyncFixtures.personFile.items + SyncFixtures.businessFile.items).mapNotNull { (it as? SyncItem.Live)?.record }
        val meta = RecordMeta(UUID.randomUUID(), 9, SyncFixtures.AT, UUID.randomUUID(), deletedAt = null)

        assertEquals(RecordKind.entries.toSet(), records.map { RecordKind.of(it) }.toSet())
        records.forEach { record ->
            val copy = record.withMeta(meta)
            assertEquals(meta, copy.meta)
            assertEquals(record, copy.withMeta(record.meta))
            assertEquals(record::class, copy::class)
        }
    }

    @Test
    fun `SY-31 of several files the higher version wins, whichever file comes last`() {
        val main = colony.at(5, t10, DEVICE_B)
        val copy = colony.at(4, t11)

        val combined = SyncMerge.combine(listOf(live(main), live(copy)))

        assertEquals(live(main), combined)
    }

    @Test
    fun `SY-31 of several files a later deletion wins over the live record, and a record of one file is taken as it is`() {
        val main = colony.at(2, t9)
        val copy = colony.deletedAt(3, t10, DEVICE_B)
        val other = inspection.at(1, t9)

        val combined = SyncMerge.combine(listOf(live(main), listOf(tombstone(copy)), live(other)))

        assertEquals(setOf(tombstone(copy), SyncItem.Live(other)), combined.map { it.asInFile() }.toSet())
    }
}
