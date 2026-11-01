package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration

@Database(
    entities = [
        ApiaryEntity::class,
        HiveEntity::class,
        ColonyEntity::class,
        ColonyPlacementEntity::class,
        InspectionEntity::class,
        TreatmentEntity::class,
        HarvestBatchEntity::class,
        HarvestEntryEntity::class,
        ReminderEntity::class,
    ],
    version = HiveDirectorDatabase.VERSION,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class HiveDirectorDatabase : RoomDatabase() {
    abstract fun apiaryDao(): ApiaryDao

    abstract fun hiveDao(): HiveDao

    abstract fun colonyDao(): ColonyDao

    abstract fun colonyPlacementDao(): ColonyPlacementDao

    abstract fun inspectionDao(): InspectionDao

    abstract fun treatmentDao(): TreatmentDao

    abstract fun reminderDao(): ReminderDao

    abstract fun harvestBatchDao(): HarvestBatchDao

    abstract fun harvestEntryDao(): HarvestEntryDao

    abstract fun syncDao(): SyncDao

    companion object {
        const val VERSION = 1

        /** Every schema change adds its migration here, with a test in MigrationTest. */
        val MIGRATIONS: Array<Migration> = emptyArray()
    }
}
