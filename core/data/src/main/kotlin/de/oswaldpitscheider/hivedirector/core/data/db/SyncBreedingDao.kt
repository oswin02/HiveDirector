package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Query
import androidx.room.Upsert
import java.time.Instant

/** The sync queries of the tables of one subject area; Breeding (ADR 0119). */
interface SyncBreedingDao {
    @Query("SELECT * FROM queen")
    suspend fun allQueens(): List<QueenEntity>

    @Upsert
    suspend fun upsertQueens(rows: List<QueenEntity>)

    @Query("DELETE FROM queen WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeQueens(before: Instant)

    @Query("SELECT * FROM queen_assignment")
    suspend fun allQueenAssignments(): List<QueenAssignmentEntity>

    @Upsert
    suspend fun upsertQueenAssignments(rows: List<QueenAssignmentEntity>)

    @Query("DELETE FROM queen_assignment WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeQueenAssignments(before: Instant)

    @Query("SELECT * FROM breeding_assessment")
    suspend fun allBreedingAssessments(): List<BreedingAssessmentEntity>

    @Upsert
    suspend fun upsertBreedingAssessments(rows: List<BreedingAssessmentEntity>)

    @Query("DELETE FROM breeding_assessment WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeBreedingAssessments(before: Instant)

    @Query("SELECT * FROM koerung_result")
    suspend fun allKoerungResults(): List<KoerungResultEntity>

    @Upsert
    suspend fun upsertKoerungResults(rows: List<KoerungResultEntity>)

    @Query("DELETE FROM koerung_result WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeKoerungResults(before: Instant)

    @Query("SELECT * FROM colony_formation")
    suspend fun allColonyFormations(): List<ColonyFormationEntity>

    @Upsert
    suspend fun upsertColonyFormations(rows: List<ColonyFormationEntity>)

    @Query("DELETE FROM colony_formation WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeColonyFormations(before: Instant)

    @Query("SELECT * FROM mating_station")
    suspend fun allMatingStations(): List<MatingStationEntity>

    @Upsert
    suspend fun upsertMatingStations(rows: List<MatingStationEntity>)

    @Query("DELETE FROM mating_station WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeMatingStations(before: Instant)

    @Query("SELECT * FROM rearing_series")
    suspend fun allRearingSeries(): List<RearingSeriesEntity>

    @Upsert
    suspend fun upsertRearingSeries(rows: List<RearingSeriesEntity>)

    @Query("DELETE FROM rearing_series WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeRearingSeries(before: Instant)

    @Query("SELECT * FROM rearing_cell")
    suspend fun allRearingCells(): List<RearingCellEntity>

    @Upsert
    suspend fun upsertRearingCells(rows: List<RearingCellEntity>)

    @Query("DELETE FROM rearing_cell WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeRearingCells(before: Instant)
}
