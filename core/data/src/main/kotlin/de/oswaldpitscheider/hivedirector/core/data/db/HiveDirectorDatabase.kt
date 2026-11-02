package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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

    abstract fun harvestBatchDao(): HarvestBatchDao

    abstract fun harvestEntryDao(): HarvestEntryDao

    abstract fun syncDao(): SyncDao

    companion object {
        const val VERSION = 3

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

        /** Every schema change adds its migration here, with a test in MigrationTest. */
        val MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3)
    }
}
