package de.oswaldpitscheider.hivedirector.core.data.sync

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.MetaColumns
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Reminder
import de.oswaldpitscheider.hivedirector.core.model.SyncedRecord
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncItem
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

/** All local records as the sync sees them, deleted ones with their content. */
data class LocalRecords(
    val items: List<SyncItem>,
    /** `syncedVersion` per record that was synced before. */
    val base: Map<UUID, Int>,
    /** `version` per record when it was read. */
    val versions: Map<UUID, Int>,
)

/** The local side of a sync run: every table, tombstones included. */
class RoomSyncStore @Inject constructor(private val db: HiveDirectorDatabase) {
    private val dao = db.syncDao()

    suspend fun read(): LocalRecords = db.withTransaction { rows() }.let { rows ->
        LocalRecords(
            items = rows.map { (record, _) -> SyncItem.Live(record) },
            base = rows.mapNotNull { (record, meta) -> meta.syncedVersion?.let { record.meta.id to it } }.toMap(),
            versions = rows.associate { (record, _) -> record.meta.id to record.meta.version },
        )
    }

    /**
     * Saves the merged [items] as synced and removes tombstones deleted before [purgeBefore], in one transaction.
     * A record changed on this device since [read] keeps its change; the next sync takes it along.
     * A tombstone without content (it came from the file for a record this device never had) is not stored.
     */
    suspend fun save(items: List<SyncItem>, readVersions: Map<UUID, Int>, purgeBefore: Instant) {
        db.withTransaction {
            val current = rows().associate { (record, _) -> record.meta.id to record.meta.version }
            val records = items.filterIsInstance<SyncItem.Live>().map { it.record }
                .filter { current[it.meta.id] == readVersions[it.meta.id] }
            dao.upsertApiaries(records.filterIsInstance<Apiary>().map { it.toEntity(it.meta.version) })
            dao.upsertHives(records.filterIsInstance<Hive>().map { it.toEntity(it.meta.version) })
            dao.upsertColonies(records.filterIsInstance<Colony>().map { it.toEntity(it.meta.version) })
            dao.upsertPlacements(records.filterIsInstance<ColonyPlacement>().map { it.toEntity(it.meta.version) })
            dao.upsertInspections(records.filterIsInstance<Inspection>().map { it.toEntity(it.meta.version) })
            dao.upsertTreatments(records.filterIsInstance<Treatment>().map { it.toEntity(it.meta.version) })
            dao.upsertHarvestBatches(records.filterIsInstance<HarvestBatch>().map { it.toEntity(it.meta.version) })
            dao.upsertHarvestEntries(records.filterIsInstance<HarvestEntry>().map { it.toEntity(it.meta.version) })
            dao.upsertReminders(records.filterIsInstance<Reminder>().map { it.toEntity(it.meta.version) })

            dao.purgeApiaries(purgeBefore)
            dao.purgeHives(purgeBefore)
            dao.purgeColonies(purgeBefore)
            dao.purgePlacements(purgeBefore)
            dao.purgeInspections(purgeBefore)
            dao.purgeTreatments(purgeBefore)
            dao.purgeHarvestBatches(purgeBefore)
            dao.purgeHarvestEntries(purgeBefore)
            dao.purgeReminders(purgeBefore)
        }
    }

    fun observeUnsynced(): Flow<Int> = dao.observeUnsynced()

    private suspend fun rows(): List<Pair<SyncedRecord, MetaColumns>> =
        dao.allApiaries().map { it.toDomain() to it.meta } +
            dao.allHives().map { it.toDomain() to it.meta } +
            dao.allColonies().map { it.toDomain() to it.meta } +
            dao.allPlacements().map { it.toDomain() to it.meta } +
            dao.allInspections().map { it.toDomain() to it.meta } +
            dao.allTreatments().map { it.toDomain() to it.meta } +
            dao.allHarvestBatches().map { it.toDomain() to it.meta } +
            dao.allHarvestEntries().map { it.toDomain() to it.meta } +
            dao.allReminders().map { it.toDomain() to it.meta }
}
