package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Query
import androidx.room.Upsert
import java.time.Instant

/** The sync queries of the tables of one subject area; Hives (ADR 0119). */
interface SyncHivesDao {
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

    @Query("SELECT * FROM hive_stay")
    suspend fun allStays(): List<HiveStayEntity>

    @Upsert
    suspend fun upsertStays(rows: List<HiveStayEntity>)

    @Query("DELETE FROM hive_stay WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeStays(before: Instant)

    @Query("SELECT * FROM own_hive_type")
    suspend fun allOwnHiveTypes(): List<OwnHiveTypeEntity>

    @Upsert
    suspend fun upsertOwnHiveTypes(rows: List<OwnHiveTypeEntity>)

    @Query("DELETE FROM own_hive_type WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeOwnHiveTypes(before: Instant)

    @Query("SELECT * FROM hive_type_setting")
    suspend fun allHiveTypeSettings(): List<HiveTypeSettingEntity>

    @Upsert
    suspend fun upsertHiveTypeSettings(rows: List<HiveTypeSettingEntity>)

    @Query("DELETE FROM hive_type_setting WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHiveTypeSettings(before: Instant)

    @Query("SELECT * FROM contact")
    suspend fun allContacts(): List<ContactEntity>

    @Upsert
    suspend fun upsertContacts(rows: List<ContactEntity>)

    @Query("DELETE FROM contact WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeContacts(before: Instant)
}
