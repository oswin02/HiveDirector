package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** Whole tables, tombstones included, for the sync run. The screens use the other DAOs. */
@Dao
interface SyncDao : SyncBreedingDao, SyncBusinessDao, SyncCareDao, SyncHarvestDao, SyncHivesDao, SyncWorkDao {
    /** The version of every record, to check cheaply which ones changed since a read. */
    @Query(
        "SELECT id, version FROM apiary UNION ALL SELECT id, version FROM hive UNION ALL SELECT id, version FROM colony " +
            "UNION ALL SELECT id, version FROM colony_placement UNION ALL SELECT id, version FROM inspection " +
            "UNION ALL SELECT id, version FROM treatment UNION ALL SELECT id, version FROM harvest_batch " +
            "UNION ALL SELECT id, version FROM harvest_entry UNION ALL SELECT id, version FROM task " +
            "UNION ALL SELECT id, version FROM person UNION ALL SELECT id, version FROM hive_stay " +
            "UNION ALL SELECT id, version FROM own_hive_type UNION ALL SELECT id, version FROM template " +
            "UNION ALL SELECT id, version FROM hive_type_setting UNION ALL SELECT id, version FROM harvest_removal " +
            "UNION ALL SELECT id, version FROM harvest_extraction UNION ALL SELECT id, version FROM harvest_container " +
            "UNION ALL SELECT id, version FROM container_type UNION ALL SELECT id, version FROM attachment " +
            "UNION ALL SELECT id, version FROM medicine_purchase UNION ALL SELECT id, version FROM vehicle " +
            "UNION ALL SELECT id, version FROM time_entry UNION ALL SELECT id, version FROM trip " +
            "UNION ALL SELECT id, version FROM harvest_analysis UNION ALL SELECT id, version FROM harvest_filling " +
            "UNION ALL SELECT id, version FROM harvest_liquefaction UNION ALL SELECT id, version FROM harvest_cleaning " +
            "UNION ALL SELECT id, version FROM contact UNION ALL SELECT id, version FROM stock_item " +
            "UNION ALL SELECT id, version FROM stock_booking UNION ALL SELECT id, version FROM booking " +
            "UNION ALL SELECT id, version FROM booking_subcategory UNION ALL SELECT id, version FROM product " +
            "UNION ALL SELECT id, version FROM customer UNION ALL SELECT id, version FROM sale " +
            "UNION ALL SELECT id, version FROM sale_line UNION ALL SELECT id, version FROM honey_correction " +
            "UNION ALL SELECT id, version FROM queen UNION ALL SELECT id, version FROM queen_assignment " +
            "UNION ALL SELECT id, version FROM needle_test UNION ALL SELECT id, version FROM sugar_test UNION ALL SELECT id, version FROM breeding_assessment " +
            "UNION ALL SELECT id, version FROM koerung_result " +
            "UNION ALL SELECT id, version FROM colony_formation " +
            "UNION ALL SELECT id, version FROM comb_change " +
            "UNION ALL SELECT id, version FROM feeding " +
            "UNION ALL SELECT id, version FROM calendar_event " +
            "UNION ALL SELECT id, version FROM mating_station UNION ALL SELECT id, version FROM rearing_series " +
            "UNION ALL SELECT id, version FROM rearing_cell",
    )
    suspend fun versions(): List<RecordVersion>

    /** Records of any area changed since the last sync, or never synced: the reason to start a sync (SY-04). */
    @Query(UNSYNCED_ALL)
    fun observeUnsynced(): Flow<Int>

    /** ADR 0039: the same count of the beekeeping file, once, for the start of its sync run. */
    @Query(UNSYNCED_BEES)
    suspend fun unsyncedBees(): Int

    /** ADR 0039: the same count of the business file (BU-10). */
    @Query(UNSYNCED_BUSINESS)
    suspend fun unsyncedBusiness(): Int

    /** ADR 0039: the same count of the file of one person. */
    @Query(
        "SELECT (SELECT COUNT(*) FROM time_entry WHERE personId = :personId AND (" + UNSYNCED + ")) + " +
            "(SELECT COUNT(*) FROM trip WHERE personId = :personId AND (" + UNSYNCED + "))",
    )
    suspend fun unsyncedOfPerson(personId: java.util.UUID): Int
}

private const val UNSYNCED = "syncedVersion IS NULL OR syncedVersion != version"

private const val UNSYNCED_BEES = "SELECT " +
    "(SELECT COUNT(*) FROM apiary WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM hive WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM colony WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM colony_placement WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM inspection WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM treatment WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM harvest_batch WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM harvest_entry WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM task WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM person WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM hive_stay WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM own_hive_type WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM template WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM hive_type_setting WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM harvest_removal WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM harvest_extraction WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM harvest_container WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM container_type WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM attachment WHERE bookingId IS NULL AND (" + UNSYNCED + ")) + " +
    "(SELECT COUNT(*) FROM medicine_purchase WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM vehicle WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM harvest_analysis WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM harvest_filling WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM harvest_liquefaction WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM harvest_cleaning WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM contact WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM stock_item WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM stock_booking WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM queen WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM queen_assignment WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM needle_test WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM sugar_test WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM breeding_assessment WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM koerung_result WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM colony_formation WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM comb_change WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM feeding WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM calendar_event WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM mating_station WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM rearing_series WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM rearing_cell WHERE " + UNSYNCED + ")"

/** BU-10: the records of the business file, receipts of bookings included. */
private const val BUSINESS_COUNTS =
    "(SELECT COUNT(*) FROM booking WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM booking_subcategory WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM product WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM customer WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM sale WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM sale_line WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM honey_correction WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM attachment WHERE bookingId IS NOT NULL AND (" + UNSYNCED + "))"

private const val UNSYNCED_BUSINESS = "SELECT " + BUSINESS_COUNTS

/** BU-04: the files of the persons count too, so a change of the hours starts a sync. */
private const val UNSYNCED_ALL = UNSYNCED_BEES + " + " +
    "(SELECT COUNT(*) FROM time_entry WHERE " + UNSYNCED + ") + " +
    "(SELECT COUNT(*) FROM trip WHERE " + UNSYNCED + ") + " + BUSINESS_COUNTS

/** A record's id and version (LO-02). */
data class RecordVersion(val id: java.util.UUID, val version: Int)
