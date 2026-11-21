package de.oswaldpitscheider.hivedirector.core.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

class CombChangesTest {

    @Test
    fun `CB-02 the six rows in the order of the form, each read and set on its own`() {
        val changes = CombChanges.NONE.with(CombKind.FOUNDATION, 2).with(CombKind.DRONE_FRAMES, 1).with(CombKind.HONEY_SUPERS, -1)

        assertEquals(CombChanges(foundation = 2, droneFrames = 1, honeySupers = -1), changes)
        assertEquals(
            listOf(CombKind.COMBS, CombKind.FOUNDATION, CombKind.BROOD_COMBS, CombKind.FOOD_COMBS, CombKind.DRONE_FRAMES, CombKind.HONEY_SUPERS),
            CombKind.entries,
        )
        assertEquals(listOf(0, 2, 0, 0, 1, -1), CombKind.entries.map(changes::get))
    }

    @Test
    fun `CB-06 the rows other than 0 in the order of the form, with their sign`() {
        val changes = CombChanges(foundation = 2, broodCombs = -1, honeySupers = 1)

        assertEquals(listOf(CombKind.FOUNDATION to 2, CombKind.BROOD_COMBS to -1, CombKind.HONEY_SUPERS to 1), changes.entries)
        assertEquals(listOf("+2", "−1", "0"), listOf(2, -1, 0).map(CombChanges::signed))
    }

    @Test
    fun `CB-07 honey supers and drone frames are the sums of all records of the colony`() {
        val colony = UUID.randomUUID()
        fun record(changes: CombChanges) = CombChange(
            RecordMeta.create(UUID.randomUUID(), Instant.EPOCH, UUID.randomUUID()), colony, null, LocalDate.parse("2026-05-01"), changes,
        )

        val boxes = CombChange.boxesOf(
            listOf(
                record(CombChanges(honeySupers = 2, droneFrames = 1)),
                record(CombChanges(honeySupers = -1, foundation = 3)),
                record(CombChanges(honeySupers = 1, droneFrames = -2)),
            ),
        )

        assertEquals(2, boxes.honeySupers)
        assertEquals(-1, boxes.droneFrames)
    }

    @Test
    fun `CB-08 the record made from an inspection has an id derived from the inspection's id`() {
        val inspection = UUID.fromString("6f1c2a52-8f0e-4d55-9a65-0e2f6b3c1d11")

        assertEquals(UUID.nameUUIDFromBytes("comb-change:$inspection".toByteArray()), CombChange.idFromInspection(inspection))
        assertEquals(CombChange.idFromInspection(inspection), CombChange.idFromInspection(UUID.fromString(inspection.toString())))
    }
}
