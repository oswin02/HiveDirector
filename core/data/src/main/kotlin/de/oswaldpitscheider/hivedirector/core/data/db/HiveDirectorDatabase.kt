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
        TaskEntity::class,
        PersonEntity::class,
        HiveStayEntity::class,
        OwnHiveTypeEntity::class,
        TemplateEntity::class,
        HiveTypeSettingEntity::class,
        HarvestRemovalEntity::class,
        HarvestExtractionEntity::class,
        HarvestContainerEntity::class,
        ContainerTypeEntity::class,
        AttachmentEntity::class,
        MedicinePurchaseEntity::class,
        VehicleEntity::class,
        TimeEntryEntity::class,
        TripEntity::class,
        HarvestAnalysisEntity::class,
        HarvestFillingEntity::class,
        HarvestLiquefactionEntity::class,
        HarvestCleaningEntity::class,
        ContactEntity::class,
        StockItemEntity::class,
        StockBookingEntity::class,
        BookingEntity::class,
        BookingSubcategoryEntity::class,
        ProductEntity::class,
        CustomerEntity::class,
        SaleEntity::class,
        SaleLineEntity::class,
        HoneyCorrectionEntity::class,
        QueenEntity::class,
        QueenAssignmentEntity::class,
        NeedleTestEntity::class,
        SugarTestEntity::class,
        BreedingAssessmentEntity::class,
        KoerungResultEntity::class,
        ColonyFormationEntity::class,
        CombChangeEntity::class,
        FeedingEntity::class,
        CalendarEventEntity::class,
        MatingStationEntity::class,
        RearingSeriesEntity::class,
        RearingCellEntity::class,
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

    abstract fun taskDao(): TaskDao

    abstract fun personDao(): PersonDao

    abstract fun hiveStayDao(): HiveStayDao

    abstract fun ownHiveTypeDao(): OwnHiveTypeDao

    abstract fun templateDao(): TemplateDao

    abstract fun hiveTypeSettingDao(): HiveTypeSettingDao

    abstract fun harvestRemovalDao(): HarvestRemovalDao

    abstract fun harvestExtractionDao(): HarvestExtractionDao

    abstract fun harvestContainerDao(): HarvestContainerDao

    abstract fun containerTypeDao(): ContainerTypeDao

    abstract fun attachmentDao(): AttachmentDao

    abstract fun medicinePurchaseDao(): MedicinePurchaseDao

    abstract fun timeEntryDao(): TimeEntryDao

    abstract fun vehicleDao(): VehicleDao

    abstract fun contactDao(): ContactDao

    abstract fun stockDao(): StockDao

    abstract fun bookingDao(): BookingDao

    abstract fun salesDao(): SalesDao

    abstract fun tripDao(): TripDao

    abstract fun harvestBatchDao(): HarvestBatchDao

    abstract fun harvestEntryDao(): HarvestEntryDao

    abstract fun harvestAnalysisDao(): HarvestAnalysisDao

    abstract fun harvestFillingDao(): HarvestFillingDao

    abstract fun harvestLiquefactionDao(): HarvestLiquefactionDao

    abstract fun harvestCleaningDao(): HarvestCleaningDao

    abstract fun queenDao(): QueenDao
    abstract fun varroaTestDao(): VarroaTestDao
    abstract fun breedingAssessmentDao(): BreedingAssessmentDao
    abstract fun koerungResultDao(): KoerungResultDao
    abstract fun colonyFormationDao(): ColonyFormationDao
    abstract fun combChangeDao(): CombChangeDao
    abstract fun feedingDao(): FeedingDao
    abstract fun calendarEventDao(): CalendarEventDao
    abstract fun rearingDao(): RearingDao
    abstract fun matingStationDao(): MatingStationDao

    abstract fun syncDao(): SyncDao

    abstract fun viewDao(): ViewDao

    companion object {
        const val VERSION = 29

        /** Every migration from version 1, in order, as the builder of the database needs them (Migrations.kt). */
        val MIGRATIONS: Array<Migration> = SCHEMA_MIGRATIONS
    }
}
