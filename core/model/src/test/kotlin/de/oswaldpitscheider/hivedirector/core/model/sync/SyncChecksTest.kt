package de.oswaldpitscheider.hivedirector.core.model.sync

import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.SyncedRecord
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.DEVICE_A
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.allRecords
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.batch
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.colony
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.entry
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.hive

import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.inspection
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.meta
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncFixtures.placement
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate

// Sync format, "Checks After the Merge". The checks report, they never change data.
class SyncChecksTest {

    private fun live(vararg records: SyncedRecord) = records.map { SyncItem.Live(it) }

    private fun deleted(record: SyncedRecord) = SyncItem.Tombstone(RecordKind.of(record), record.meta.delete(SyncFixtures.AT, DEVICE_A))

    private fun subject(record: SyncedRecord, name: String?, date: LocalDate? = null) =
        RecordSubject(RecordKind.of(record), record.meta.id, name, date)

    private val colonySubject = subject(colony, "Akazie")
    private val hiveSubject = subject(hive, "Linden 3")

    private fun placement(n: Int, from: LocalDate, to: LocalDate?, colonyId: java.util.UUID = colony.meta.id, hiveId: java.util.UUID = hive.meta.id) =
        ColonyPlacement(meta(n), colonyId, hiveId, from, to)

    private val may1 = LocalDate.of(2026, 5, 1)
    private val june1 = LocalDate.of(2026, 6, 1)
    private val july1 = LocalDate.of(2026, 7, 1)

    @Test
    fun `SY-10 consistent data gives no notices`() {
        assertEquals(emptyList<SyncNotice>(), SyncChecks.check(live(*allRecords.toTypedArray())))
    }

    @Test
    fun `HM-13 two live hives with the same number, ignoring case, are both kept and reported`() {
        val twin = hive.copy(meta = meta(20), number = HiveNumber("v-2026-014"), name = null)

        val notices = SyncChecks.check(live(hive, twin))

        assertEquals(listOf(SyncNotice.DuplicateHiveNumber("V-2026-014", listOf(hiveSubject, subject(twin, "v-2026-014")))), notices)
    }

    @Test
    fun `HM-35 two open placements of the same colony are reported`() {
        val other = hive.copy(meta = meta(21), number = HiveNumber("V-2"), name = null)
        val second = placement(22, june1, null, hiveId = other.meta.id)

        val notices = SyncChecks.check(live(colony, hive, other, placement, second))

        assertEquals(listOf(SyncNotice.TwoOpenPlacements(colonySubject)), notices)
    }

    @Test
    fun `HM-35 two open placements in the same hive are reported`() {
        val otherColony = colony.copy(meta = meta(23), name = "Robinie")
        val second = placement(24, june1, null, colonyId = otherColony.meta.id)

        val notices = SyncChecks.check(live(colony, otherColony, hive, placement, second))

        assertEquals(listOf(SyncNotice.TwoOpenPlacements(hiveSubject)), notices)
    }

    @Test
    fun `SY-19 overlapping placements of one colony are reported, sharing the move day is fine`() {
        val other = hive.copy(meta = meta(21), number = HiveNumber("V-2"), name = null)
        val moveDay = live(colony, hive, other, placement(30, may1, june1), placement(31, june1, null, hiveId = other.meta.id))
        val overlap = live(colony, hive, other, placement(30, may1, july1), placement(31, june1, null, hiveId = other.meta.id))

        assertEquals(emptyList<SyncNotice>(), SyncChecks.check(moveDay))
        assertEquals(listOf(SyncNotice.PlacementsOverlap(colonySubject)), SyncChecks.check(overlap))
    }

    @Test
    fun `SY-10 open placements in a deleted hive are reported`() {
        val notices = SyncChecks.check(live(colony, placement) + deleted(hive))

        assertEquals(listOf(SyncNotice.OpenPlacementInDeletedHive(colonySubject)), notices)
    }

    @Test
    fun `SY-15 live records whose parent is deleted are reported and not checked further`() {
        val notices = SyncChecks.check(live(hive, placement, inspection, entry) + deleted(colony) + deleted(batch))

        assertEquals(
            listOf(
                SyncNotice.HiddenRecord(subject(placement, null, placement.from)),
                SyncNotice.HiddenRecord(subject(inspection, null, inspection.date)),
                SyncNotice.HiddenRecord(subject(entry, null)),
            ),
            notices,
        )
    }

    @Test
    fun `CA-17 SY-15 an event of a colony deleted on another device is hidden with it, an event of a deleted apiary is not`() {
        val notices = SyncChecks.check(live(SyncFixtures.colonyEvent, SyncFixtures.calendarEvent) + deleted(colony) + deleted(SyncFixtures.apiary))

        assertEquals(
            listOf(SyncNotice.HiddenRecord(subject(SyncFixtures.colonyEvent, "Wanderung", SyncFixtures.colonyEvent.startDate))),
            notices,
        )
    }

    @Test
    fun `RS-21 SY-15 a mating nuc of a series deleted on another device is hidden with it, a series of a deleted station is not`() {
        val notices = SyncChecks.check(live(SyncFixtures.rearingCell) + deleted(SyncFixtures.rearingSeries))

        assertEquals(
            listOf(SyncNotice.HiddenRecord(subject(SyncFixtures.rearingCell, null, SyncFixtures.rearingCell.givenDate))),
            notices,
        )
        assertEquals(emptyList<SyncNotice>(), SyncChecks.check(live(SyncFixtures.rearingSeries) + deleted(SyncFixtures.matingStation)))
    }

    @Test
    fun `SY-15 a parent deleted locally with its content gives the child a name`() {
        val deletedColony = SyncItem.Live(colony.copy(meta = colony.meta.delete(SyncFixtures.AT, DEVICE_A)))

        val notices = SyncChecks.check(live(inspection) + deletedColony)

        assertEquals(listOf(SyncNotice.HiddenRecord(subject(inspection, "Akazie", inspection.date))), notices)
    }


    @Test
    fun `WA-11 SY-19 two open stays of a hive, and overlapping stays, are reported, sharing the move day is fine`() {
        fun stay(n: Int, from: LocalDate, to: LocalDate?) = HiveStay(meta(n), hive.meta.id, SyncFixtures.apiary.meta.id, from, to)

        assertEquals(emptyList<SyncNotice>(), SyncChecks.check(live(hive, stay(40, may1, june1), stay(41, june1, null))))
        assertEquals(listOf(SyncNotice.TwoOpenStays(hiveSubject)), SyncChecks.check(live(hive, stay(40, may1, null), stay(41, june1, null))))
        assertEquals(listOf(SyncNotice.StaysOverlap(hiveSubject)), SyncChecks.check(live(hive, stay(40, may1, july1), stay(41, june1, null))))
    }

    @Test
    fun `HT-01 a hive with a predefined and an own type, which only a damaged file has, is reported`() {
        val both = hive.copy(ownTypeId = SyncFixtures.ownType.meta.id)

        assertEquals(listOf(SyncNotice.HiveWithTwoTypes(hiveSubject)), SyncChecks.check(live(both, SyncFixtures.ownType)))
        assertEquals(emptyList<SyncNotice>(), SyncChecks.check(live(hive, SyncFixtures.typedHive, SyncFixtures.ownType)))
    }
}
