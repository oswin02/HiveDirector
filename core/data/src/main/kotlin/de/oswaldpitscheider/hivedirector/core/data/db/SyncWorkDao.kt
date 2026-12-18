package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Query
import androidx.room.Upsert
import java.time.Instant

/** The sync queries of the tables of one subject area; Work (ADR 0119). */
interface SyncWorkDao {
    @Query("SELECT * FROM person")
    suspend fun allPersons(): List<PersonEntity>

    @Upsert
    suspend fun upsertPersons(rows: List<PersonEntity>)

    @Query("DELETE FROM person WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgePersons(before: Instant)

    @Query("SELECT * FROM vehicle")
    suspend fun allVehicles(): List<VehicleEntity>

    @Upsert
    suspend fun upsertVehicles(rows: List<VehicleEntity>)

    @Query("DELETE FROM vehicle WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeVehicles(before: Instant)

    @Query("SELECT * FROM time_entry")
    suspend fun allTimeEntries(): List<TimeEntryEntity>

    @Upsert
    suspend fun upsertTimeEntries(rows: List<TimeEntryEntity>)

    @Query("DELETE FROM time_entry WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeTimeEntries(before: Instant)

    @Query("SELECT * FROM trip")
    suspend fun allTrips(): List<TripEntity>

    @Upsert
    suspend fun upsertTrips(rows: List<TripEntity>)

    @Query("DELETE FROM trip WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeTrips(before: Instant)

    /**
     * BU-08, BU-19: removes the synced hours and trips of every person but [keep] (of all persons when null) from this
     * device only, without tombstones. The unsynced ones stay: no folder holds them yet.
     */
    @Query("DELETE FROM time_entry WHERE (:keep IS NULL OR personId != :keep) AND syncedVersion = version")
    suspend fun removeSyncedTimeEntriesExcept(keep: java.util.UUID?)

    @Query("DELETE FROM trip WHERE (:keep IS NULL OR personId != :keep) AND syncedVersion = version")
    suspend fun removeSyncedTripsExcept(keep: java.util.UUID?)

    /** BU-19: the hours and trips of every person but [keep] that are not synced yet. */
    @Query(
        "SELECT (SELECT COUNT(*) FROM time_entry WHERE (:keep IS NULL OR personId != :keep) AND (syncedVersion IS NULL OR syncedVersion != version)) + " +
            "(SELECT COUNT(*) FROM trip WHERE (:keep IS NULL OR personId != :keep) AND (syncedVersion IS NULL OR syncedVersion != version))",
    )
    suspend fun unsyncedPersonalExcept(keep: java.util.UUID?): Int
}
