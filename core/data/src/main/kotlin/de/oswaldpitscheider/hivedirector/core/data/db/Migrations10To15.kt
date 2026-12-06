package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import de.oswaldpitscheider.hivedirector.core.model.calculation.Queens
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

// The migrations of versions 10 to 15, unchanged (ADR 0119).

/** BU-04, BU-09: vehicles in the beekeeping file, time entries and trips in the files of the persons. */
internal val MIGRATION_10_11 = object : Migration(10, 11) {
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
internal val MIGRATION_11_12 = object : Migration(11, 12) {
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
internal val MIGRATION_12_13 = object : Migration(12, 13) {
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
internal val MIGRATION_13_14 = object : Migration(13, 14) {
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
internal val MIGRATION_14_15 = object : Migration(14, 15) {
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
