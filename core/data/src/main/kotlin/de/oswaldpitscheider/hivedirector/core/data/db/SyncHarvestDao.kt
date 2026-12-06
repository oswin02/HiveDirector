package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Query
import androidx.room.Upsert
import java.time.Instant

/** The sync queries of the tables of one subject area; Harvest (ADR 0119). */
interface SyncHarvestDao {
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

    @Query("SELECT * FROM harvest_analysis")
    suspend fun allHarvestAnalyses(): List<HarvestAnalysisEntity>

    @Upsert
    suspend fun upsertHarvestAnalyses(rows: List<HarvestAnalysisEntity>)

    @Query("DELETE FROM harvest_analysis WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestAnalyses(before: Instant)

    @Query("SELECT * FROM harvest_filling")
    suspend fun allHarvestFillings(): List<HarvestFillingEntity>

    @Upsert
    suspend fun upsertHarvestFillings(rows: List<HarvestFillingEntity>)

    @Query("DELETE FROM harvest_filling WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestFillings(before: Instant)

    @Query("SELECT * FROM harvest_liquefaction")
    suspend fun allHarvestLiquefactions(): List<HarvestLiquefactionEntity>

    @Upsert
    suspend fun upsertHarvestLiquefactions(rows: List<HarvestLiquefactionEntity>)

    @Query("DELETE FROM harvest_liquefaction WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestLiquefactions(before: Instant)

    @Query("SELECT * FROM harvest_cleaning")
    suspend fun allHarvestCleanings(): List<HarvestCleaningEntity>

    @Upsert
    suspend fun upsertHarvestCleanings(rows: List<HarvestCleaningEntity>)

    @Query("DELETE FROM harvest_cleaning WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestCleanings(before: Instant)

    @Query("SELECT * FROM honey_correction")
    suspend fun allHoneyCorrections(): List<HoneyCorrectionEntity>

    @Upsert
    suspend fun upsertHoneyCorrections(rows: List<HoneyCorrectionEntity>)

    @Query("DELETE FROM honey_correction WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHoneyCorrections(before: Instant)
}
