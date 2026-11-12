package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** Whole tables, tombstones included, for the sync run. The screens use the other DAOs. */
@Dao
interface SyncDao {
    /** The version of every record, to check cheaply which ones changed since a read. */
    @Query(
        "SELECT id, version FROM apiary UNION ALL SELECT id, version FROM hive UNION ALL SELECT id, version FROM colony " +
            "UNION ALL SELECT id, version FROM colony_placement UNION ALL SELECT id, version FROM inspection " +
            "UNION ALL SELECT id, version FROM treatment UNION ALL SELECT id, version FROM harvest_batch " +
            "UNION ALL SELECT id, version FROM harvest_entry UNION ALL SELECT id, version FROM task " +
            "UNION ALL SELECT id, version FROM person UNION ALL SELECT id, version FROM hive_stay " +
            "UNION ALL SELECT id, version FROM own_hive_type UNION ALL SELECT id, version FROM template " +
            "UNION ALL SELECT id, version FROM hive_type_setting UNION ALL SELECT id, version FROM harvest_removal " +
            "UNION ALL SELECT id, version FROM harvest_extraction UNION ALL SELECT id, version FROM harvest_container " +
            "UNION ALL SELECT id, version FROM container_type UNION ALL SELECT id, version FROM attachment " +
            "UNION ALL SELECT id, version FROM medicine_purchase",
    )
    suspend fun versions(): List<RecordVersion>

    @Query("SELECT * FROM apiary")
    suspend fun allApiaries(): List<ApiaryEntity>

    @Upsert
    suspend fun upsertApiaries(rows: List<ApiaryEntity>)

    @Query("DELETE FROM apiary WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeApiaries(before: Instant)

    @Query("SELECT * FROM hive")
    suspend fun allHives(): List<HiveEntity>

    @Upsert
    suspend fun upsertHives(rows: List<HiveEntity>)

    @Query("DELETE FROM hive WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHives(before: Instant)

    @Query("SELECT * FROM colony")
    suspend fun allColonies(): List<ColonyEntity>

    @Upsert
    suspend fun upsertColonies(rows: List<ColonyEntity>)

    @Query("DELETE FROM colony WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeColonies(before: Instant)

    @Query("SELECT * FROM colony_placement")
    suspend fun allPlacements(): List<ColonyPlacementEntity>

    @Upsert
    suspend fun upsertPlacements(rows: List<ColonyPlacementEntity>)

    @Query("DELETE FROM colony_placement WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgePlacements(before: Instant)

    @Query("SELECT * FROM inspection")
    suspend fun allInspections(): List<InspectionEntity>

    @Upsert
    suspend fun upsertInspections(rows: List<InspectionEntity>)

    @Query("DELETE FROM inspection WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeInspections(before: Instant)

    @Query("SELECT * FROM treatment")
    suspend fun allTreatments(): List<TreatmentEntity>

    @Upsert
    suspend fun upsertTreatments(rows: List<TreatmentEntity>)

    @Query("DELETE FROM treatment WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeTreatments(before: Instant)

    @Query("SELECT * FROM harvest_batch")
    suspend fun allHarvestBatches(): List<HarvestBatchEntity>

    @Upsert
    suspend fun upsertHarvestBatches(rows: List<HarvestBatchEntity>)

    @Query("DELETE FROM harvest_batch WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestBatches(before: Instant)

    @Query("SELECT * FROM harvest_entry")
    suspend fun allHarvestEntries(): List<HarvestEntryEntity>

    @Upsert
    suspend fun upsertHarvestEntries(rows: List<HarvestEntryEntity>)

    @Query("DELETE FROM harvest_entry WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestEntries(before: Instant)

    @Query("SELECT * FROM task")
    suspend fun allTasks(): List<TaskEntity>

    @Upsert
    suspend fun upsertTasks(rows: List<TaskEntity>)

    @Query("DELETE FROM task WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeTasks(before: Instant)

    @Query("SELECT * FROM hive_stay")
    suspend fun allStays(): List<HiveStayEntity>

    @Upsert
    suspend fun upsertStays(rows: List<HiveStayEntity>)

    @Query("DELETE FROM hive_stay WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeStays(before: Instant)

    @Query("SELECT * FROM person")
    suspend fun allPersons(): List<PersonEntity>

    @Upsert
    suspend fun upsertPersons(rows: List<PersonEntity>)

    @Query("DELETE FROM person WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgePersons(before: Instant)

    @Query("SELECT * FROM own_hive_type")
    suspend fun allOwnHiveTypes(): List<OwnHiveTypeEntity>

    @Upsert
    suspend fun upsertOwnHiveTypes(rows: List<OwnHiveTypeEntity>)

    @Query("DELETE FROM own_hive_type WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeOwnHiveTypes(before: Instant)

    @Query("SELECT * FROM harvest_container")
    suspend fun allHarvestContainers(): List<HarvestContainerEntity>

    @Upsert
    suspend fun upsertHarvestContainers(rows: List<HarvestContainerEntity>)

    @Query("DELETE FROM harvest_container WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestContainers(before: Instant)

    @Query("SELECT * FROM container_type")
    suspend fun allContainerTypes(): List<ContainerTypeEntity>

    @Upsert
    suspend fun upsertContainerTypes(rows: List<ContainerTypeEntity>)

    @Query("DELETE FROM container_type WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeContainerTypes(before: Instant)

    @Query("SELECT * FROM attachment")
    suspend fun allAttachments(): List<AttachmentEntity>

    @Upsert
    suspend fun upsertAttachments(rows: List<AttachmentEntity>)

    @Query("DELETE FROM attachment WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeAttachments(before: Instant)

    @Query("SELECT * FROM medicine_purchase")
    suspend fun allMedicinePurchases(): List<MedicinePurchaseEntity>

    @Upsert
    suspend fun upsertMedicinePurchases(rows: List<MedicinePurchaseEntity>)

    @Query("DELETE FROM medicine_purchase WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeMedicinePurchases(before: Instant)

    @Query("SELECT * FROM harvest_extraction")
    suspend fun allHarvestExtractions(): List<HarvestExtractionEntity>

    @Upsert
    suspend fun upsertHarvestExtractions(rows: List<HarvestExtractionEntity>)

    @Query("DELETE FROM harvest_extraction WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestExtractions(before: Instant)

    @Query("SELECT * FROM harvest_removal")
    suspend fun allHarvestRemovals(): List<HarvestRemovalEntity>

    @Upsert
    suspend fun upsertHarvestRemovals(rows: List<HarvestRemovalEntity>)

    @Query("DELETE FROM harvest_removal WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestRemovals(before: Instant)

    @Query("SELECT * FROM hive_type_setting")
    suspend fun allHiveTypeSettings(): List<HiveTypeSettingEntity>

    @Upsert
    suspend fun upsertHiveTypeSettings(rows: List<HiveTypeSettingEntity>)

    @Query("DELETE FROM hive_type_setting WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHiveTypeSettings(before: Instant)

    @Query("SELECT * FROM template")
    suspend fun allTemplates(): List<TemplateEntity>

    @Upsert
    suspend fun upsertTemplates(rows: List<TemplateEntity>)

    @Query("DELETE FROM template WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeTemplates(before: Instant)

    /** Records changed since the last sync, or never synced (SY-04). */
    @Query(UNSYNCED_COUNT)
    fun observeUnsynced(): Flow<Int>

    /** ADR 0039: the same count once, for the start of a sync run. */
    @Query(UNSYNCED_COUNT)
    suspend fun unsyncedCount(): Int
}

private const val UNSYNCED = "syncedVersion IS NULL OR syncedVersion != version"

private const val UNSYNCED_COUNT = "SELECT " +
    "(SELECT COUNT(*) FROM apiary WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM hive WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM colony WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM colony_placement WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM inspection WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM treatment WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM harvest_batch WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM harvest_entry WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM task WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM person WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM hive_stay WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM own_hive_type WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM template WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM hive_type_setting WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM harvest_removal WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM harvest_extraction WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM harvest_container WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM container_type WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM attachment WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM medicine_purchase WHERE " + UNSYNCED + ")"

/** A record's id and version (LO-02). */
data class RecordVersion(val id: java.util.UUID, val version: Int)
