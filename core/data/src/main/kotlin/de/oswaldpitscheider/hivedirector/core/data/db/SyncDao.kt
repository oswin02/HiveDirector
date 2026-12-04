package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.time.Instant

/** Whole tables, tombstones included, for the sync run. The screens use the other DAOs. */
@Dao
interface SyncDao {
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

    @Query("SELECT * FROM inspection")
    suspend fun allInspections(): List<InspectionEntity>

    @Upsert
    suspend fun upsertInspections(rows: List<InspectionEntity>)

    @Query("DELETE FROM inspection WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeInspections(before: Instant)

    @Query("SELECT * FROM treatment")
    suspend fun allTreatments(): List<TreatmentEntity>

    @Upsert
    suspend fun upsertTreatments(rows: List<TreatmentEntity>)

    @Query("DELETE FROM treatment WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeTreatments(before: Instant)

    @Query("SELECT * FROM harvest_batch")
    suspend fun allHarvestBatches(): List<HarvestBatchEntity>

    @Upsert
    suspend fun upsertHarvestBatches(rows: List<HarvestBatchEntity>)

    @Query("DELETE FROM harvest_batch WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestBatches(before: Instant)

    @Query("SELECT * FROM harvest_entry")
    suspend fun allHarvestEntries(): List<HarvestEntryEntity>

    @Upsert
    suspend fun upsertHarvestEntries(rows: List<HarvestEntryEntity>)

    @Query("DELETE FROM harvest_entry WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestEntries(before: Instant)

    @Query("SELECT * FROM task")
    suspend fun allTasks(): List<TaskEntity>

    @Upsert
    suspend fun upsertTasks(rows: List<TaskEntity>)

    @Query("DELETE FROM task WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeTasks(before: Instant)

    @Query("SELECT * FROM hive_stay")
    suspend fun allStays(): List<HiveStayEntity>

    @Upsert
    suspend fun upsertStays(rows: List<HiveStayEntity>)

    @Query("DELETE FROM hive_stay WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeStays(before: Instant)

    @Query("SELECT * FROM person")
    suspend fun allPersons(): List<PersonEntity>

    @Upsert
    suspend fun upsertPersons(rows: List<PersonEntity>)

    @Query("DELETE FROM person WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgePersons(before: Instant)

    @Query("SELECT * FROM own_hive_type")
    suspend fun allOwnHiveTypes(): List<OwnHiveTypeEntity>

    @Upsert
    suspend fun upsertOwnHiveTypes(rows: List<OwnHiveTypeEntity>)

    @Query("DELETE FROM own_hive_type WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeOwnHiveTypes(before: Instant)

    @Query("SELECT * FROM harvest_container")
    suspend fun allHarvestContainers(): List<HarvestContainerEntity>

    @Upsert
    suspend fun upsertHarvestContainers(rows: List<HarvestContainerEntity>)

    @Query("DELETE FROM harvest_container WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestContainers(before: Instant)

    @Query("SELECT * FROM container_type")
    suspend fun allContainerTypes(): List<ContainerTypeEntity>

    @Upsert
    suspend fun upsertContainerTypes(rows: List<ContainerTypeEntity>)

    @Query("DELETE FROM container_type WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeContainerTypes(before: Instant)

    @Query("SELECT * FROM attachment")
    suspend fun allAttachments(): List<AttachmentEntity>

    @Upsert
    suspend fun upsertAttachments(rows: List<AttachmentEntity>)

    @Query("DELETE FROM attachment WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeAttachments(before: Instant)

    @Query("SELECT * FROM medicine_purchase")
    suspend fun allMedicinePurchases(): List<MedicinePurchaseEntity>

    @Upsert
    suspend fun upsertMedicinePurchases(rows: List<MedicinePurchaseEntity>)

    @Query("DELETE FROM medicine_purchase WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeMedicinePurchases(before: Instant)

    @Query("SELECT * FROM harvest_extraction")
    suspend fun allHarvestExtractions(): List<HarvestExtractionEntity>

    @Upsert
    suspend fun upsertHarvestExtractions(rows: List<HarvestExtractionEntity>)

    @Query("DELETE FROM harvest_extraction WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestExtractions(before: Instant)

    @Query("SELECT * FROM harvest_removal")
    suspend fun allHarvestRemovals(): List<HarvestRemovalEntity>

    @Upsert
    suspend fun upsertHarvestRemovals(rows: List<HarvestRemovalEntity>)

    @Query("DELETE FROM harvest_removal WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestRemovals(before: Instant)

    @Query("SELECT * FROM hive_type_setting")
    suspend fun allHiveTypeSettings(): List<HiveTypeSettingEntity>

    @Upsert
    suspend fun upsertHiveTypeSettings(rows: List<HiveTypeSettingEntity>)

    @Query("DELETE FROM hive_type_setting WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHiveTypeSettings(before: Instant)

    @Query("SELECT * FROM template")
    suspend fun allTemplates(): List<TemplateEntity>

    @Upsert
    suspend fun upsertTemplates(rows: List<TemplateEntity>)

    @Query("DELETE FROM template WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeTemplates(before: Instant)

    @Query("SELECT * FROM harvest_analysis")
    suspend fun allHarvestAnalyses(): List<HarvestAnalysisEntity>

    @Upsert
    suspend fun upsertHarvestAnalyses(rows: List<HarvestAnalysisEntity>)

    @Query("DELETE FROM harvest_analysis WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestAnalyses(before: Instant)

    @Query("SELECT * FROM harvest_filling")
    suspend fun allHarvestFillings(): List<HarvestFillingEntity>

    @Upsert
    suspend fun upsertHarvestFillings(rows: List<HarvestFillingEntity>)

    @Query("DELETE FROM harvest_filling WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestFillings(before: Instant)

    @Query("SELECT * FROM harvest_liquefaction")
    suspend fun allHarvestLiquefactions(): List<HarvestLiquefactionEntity>

    @Upsert
    suspend fun upsertHarvestLiquefactions(rows: List<HarvestLiquefactionEntity>)

    @Query("DELETE FROM harvest_liquefaction WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestLiquefactions(before: Instant)

    @Query("SELECT * FROM harvest_cleaning")
    suspend fun allHarvestCleanings(): List<HarvestCleaningEntity>

    @Upsert
    suspend fun upsertHarvestCleanings(rows: List<HarvestCleaningEntity>)

    @Query("DELETE FROM harvest_cleaning WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHarvestCleanings(before: Instant)

    @Query("SELECT * FROM contact")
    suspend fun allContacts(): List<ContactEntity>

    @Upsert
    suspend fun upsertContacts(rows: List<ContactEntity>)

    @Query("DELETE FROM contact WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeContacts(before: Instant)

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

    @Query("SELECT * FROM needle_test")
    suspend fun allNeedleTests(): List<NeedleTestEntity>

    @Upsert
    suspend fun upsertNeedleTests(rows: List<NeedleTestEntity>)

    @Query("DELETE FROM needle_test WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeNeedleTests(before: Instant)

    @Query("SELECT * FROM sugar_test")
    suspend fun allSugarTests(): List<SugarTestEntity>

    @Upsert
    suspend fun upsertSugarTests(rows: List<SugarTestEntity>)

    @Query("DELETE FROM sugar_test WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeSugarTests(before: Instant)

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

    @Query("SELECT * FROM comb_change")
    suspend fun allCombChanges(): List<CombChangeEntity>

    @Upsert
    suspend fun upsertCombChanges(rows: List<CombChangeEntity>)

    @Query("DELETE FROM comb_change WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeCombChanges(before: Instant)

    @Query("SELECT * FROM feeding")
    suspend fun allFeedings(): List<FeedingEntity>

    @Upsert
    suspend fun upsertFeedings(rows: List<FeedingEntity>)

    @Query("DELETE FROM feeding WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeFeedings(before: Instant)

    @Query("SELECT * FROM calendar_event")
    suspend fun allCalendarEvents(): List<CalendarEventEntity>

    @Upsert
    suspend fun upsertCalendarEvents(rows: List<CalendarEventEntity>)

    @Query("DELETE FROM calendar_event WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeCalendarEvents(before: Instant)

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

    @Query("SELECT * FROM stock_item")
    suspend fun allStockItems(): List<StockItemEntity>

    @Upsert
    suspend fun upsertStockItems(rows: List<StockItemEntity>)

    @Query("DELETE FROM stock_item WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeStockItems(before: Instant)

    @Query("SELECT * FROM stock_booking")
    suspend fun allStockBookings(): List<StockBookingEntity>

    @Upsert
    suspend fun upsertStockBookings(rows: List<StockBookingEntity>)

    @Query("DELETE FROM stock_booking WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeStockBookings(before: Instant)

    @Query("SELECT * FROM booking")
    suspend fun allBookings(): List<BookingEntity>

    @Upsert
    suspend fun upsertBookings(rows: List<BookingEntity>)

    @Query("DELETE FROM booking WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeBookings(before: Instant)

    @Query("SELECT * FROM booking_subcategory")
    suspend fun allBookingSubcategories(): List<BookingSubcategoryEntity>

    @Upsert
    suspend fun upsertBookingSubcategories(rows: List<BookingSubcategoryEntity>)

    @Query("DELETE FROM booking_subcategory WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeBookingSubcategories(before: Instant)

    @Query("SELECT * FROM product")
    suspend fun allProducts(): List<ProductEntity>

    @Upsert
    suspend fun upsertProducts(rows: List<ProductEntity>)

    @Query("DELETE FROM product WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeProducts(before: Instant)

    @Query("SELECT * FROM customer")
    suspend fun allCustomers(): List<CustomerEntity>

    @Upsert
    suspend fun upsertCustomers(rows: List<CustomerEntity>)

    @Query("DELETE FROM customer WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeCustomers(before: Instant)

    @Query("SELECT * FROM sale")
    suspend fun allSales(): List<SaleEntity>

    @Upsert
    suspend fun upsertSales(rows: List<SaleEntity>)

    @Query("DELETE FROM sale WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeSales(before: Instant)

    @Query("SELECT * FROM sale_line")
    suspend fun allSaleLines(): List<SaleLineEntity>

    @Upsert
    suspend fun upsertSaleLines(rows: List<SaleLineEntity>)

    @Query("DELETE FROM sale_line WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeSaleLines(before: Instant)

    @Query("SELECT * FROM honey_correction")
    suspend fun allHoneyCorrections(): List<HoneyCorrectionEntity>

    @Upsert
    suspend fun upsertHoneyCorrections(rows: List<HoneyCorrectionEntity>)

    @Query("DELETE FROM honey_correction WHERE deletedAt IS NOT NULL AND deletedAt < :before")
    suspend fun purgeHoneyCorrections(before: Instant)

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

    /** BU-04: removes the hours and trips of every person but [keep] from this device only, without tombstones. */
    @Query("DELETE FROM time_entry WHERE personId != :keep")
    suspend fun removeTimeEntriesExcept(keep: java.util.UUID)

    @Query("DELETE FROM trip WHERE personId != :keep")
    suspend fun removeTripsExcept(keep: java.util.UUID)

    @Query("DELETE FROM time_entry")
    suspend fun removeAllTimeEntries()

    @Query("DELETE FROM trip")
    suspend fun removeAllTrips()

    /** BU-14: the business records, from this device only and without tombstones; the folder keeps them. */
    @Query("DELETE FROM booking")
    suspend fun removeAllBookings()

    @Query("DELETE FROM booking_subcategory")
    suspend fun removeAllBookingSubcategories()

    @Query("DELETE FROM product")
    suspend fun removeAllProducts()

    @Query("DELETE FROM customer")
    suspend fun removeAllCustomers()

    @Query("DELETE FROM sale")
    suspend fun removeAllSales()

    @Query("DELETE FROM sale_line")
    suspend fun removeAllSaleLines()

    @Query("DELETE FROM honey_correction")
    suspend fun removeAllHoneyCorrections()

    @Query("DELETE FROM attachment WHERE bookingId IS NOT NULL")
    suspend fun removeBookingReceipts()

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
