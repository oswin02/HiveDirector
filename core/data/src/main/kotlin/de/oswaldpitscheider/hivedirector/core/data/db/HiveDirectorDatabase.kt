package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveStays
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveTypePrefixes
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import java.util.UUID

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

    abstract fun syncDao(): SyncDao

    abstract fun viewDao(): ViewDao

    companion object {
        const val VERSION = 27

        /** LO-08: a colony's name becomes optional. SQLite cannot drop NOT NULL, so the table is rebuilt. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE `colony_new` (`name` TEXT, `origin` TEXT, `originNotes` TEXT, `queenYear` INTEGER, " +
                        "`queenMarked` INTEGER, `queenNotes` TEXT, `status` TEXT NOT NULL, `inspectionIntervalDays` INTEGER, " +
                        "`notes` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "`updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("INSERT INTO `colony_new` SELECT * FROM `colony`")
                db.execSQL("DROP TABLE `colony`")
                db.execSQL("ALTER TABLE `colony_new` RENAME TO `colony`")
            }
        }

        /** WA-01 to WA-03: reminders become tasks with an apiary and a person; persons; the person of inspections and treatments. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `reminder` RENAME TO `task`")
                db.execSQL("DROP INDEX IF EXISTS `index_reminder_colonyId`")
                db.execSQL("ALTER TABLE `task` ADD COLUMN `apiaryId` TEXT")
                db.execSQL("ALTER TABLE `task` ADD COLUMN `personId` TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_task_colonyId` ON `task` (`colonyId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_task_apiaryId` ON `task` (`apiaryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_task_personId` ON `task` (`personId`)")
                db.execSQL("ALTER TABLE `inspection` ADD COLUMN `personId` TEXT")
                db.execSQL("ALTER TABLE `treatment` ADD COLUMN `personId` TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_inspection_personId` ON `inspection` (`personId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_treatment_personId` ON `treatment` (`personId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `person` (`name` TEXT NOT NULL, `active` INTEGER NOT NULL, `id` TEXT NOT NULL, " +
                        "`version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, " +
                        "`syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
            }
        }

        /**
         * WA-11: the apiary of each live hive becomes an open stay from the day of its last change, with the id the
         * sync upgrade gives it too; the hive table loses `apiaryId` (rebuilt, as SQLite cannot drop a column).
         */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `hive_stay` (`hiveId` TEXT NOT NULL, `apiaryId` TEXT NOT NULL, `fromDate` TEXT NOT NULL, " +
                        "`toDate` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "`updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_hive_stay_hiveId` ON `hive_stay` (`hiveId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_hive_stay_apiaryId` ON `hive_stay` (`apiaryId`)")
                db.query("SELECT id, apiaryId, updatedAt, updatedBy FROM hive WHERE apiaryId IS NOT NULL AND deletedAt IS NULL").use { rows ->
                    while (rows.moveToNext()) {
                        val hiveId = rows.getString(0)
                        val from = Instant.ofEpochMilli(rows.getLong(2)).atZone(ZoneOffset.UTC).toLocalDate()
                        db.execSQL(
                            "INSERT INTO hive_stay (hiveId, apiaryId, fromDate, toDate, id, version, updatedAt, updatedBy) " +
                                "VALUES (?, ?, ?, NULL, ?, 1, ?, ?)",
                            arrayOf<Any>(hiveId, rows.getString(1), from.toString(), HiveStays.convertedStayId(UUID.fromString(hiveId)).toString(), rows.getLong(2), rows.getString(3)),
                        )
                    }
                }
                db.execSQL(
                    "CREATE TABLE `hive_new` (`number` TEXT NOT NULL, `name` TEXT, `status` TEXT NOT NULL, `notes` TEXT, `id` TEXT NOT NULL, " +
                        "`version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, " +
                        "`syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "INSERT INTO `hive_new` SELECT number, name, status, notes, id, version, updatedAt, updatedBy, deletedAt, syncedVersion FROM `hive`",
                )
                db.execSQL("DROP TABLE `hive`")
                db.execSQL("ALTER TABLE `hive_new` RENAME TO `hive`")
            }
        }

        /** HT-01, HT-04: hives get a type, all of them empty; the own hive types of the operation. */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `hive` ADD COLUMN `type` TEXT")
                db.execSQL("ALTER TABLE `hive` ADD COLUMN `ownTypeId` TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `own_hive_type` (`name` TEXT NOT NULL, `colour` TEXT NOT NULL, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
            }
        }

        /** TP-01: the templates. */
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `template` (`kind` TEXT NOT NULL, `name` TEXT NOT NULL, `position` INTEGER NOT NULL, " +
                        "`quickAction` INTEGER NOT NULL, `product` TEXT, `dose` TEXT, `lengthDays` INTEGER, `withdrawalDays` INTEGER, " +
                        "`title` TEXT, `dueInDays` INTEGER, `personId` TEXT, `strength` INTEGER, `broodFrames` INTEGER, `eggsSeen` INTEGER, " +
                        "`openBroodSeen` INTEGER, `cappedBroodSeen` INTEGER, `queenSeen` INTEGER, `queenCells` TEXT, " +
                        "`queenlessSuspected` INTEGER, `foodStores` INTEGER, `notes` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
            }
        }

        /** HT-11, HT-12, HV-20: the settings of the predefined hive types, and removal and comb weight of the own ones. */
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `own_hive_type` ADD COLUMN `removalAllowed` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `own_hive_type` ADD COLUMN `combWeightGrams` INTEGER")
                db.execSQL("ALTER TABLE `harvest_batch` ADD COLUMN `containerId` TEXT")
                db.execSQL("ALTER TABLE `harvest_batch` ADD COLUMN `emptiedOn` TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `harvest_container` (`name` TEXT NOT NULL, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `hive_type_setting` (`code` TEXT NOT NULL, `name` TEXT, `colour` TEXT, `removalAllowed` INTEGER, " +
                        "`combWeightGrams` INTEGER, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "`updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `harvest_removal` (`colonyId` TEXT NOT NULL, `date` TEXT NOT NULL, `combs` INTEGER, " +
                        "`amountGrams` INTEGER, `amountEntered` INTEGER NOT NULL, `honeyType` TEXT, `personId` TEXT, `extractionId` TEXT, " +
                        "`id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, " +
                        "`deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `harvest_extraction` (`batchId` TEXT NOT NULL, `date` TEXT NOT NULL, `personId` TEXT, " +
                        "`amountGrams` INTEGER NOT NULL, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "`updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
            }
        }

        /**
         * HT-13, HT-14, HV-28, HV-29: label size and prefix of the types, the container types; own types get a prefix
         * from their name. ADR 0017: the reference columns since version 5 get the indices they missed.
         */
        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `own_hive_type` ADD COLUMN `prefix` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `own_hive_type` ADD COLUMN `labelWidthMm` INTEGER")
                db.execSQL("ALTER TABLE `own_hive_type` ADD COLUMN `labelHeightMm` INTEGER")
                // Kotlin capitals, because SQLite's UPPER changes ASCII letters only.
                val names = db.query("SELECT id, name FROM own_hive_type").use { cursor ->
                    buildList { while (cursor.moveToNext()) add(cursor.getString(0) to cursor.getString(1)) }
                }
                names.forEach { (id, name) -> db.execSQL("UPDATE `own_hive_type` SET `prefix` = ? WHERE `id` = ?", arrayOf(HiveTypePrefixes.suggest(name), id)) }
                db.execSQL("ALTER TABLE `hive_type_setting` ADD COLUMN `prefix` TEXT")
                db.execSQL("ALTER TABLE `hive_type_setting` ADD COLUMN `labelWidthMm` INTEGER")
                db.execSQL("ALTER TABLE `hive_type_setting` ADD COLUMN `labelHeightMm` INTEGER")
                db.execSQL("ALTER TABLE `harvest_container` ADD COLUMN `typeId` TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `container_type` (`name` TEXT NOT NULL, `prefix` TEXT NOT NULL, `labelWidthMm` INTEGER, " +
                        "`labelHeightMm` INTEGER, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "`updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                listOf(
                    "hive" to "ownTypeId", "harvest_batch" to "containerId", "harvest_container" to "typeId",
                    "harvest_extraction" to "batchId", "harvest_extraction" to "personId", "harvest_removal" to "colonyId",
                    "harvest_removal" to "personId", "harvest_removal" to "extractionId", "template" to "personId",
                ).forEach { (table, column) -> db.execSQL("CREATE INDEX IF NOT EXISTS `index_${table}_$column` ON `$table` (`$column`)") }
            }
        }

        /** HV-30: a task can name a honey container. */
        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `task` ADD COLUMN `containerId` TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_task_containerId` ON `task` (`containerId`)")
            }
        }

        /** AT-01, TR-01, TR-03: attachments and medicine purchases; a treatment can name a purchase. */
        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `treatment` ADD COLUMN `purchaseId` TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_treatment_purchaseId` ON `treatment` (`purchaseId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `attachment` (`inspectionId` TEXT, `purchaseId` TEXT, `kind` TEXT NOT NULL, `hash` TEXT NOT NULL, " +
                        "`mimeType` TEXT NOT NULL, `sizeBytes` INTEGER NOT NULL, `fileName` TEXT, `position` INTEGER NOT NULL, `id` TEXT NOT NULL, " +
                        "`version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, " +
                        "`syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attachment_inspectionId` ON `attachment` (`inspectionId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attachment_purchaseId` ON `attachment` (`purchaseId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `medicine_purchase` (`product` TEXT NOT NULL, `activeIngredient` TEXT, `batchNumber` TEXT, " +
                        "`purchasedOn` TEXT NOT NULL, `supplier` TEXT, `quantity` TEXT, `notes` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
            }
        }

        /** BU-04, BU-09: vehicles in the beekeeping file, time entries and trips in the files of the persons. */
        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `vehicle` (`name` TEXT NOT NULL, `plate` TEXT, `active` INTEGER NOT NULL, `id` TEXT NOT NULL, " +
                        "`version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, " +
                        "`syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `time_entry` (`personId` TEXT NOT NULL, `date` TEXT NOT NULL, `durationMinutes` INTEGER NOT NULL, " +
                        "`activity` TEXT NOT NULL, `apiaryId` TEXT, `colonyId` TEXT, `notes` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_time_entry_personId` ON `time_entry` (`personId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_time_entry_date` ON `time_entry` (`date`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `trip` (`personId` TEXT NOT NULL, `vehicleId` TEXT NOT NULL, `date` TEXT NOT NULL, " +
                        "`distanceKm` INTEGER NOT NULL, `startKm` INTEGER, `endKm` INTEGER, `fromApiaryId` TEXT, `fromText` TEXT, `toApiaryId` TEXT, " +
                        "`toText` TEXT, `purpose` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "`updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trip_personId` ON `trip` (`personId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trip_vehicleId` ON `trip` (`vehicleId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trip_date` ON `trip` (`date`)")
            }
        }

        /** HQ-01, HQ-03, HQ-06, HQ-07, HQ-09, HQ-17: the quality class and mark of a batch, the water content of an extraction, the analyses with their lab reports, the fillings, the re-liquefyings and the cleanings. */
        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `harvest_batch` ADD COLUMN `qualityClass` TEXT")
                db.execSQL("ALTER TABLE `harvest_batch` ADD COLUMN `qualityMark` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `harvest_extraction` ADD COLUMN `waterMilli` INTEGER")
                db.execSQL("ALTER TABLE `attachment` ADD COLUMN `analysisId` TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attachment_analysisId` ON `attachment` (`analysisId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `harvest_analysis` (`batchId` TEXT NOT NULL, `date` TEXT NOT NULL, `lab` TEXT, `waterMilli` INTEGER, " +
                        "`hmfMilli` INTEGER, `diastaseMilli` INTEGER, `sugarSumMilli` INTEGER, `sucroseMilli` INTEGER, `insolubleMilli` INTEGER, " +
                        "`freeAcidsMilli` INTEGER, `conductivityMilli` INTEGER, `notes` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_harvest_analysis_batchId` ON `harvest_analysis` (`batchId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `harvest_filling` (`batchId` TEXT NOT NULL, `date` TEXT NOT NULL, `jars` INTEGER NOT NULL, " +
                        "`labelFrom` INTEGER, `labelTo` INTEGER, `jarGrams` INTEGER, `notes` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_harvest_filling_batchId` ON `harvest_filling` (`batchId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `harvest_liquefaction` (`batchId` TEXT NOT NULL, `date` TEXT NOT NULL, `honeyCelsius` INTEGER NOT NULL, " +
                        "`device` TEXT, `deviceCelsius` INTEGER, `notes` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_harvest_liquefaction_batchId` ON `harvest_liquefaction` (`batchId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `harvest_cleaning` (`date` TEXT NOT NULL, `cleaned` TEXT NOT NULL, `checked` TEXT NOT NULL, `agent` TEXT, " +
                        "`personId` TEXT, `notes` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "`updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_harvest_cleaning_date` ON `harvest_cleaning` (`date`)")
            }
        }

        /** AC-05, AC-13: the contacts of the apiaries; existing apiaries have no contact. */
        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `apiary` ADD COLUMN `contactId` TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_apiary_contactId` ON `apiary` (`contactId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `contact` (`name` TEXT NOT NULL, `phone` TEXT NOT NULL, `notes` TEXT, `id` TEXT NOT NULL, " +
                        "`version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, " +
                        "`syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
            }
        }

        /** ST-13, MO-11, SA-14: the stock, the business records, the items of a filling and the booking of a receipt (ADR 0076). */
        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `harvest_filling` ADD COLUMN `jarItemId` TEXT")
                db.execSQL("ALTER TABLE `harvest_filling` ADD COLUMN `lidItemId` TEXT")
                db.execSQL("ALTER TABLE `harvest_filling` ADD COLUMN `labelItemId` TEXT")
                db.execSQL("ALTER TABLE `attachment` ADD COLUMN `bookingId` TEXT")
                db.execSQL("CREATE TABLE IF NOT EXISTS `stock_item` (`name` TEXT NOT NULL, `kind` TEXT NOT NULL, `unit` TEXT NOT NULL, `minimumMilli` INTEGER, `place` TEXT, `active` INTEGER NOT NULL, `notes` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `stock_booking` (`itemId` TEXT NOT NULL, `date` TEXT NOT NULL, `quantityMilli` INTEGER NOT NULL, `reason` TEXT NOT NULL, `notes` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `booking` (`type` TEXT NOT NULL, `date` TEXT NOT NULL, `category` TEXT NOT NULL, `subcategoryId` TEXT, `amountCents` INTEGER NOT NULL, `vatPermille` INTEGER, `description` TEXT, `stockBookingId` TEXT, `notes` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `booking_subcategory` (`category` TEXT NOT NULL, `name` TEXT NOT NULL, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `product` (`name` TEXT NOT NULL, `honeyType` TEXT, `jarGrams` INTEGER, `consumerPriceCents` INTEGER NOT NULL, `retailerPriceCents` INTEGER, `active` INTEGER NOT NULL, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `customer` (`name` TEXT NOT NULL, `retailer` INTEGER NOT NULL, `phone` TEXT, `address` TEXT, `notes` TEXT, `active` INTEGER NOT NULL, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `sale` (`date` TEXT NOT NULL, `customerId` TEXT, `notes` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `sale_line` (`saleId` TEXT NOT NULL, `productId` TEXT NOT NULL, `batchId` TEXT NOT NULL, `jarGrams` INTEGER, `jars` INTEGER, `grams` INTEGER, `unitPriceCents` INTEGER NOT NULL, `vatPermille` INTEGER, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `honey_correction` (`batchId` TEXT NOT NULL, `date` TEXT NOT NULL, `jarGrams` INTEGER, `jars` INTEGER, `grams` INTEGER, `reason` TEXT NOT NULL, `notes` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_harvest_filling_jarItemId` ON `harvest_filling` (`jarItemId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_harvest_filling_lidItemId` ON `harvest_filling` (`lidItemId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_harvest_filling_labelItemId` ON `harvest_filling` (`labelItemId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attachment_bookingId` ON `attachment` (`bookingId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_stock_booking_itemId` ON `stock_booking` (`itemId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_booking_subcategoryId` ON `booking` (`subcategoryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sale_customerId` ON `sale` (`customerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sale_line_saleId` ON `sale_line` (`saleId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sale_line_productId` ON `sale_line` (`productId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sale_line_batchId` ON `sale_line` (`batchId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_honey_correction_batchId` ON `honey_correction` (`batchId`)")
            }
        }

        /**
         * QN-15: the queen columns of each live colony become a queen with an open assignment, with ids derived from the
         * colony (ADR 0072), and the colony table is rebuilt without them.
         */
        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `queen` (`studbookNumber` TEXT, `year` INTEGER, `marked` INTEGER, `clipped` INTEGER, `breed` TEXT, " +
                        "`line` TEXT, `origin` TEXT, `status` TEXT NOT NULL, `statusDate` TEXT, `motherId` TEXT, `motherText` TEXT, `father` TEXT, " +
                        "`fatherQueenId` TEXT, `fatherText` TEXT, `mating` TEXT, `matingPlace` TEXT, `matingDate` TEXT, `notes` TEXT, " +
                        "`id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, " +
                        "`syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_queen_motherId` ON `queen` (`motherId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_queen_fatherQueenId` ON `queen` (`fatherQueenId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `queen_assignment` (`colonyId` TEXT NOT NULL, `queenId` TEXT NOT NULL, `fromDate` TEXT NOT NULL, " +
                        "`toDate` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, " +
                        "`deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_queen_assignment_colonyId` ON `queen_assignment` (`colonyId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_queen_assignment_queenId` ON `queen_assignment` (`queenId`)")
                val sql = "SELECT id, queenYear, queenMarked, queenNotes, updatedAt, updatedBy FROM colony WHERE deletedAt IS NULL " +
                    "AND (queenYear IS NOT NULL OR queenMarked IS NOT NULL OR queenNotes IS NOT NULL)"
                db.query(sql).use { rows ->
                    while (rows.moveToNext()) {
                        val colonyId = rows.getString(0)
                        val starts = db.query(
                            "SELECT fromDate FROM colony_placement WHERE colonyId = ? AND deletedAt IS NULL",
                            arrayOf<Any>(colonyId),
                        ).use { p -> buildList { while (p.moveToNext()) add(LocalDate.parse(p.getString(0))) } }
                        val (queen, assignment) = Queens.takenOver(
                            colonyId = UUID.fromString(colonyId),
                            year = if (rows.isNull(1)) null else rows.getInt(1),
                            marked = if (rows.isNull(2)) null else rows.getInt(2) != 0,
                            notes = rows.getString(3),
                            updatedAt = Instant.ofEpochMilli(rows.getLong(4)),
                            updatedBy = UUID.fromString(rows.getString(5)),
                            placementStarts = starts,
                        ) ?: continue
                        db.execSQL(
                            "INSERT INTO queen (year, marked, notes, status, id, version, updatedAt, updatedBy) VALUES (?, ?, ?, ?, ?, 1, ?, ?)",
                            arrayOf<Any?>(
                                queen.year, queen.marked?.let { if (it) 1 else 0 }, queen.notes, queen.status.code, queen.meta.id.toString(),
                                queen.meta.updatedAt.toEpochMilli(), queen.meta.updatedBy.toString(),
                            ),
                        )
                        db.execSQL(
                            "INSERT INTO queen_assignment (colonyId, queenId, fromDate, id, version, updatedAt, updatedBy) VALUES (?, ?, ?, ?, 1, ?, ?)",
                            arrayOf<Any>(
                                colonyId, queen.meta.id.toString(), assignment.from.toString(), assignment.meta.id.toString(),
                                assignment.meta.updatedAt.toEpochMilli(), assignment.meta.updatedBy.toString(),
                            ),
                        )
                    }
                }
                db.execSQL(
                    "CREATE TABLE `colony_new` (`name` TEXT, `origin` TEXT, `originNotes` TEXT, `status` TEXT NOT NULL, `inspectionIntervalDays` INTEGER, " +
                        "`notes` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, " +
                        "`deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "INSERT INTO `colony_new` SELECT name, origin, originNotes, status, inspectionIntervalDays, notes, id, version, updatedAt, " +
                        "updatedBy, deletedAt, syncedVersion FROM `colony`",
                )
                db.execSQL("DROP TABLE `colony`")
                db.execSQL("ALTER TABLE `colony_new` RENAME TO `colony`")
            }
        }

        /** Every schema change adds its migration here, with a test in MigrationTest. */
        /** BT-09 to BT-12: the two tests, empty, and the exclusion of the colony. */
        private val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `colony` ADD COLUMN `breedingExclusion` TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `needle_test` (`colonyId` TEXT NOT NULL, `date` TEXT NOT NULL, `cellsTested` INTEGER NOT NULL, " +
                        "`cellsCleared` INTEGER NOT NULL, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "`updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_needle_test_colonyId` ON `needle_test` (`colonyId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `sugar_test` (`colonyId` TEXT NOT NULL, `date` TEXT NOT NULL, `grossWeightTenths` INTEGER NOT NULL, " +
                        "`emptyWeightTenths` INTEGER NOT NULL, `mites` INTEGER NOT NULL, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sugar_test_colonyId` ON `sugar_test` (`colonyId`)")
            }
        }

        /** BT-01, BT-03: the breeding traits of inspections and of their templates, empty. */
        private val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("inspection", "template").forEach { table ->
                    listOf("gentleness", "calmness", "swarmTendency").forEach { column -> db.execSQL("ALTER TABLE `$table` ADD COLUMN `$column` INTEGER") }
                }
            }
        }

        /** BT-06: the yearly breeding assessments, empty. */
        private val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `breeding_assessment` (`colonyId` TEXT NOT NULL, `year` INTEGER NOT NULL, `springDevelopment` INTEGER, " +
                        "`earlyFlowStrength` INTEGER, `winteringIn` INTEGER, `winteringOut` INTEGER, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_breeding_assessment_colonyId` ON `breeding_assessment` (`colonyId`)")
            }
        }

        private val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `koerung_result` (`queenId` TEXT NOT NULL, `date` TEXT NOT NULL, `kind` TEXT NOT NULL, " +
                        "`workers` INTEGER, `drones` INTEGER, `cubitalIndexHundredths` INTEGER, `hantelIndexHundredths` INTEGER, `discoidalShiftHundredths` INTEGER, " +
                        "`counts` TEXT NOT NULL, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, " +
                        "`deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_koerung_result_queenId` ON `koerung_result` (`queenId`)")
            }
        }

        private val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `attachment` ADD COLUMN `koerungId` TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attachment_koerungId` ON `attachment` (`koerungId`)")
            }
        }

        private val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `colony_formation` (`colonyId` TEXT NOT NULL, `kind` TEXT NOT NULL, `date` TEXT NOT NULL, `motherColonyId` TEXT, " +
                        "`broodFrames` INTEGER, `foodFrames` INTEGER, `queenGiven` TEXT NOT NULL, `queenId` TEXT, `source` TEXT, `notes` TEXT, `id` TEXT NOT NULL, " +
                        "`version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_colony_formation_colonyId` ON `colony_formation` (`colonyId`)")
            }
        }

        /** IN-14, TP-04: the combs given and taken of inspections and of their templates, empty. */
        private val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("inspection", "template").forEach { table ->
                    listOf("combsChange", "foundationChange", "broodCombsChange", "foodCombsChange").forEach { column ->
                        db.execSQL("ALTER TABLE `$table` ADD COLUMN `$column` INTEGER")
                    }
                }
            }
        }

        /**
         * CB-08: the combs of live inspections become records of combs and boxes with an id derived from the
         * inspection's, as the upgrade of a sync file of format 21 makes them; then the inspection and template tables
         * are rebuilt without the comb columns (SQLite of the minimum Android version cannot drop columns).
         */
        private val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `comb_change` (`colonyId` TEXT NOT NULL, `hiveId` TEXT, `date` TEXT NOT NULL, `combsChange` INTEGER, " +
                        "`foundationChange` INTEGER, `broodCombsChange` INTEGER, `foodCombsChange` INTEGER, `droneFramesChange` INTEGER, `honeySupersChange` INTEGER, " +
                        "`droneBroodCut` INTEGER NOT NULL, `personId` TEXT, `notes` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "`updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_comb_change_colonyId` ON `comb_change` (`colonyId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_comb_change_hiveId` ON `comb_change` (`hiveId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_comb_change_personId` ON `comb_change` (`personId`)")
                val combs = listOf("combsChange", "foundationChange", "broodCombsChange", "foodCombsChange")
                db.query(
                    "SELECT id, updatedAt, updatedBy, colonyId, hiveId, date, personId, ${combs.joinToString()} FROM inspection " +
                        "WHERE deletedAt IS NULL AND (${combs.joinToString(" OR ") { "$it IS NOT NULL" }})",
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = CombChange.idFromInspection(UUID.fromString(cursor.getString(0)))
                        db.execSQL(
                            "INSERT INTO comb_change (id, version, updatedAt, updatedBy, deletedAt, syncedVersion, colonyId, hiveId, date, " +
                                "${combs.joinToString()}, droneFramesChange, honeySupersChange, droneBroodCut, personId, notes) " +
                                "VALUES (?, 1, ?, ?, NULL, NULL, ?, ?, ?, ?, ?, ?, ?, NULL, NULL, 0, ?, NULL)",
                            arrayOf<Any?>(
                                id.toString(), cursor.getLong(1), cursor.getString(2), cursor.getString(3), cursor.getString(4), cursor.getString(5),
                                *(7..10).map { if (cursor.isNull(it)) null else cursor.getInt(it) }.toTypedArray(), cursor.getString(6),
                            ),
                        )
                    }
                }
                rebuild(
                    db, "inspection",
                    "`colonyId` TEXT NOT NULL, `hiveId` TEXT, `date` TEXT NOT NULL, `strength` INTEGER, `broodFrames` INTEGER, `eggsSeen` INTEGER, " +
                        "`openBroodSeen` INTEGER, `cappedBroodSeen` INTEGER, `queenSeen` INTEGER, `queenCells` TEXT, `queenlessSuspected` INTEGER, `foodStores` INTEGER, " +
                        "`notes` TEXT, `personId` TEXT, `gentleness` INTEGER, `calmness` INTEGER, `swarmTendency` INTEGER, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`)",
                    listOf("colonyId", "hiveId", "personId"),
                )
                rebuild(
                    db, "template",
                    "`kind` TEXT NOT NULL, `name` TEXT NOT NULL, `position` INTEGER NOT NULL, `quickAction` INTEGER NOT NULL, `product` TEXT, `dose` TEXT, " +
                        "`lengthDays` INTEGER, `withdrawalDays` INTEGER, `title` TEXT, `dueInDays` INTEGER, `personId` TEXT, `strength` INTEGER, `broodFrames` INTEGER, " +
                        "`eggsSeen` INTEGER, `openBroodSeen` INTEGER, `cappedBroodSeen` INTEGER, `queenSeen` INTEGER, `queenCells` TEXT, `queenlessSuspected` INTEGER, " +
                        "`foodStores` INTEGER, `notes` TEXT, `gentleness` INTEGER, `calmness` INTEGER, `swarmTendency` INTEGER, `id` TEXT NOT NULL, " +
                        "`version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`)",
                    listOf("personId"),
                )
            }

            /** Copies [table] into a new table of [columns] (the columns it keeps), replaces it and creates its [indexed] columns' indices. */
            private fun rebuild(db: SupportSQLiteDatabase, table: String, columns: String, indexed: List<String>) {
                val names = Regex("`(\\w+)` (TEXT|INTEGER)").findAll(columns).map { "`${it.groupValues[1]}`" }.joinToString()
                db.execSQL("CREATE TABLE `${table}_new` ($columns)")
                db.execSQL("INSERT INTO `${table}_new` ($names) SELECT $names FROM `$table`")
                db.execSQL("DROP TABLE `$table`")
                db.execSQL("ALTER TABLE `${table}_new` RENAME TO `$table`")
                indexed.forEach { db.execSQL("CREATE INDEX IF NOT EXISTS `index_${table}_$it` ON `$table` (`$it`)") }
            }
        }

        /** RM-42: no colony has a skipped inspection yet. */
        private val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `colony` ADD COLUMN `inspectionSkippedOn` TEXT")
            }
        }

        /** TT-06, VL-07: no entry has a creating device yet. */
        private val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `time_entry` ADD COLUMN `createdBy` TEXT")
                db.execSQL("ALTER TABLE `trip` ADD COLUMN `createdBy` TEXT")
            }
        }

        /** FD-15: no feedings yet, and no template has the feeding fields. */
        private val MIGRATION_25_26 = object : Migration(25, 26) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `feeding` (`colonyId` TEXT NOT NULL, `hiveId` TEXT, `date` TEXT NOT NULL, `feed` TEXT NOT NULL, " +
                        "`unit` TEXT NOT NULL, `product` TEXT, `amountMilli` INTEGER, `personId` TEXT, `notes` TEXT, `id` TEXT NOT NULL, " +
                        "`version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, " +
                        "`syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_feeding_colonyId` ON `feeding` (`colonyId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_feeding_hiveId` ON `feeding` (`hiveId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_feeding_personId` ON `feeding` (`personId`)")
                db.execSQL("ALTER TABLE `template` ADD COLUMN `feed` TEXT")
                db.execSQL("ALTER TABLE `template` ADD COLUMN `unit` TEXT")
                db.execSQL("ALTER TABLE `template` ADD COLUMN `amountMilli` INTEGER")
            }
        }

        /** CA-17: no events yet. */
        private val MIGRATION_26_27 = object : Migration(26, 27) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `calendar_event` (`title` TEXT NOT NULL, `startDate` TEXT NOT NULL, `endDate` TEXT, `startTime` TEXT, " +
                        "`apiaryId` TEXT, `colonyId` TEXT, `notes` TEXT, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, " +
                        "`updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_calendar_event_colonyId` ON `calendar_event` (`colonyId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_calendar_event_apiaryId` ON `calendar_event` (`apiaryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_calendar_event_startDate` ON `calendar_event` (`startDate`)")
            }
        }

        val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21, MIGRATION_21_22, MIGRATION_22_23, MIGRATION_23_24, MIGRATION_24_25, MIGRATION_25_26, MIGRATION_26_27)
    }
}
