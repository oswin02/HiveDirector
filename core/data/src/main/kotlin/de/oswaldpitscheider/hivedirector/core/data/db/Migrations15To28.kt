package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import java.util.UUID

// The migrations of versions 15 to 28, unchanged (ADR 0119). The next one starts a new file.

/** BT-09 to BT-12: the two tests, empty, and the exclusion of the colony. */
internal val MIGRATION_15_16 = object : Migration(15, 16) {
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
internal val MIGRATION_16_17 = object : Migration(16, 17) {
    override fun migrate(db: SupportSQLiteDatabase) {
        listOf("inspection", "template").forEach { table ->
            listOf("gentleness", "calmness", "swarmTendency").forEach { column -> db.execSQL("ALTER TABLE `$table` ADD COLUMN `$column` INTEGER") }
        }
    }
}

/** BT-06: the yearly breeding assessments, empty. */
internal val MIGRATION_17_18 = object : Migration(17, 18) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `breeding_assessment` (`colonyId` TEXT NOT NULL, `year` INTEGER NOT NULL, `springDevelopment` INTEGER, " +
                "`earlyFlowStrength` INTEGER, `winteringIn` INTEGER, `winteringOut` INTEGER, `id` TEXT NOT NULL, `version` INTEGER NOT NULL, " +
                "`updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, `deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`))",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_breeding_assessment_colonyId` ON `breeding_assessment` (`colonyId`)")
    }
}

internal val MIGRATION_18_19 = object : Migration(18, 19) {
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

internal val MIGRATION_19_20 = object : Migration(19, 20) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `attachment` ADD COLUMN `koerungId` TEXT")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_attachment_koerungId` ON `attachment` (`koerungId`)")
    }
}

internal val MIGRATION_20_21 = object : Migration(20, 21) {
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
internal val MIGRATION_21_22 = object : Migration(21, 22) {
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
internal val MIGRATION_22_23 = object : Migration(22, 23) {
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
internal val MIGRATION_23_24 = object : Migration(23, 24) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `colony` ADD COLUMN `inspectionSkippedOn` TEXT")
    }
}

/** TT-06, VL-07: no entry has a creating device yet. */
internal val MIGRATION_24_25 = object : Migration(24, 25) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `time_entry` ADD COLUMN `createdBy` TEXT")
        db.execSQL("ALTER TABLE `trip` ADD COLUMN `createdBy` TEXT")
    }
}

/** FD-15: no feedings yet, and no template has the feeding fields. */
internal val MIGRATION_25_26 = object : Migration(25, 26) {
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
internal val MIGRATION_26_27 = object : Migration(26, 27) {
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

/** RS-21: no mating stations, series or mating nucs yet, and no task, queen or colony formation names a series. */
internal val MIGRATION_27_28 = object : Migration(27, 28) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val meta = "`id` TEXT NOT NULL, `version` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `updatedBy` TEXT NOT NULL, " +
            "`deletedAt` INTEGER, `syncedVersion` INTEGER, PRIMARY KEY(`id`)"
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `mating_station` (`name` TEXT NOT NULL, `number` TEXT, `droneColony` TEXT, `droneLine` TEXT, " +
                "`seasonStart` TEXT, `seasonEnd` TEXT, `openings` TEXT NOT NULL, `openingDates` TEXT NOT NULL, `meetingPoint` TEXT, " +
                "`feeCents` INTEGER, `wardenName` TEXT, `wardenPhone` TEXT, `notes` TEXT, $meta)",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `rearing_series` (`name` TEXT NOT NULL, `graftDate` TEXT NOT NULL, `breederQueenId` TEXT, " +
                "`breederText` TEXT, `starterColonyId` TEXT, `finisherColonyId` TEXT, `grafted` INTEGER, `accepted` INTEGER, `capped` INTEGER, " +
                "`hatched` INTEGER, `laying` INTEGER, `steps` TEXT NOT NULL, `matingStationId` TEXT, `matingStationName` TEXT, `droneColony` TEXT, `cancelledDate` TEXT, " +
                "`notes` TEXT, $meta)",
        )
        listOf("breederQueenId", "starterColonyId", "finisherColonyId", "matingStationId", "graftDate").forEach {
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_rearing_series_$it` ON `rearing_series` (`$it`)")
        }
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `rearing_cell` (`seriesId` TEXT NOT NULL, `hiveId` TEXT, `label` TEXT, `givenDate` TEXT, " +
                "`outcome` TEXT NOT NULL, `queenId` TEXT, $meta)",
        )
        listOf("seriesId", "hiveId", "queenId").forEach {
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_rearing_cell_$it` ON `rearing_cell` (`$it`)")
        }
        db.execSQL("ALTER TABLE `task` ADD COLUMN `rearingSeriesId` TEXT")
        db.execSQL("ALTER TABLE `task` ADD COLUMN `rearingStep` TEXT")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_task_rearingSeriesId` ON `task` (`rearingSeriesId`)")
        db.execSQL("ALTER TABLE `queen` ADD COLUMN `rearingSeriesId` TEXT")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_queen_rearingSeriesId` ON `queen` (`rearingSeriesId`)")
        db.execSQL("ALTER TABLE `colony_formation` ADD COLUMN `rearingSeriesId` TEXT")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_colony_formation_rearingSeriesId` ON `colony_formation` (`rearingSeriesId`)")
    }
}

internal val MIGRATION_28_29 = object : Migration(28, 29) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // VL-10: no trip recorded so far starts or ends at home.
        db.execSQL("ALTER TABLE trip ADD COLUMN fromHome INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE trip ADD COLUMN toHome INTEGER NOT NULL DEFAULT 0")
    }
}
