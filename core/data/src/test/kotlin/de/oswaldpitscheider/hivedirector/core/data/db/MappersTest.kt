package de.oswaldpitscheider.hivedirector.core.data.db

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyOrigin
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveNumber
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.QueenCells
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.Scale1to5
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

class MappersTest {

    private val device = UUID.fromString("0b6e1f2a-5c1d-4d8e-9a77-2f3c4b5d6e7f")
    private val at = Instant.parse("2026-06-15T08:30:00.123Z")
    private val colonyId = UUID.fromString("00000000-0000-0000-0000-0000000000c1")
    private val hiveId = UUID.fromString("00000000-0000-0000-0000-0000000000a1")
    private val batchId = UUID.fromString("00000000-0000-0000-0000-0000000000b1")
    private var nextId = 1L

    private fun meta() = RecordMeta.create(UUID(0, nextId++), at, device)
    private fun deletedMeta() = meta().touch(at, device).delete(at.plusSeconds(60), device)
    private val day = LocalDate.of(2026, 6, 15)

    @Test
    fun `common fields and syncedVersion survive the round trip`() {
        val apiary = Apiary(deletedMeta(), name = "Obstwiese")

        val entity = apiary.toEntity(syncedVersion = 2)

        assertEquals(2, entity.meta.syncedVersion)
        assertEquals(apiary, entity.toDomain())
    }

    @Test
    fun `a record never synced has no syncedVersion`() {
        assertNull(Apiary(meta(), name = "Obstwiese").toEntity(syncedVersion = null).meta.syncedVersion)
    }

    @Test
    fun `apiary round trip`() {
        roundTrip(Apiary(meta(), "Obstwiese"), Apiary::toEntity, ApiaryEntity::toDomain)
        roundTrip(Apiary(meta(), "Obstwiese", "Hof 3", 46.5, 11.3, "Sonnig"), Apiary::toEntity, ApiaryEntity::toDomain)
    }

    @Test
    fun `hive round trip stores the status by its code`() {
        val hive = Hive(meta(), HiveNumber("V-2026-014"), "Linde", null, HiveStatus.RETIRED, "Notiz")

        assertEquals("RETIRED", hive.toEntity(null).status)
        roundTrip(hive, Hive::toEntity) { toDomain() }
        roundTrip(Hive(meta(), HiveNumber("1")), Hive::toEntity) { toDomain() }
    }

    @Test
    fun `WA-11 a hive's apiary is not stored with it but read from its open stay`() {
        val apiary = UUID.randomUUID()
        val hive = Hive(meta(), HiveNumber("V-1"), apiaryId = apiary)

        assertEquals(hive, HiveWithApiary(hive.toEntity(null), apiary).toDomain())
        assertEquals(null, hive.toEntity(null).toDomain().apiaryId)
        val stay = HiveStay(meta(), hive.meta.id, apiary, java.time.LocalDate.of(2026, 4, 1), null)
        roundTrip(stay, HiveStay::toEntity, HiveStayEntity::toDomain)
    }

    @Test
    fun `colony round trip stores status and origin by their codes`() {
        val colony = Colony(
            meta(), "Linde", ColonyOrigin.SWARM, "Vom Nachbarn",
            ColonyStatus.SOLD, 10, "Notiz",
        )

        assertEquals("SOLD", colony.toEntity(null).status)
        assertEquals("SWARM", colony.toEntity(null).origin)
        roundTrip(colony, Colony::toEntity, ColonyEntity::toDomain)
        roundTrip(Colony(meta(), "Linde"), Colony::toEntity, ColonyEntity::toDomain)
    }

    @Test
    fun `QN-01 QN-10 queen and assignment round trip, the kinds stored by their codes`() {
        val queen = de.oswaldpitscheider.hivedirector.core.model.Queen(
            meta(), "BZ 7", 2025, true, false, de.oswaldpitscheider.hivedirector.core.model.QueenBreed.CARNICA, "Troiseck",
            de.oswaldpitscheider.hivedirector.core.model.QueenOrigin.BREEDER, de.oswaldpitscheider.hivedirector.core.model.QueenStatus.SOLD, day,
            colonyId, null, de.oswaldpitscheider.hivedirector.core.model.QueenFather.QUEEN, hiveId, null,
            de.oswaldpitscheider.hivedirector.core.model.QueenMating.INSEMINATION, null, day, "Notiz",
        )

        assertEquals(listOf("CARNICA", "BREEDER", "SOLD", "QUEEN", "INSEMINATION"), queen.toEntity(null).let { listOf(it.breed, it.origin, it.status, it.father, it.mating) })
        roundTrip(queen, de.oswaldpitscheider.hivedirector.core.model.Queen::toEntity, QueenEntity::toDomain)
        roundTrip(
            de.oswaldpitscheider.hivedirector.core.model.QueenAssignment(meta(), colonyId, hiveId, day, day.plusDays(3)),
            de.oswaldpitscheider.hivedirector.core.model.QueenAssignment::toEntity, QueenAssignmentEntity::toDomain,
        )
    }

    @Test
    fun `placement round trip`() {
        roundTrip(ColonyPlacement(meta(), colonyId, hiveId, day), ColonyPlacement::toEntity, ColonyPlacementEntity::toDomain)
        roundTrip(ColonyPlacement(meta(), colonyId, hiveId, day, day.plusDays(3)), ColonyPlacement::toEntity, ColonyPlacementEntity::toDomain)
    }

    @Test
    fun `inspection round trip stores scales as numbers and queen cells by code`() {
        val inspection = Inspection(
            meta(), colonyId, hiveId, day, Scale1to5(4), 7, true, true, false, true,
            QueenCells.SWARM, false, Scale1to5(2), "Ruhig",
        )

        assertEquals(4, inspection.toEntity(null).strength)
        assertEquals("SWARM", inspection.toEntity(null).queenCells)
        roundTrip(inspection, Inspection::toEntity, InspectionEntity::toDomain)
        roundTrip(Inspection(meta(), colonyId = colonyId, date = day), Inspection::toEntity, InspectionEntity::toDomain)
    }

    @Test
    fun `treatment round trip`() {
        roundTrip(Treatment(meta(), colonyId, day, day.plusDays(14), "Ameisensäure", "50 ml", 0, "Notiz"), Treatment::toEntity, TreatmentEntity::toDomain)
        roundTrip(Treatment(meta(), colonyId, day, product = "Oxalsäure", withdrawalDays = 7), Treatment::toEntity, TreatmentEntity::toDomain)
    }

    @Test
    fun `harvest round trip stores grams as a number`() {
        val entry = HarvestEntry(meta(), batchId, colonyId, Grams(12_500))

        assertEquals(12_500, entry.toEntity(null).amountGrams)
        roundTrip(entry, HarvestEntry::toEntity, HarvestEntryEntity::toDomain)
        roundTrip(HarvestEntry(meta(), batchId, amount = Grams(800)), HarvestEntry::toEntity, HarvestEntryEntity::toDomain)
        roundTrip(HarvestBatch(meta(), "2026-07-A", day, "Schleuder 1", "Blüte", "Notiz"), HarvestBatch::toEntity, HarvestBatchEntity::toDomain)
        roundTrip(HarvestBatch(meta(), "2026-07-B", day), HarvestBatch::toEntity, HarvestBatchEntity::toDomain)
    }

    @Test
    fun `task round trip`() {
        roundTrip(Task(meta(), colonyId, day, "Honigraum aufsetzen", "Notiz", at), Task::toEntity, TaskEntity::toDomain)
        roundTrip(Task(meta(), dueDate = day, title = "Wachs kaufen"), Task::toEntity, TaskEntity::toDomain)
    }

    @Test
    fun `an unknown code in the database is a programming error`() {
        val entity = Colony(meta(), "Linde").toEntity(null).copy(status = "HIBERNATING")

        assertThrows<IllegalStateException> { entity.toDomain() }
    }

    private fun <D, E> roundTrip(domain: D, toEntity: D.(Int?) -> E, toDomain: E.() -> D) {
        assertEquals(domain, domain.toEntity(3).toDomain())
    }
}
