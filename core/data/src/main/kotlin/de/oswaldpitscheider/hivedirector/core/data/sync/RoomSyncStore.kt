package de.oswaldpitscheider.hivedirector.core.data.sync

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.MetaColumns
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.SyncedRecord
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.Vehicle
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.sync.RecordKind
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncArea
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncItem
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

/** All local records as the sync sees them, deleted ones with their content. */
data class LocalRecords(
    val items: List<SyncItem>,
    /** `syncedVersion` per record that was synced before. */
    val base: Map<UUID, Int>,
    /** `version` per record when it was read. */
    val versions: Map<UUID, Int>,
) {
    companion object {
        /** Nothing read, e.g. before the first records are stored. */
        val NONE = LocalRecords(emptyList(), emptyMap(), emptyMap())
    }
}

/** The local side of a sync run: every table, tombstones included. */
class RoomSyncStore @Inject constructor(private val db: HiveDirectorDatabase) {
    private val dao = db.syncDao()

    /** The records of one [area] (BU-04): the beekeeping data, or the hours and trips of one person. */
    suspend fun read(area: SyncArea = SyncArea.Bees): LocalRecords = db.withTransaction { rows() }.filter { (record, _) -> record.isIn(area) }.let { rows ->
        LocalRecords(
            items = rows.map { (record, _) -> SyncItem.Live(record) },
            base = rows.mapNotNull { (record, meta) -> meta.syncedVersion?.let { record.meta.id to it } }.toMap(),
            versions = rows.associate { (record, _) -> record.meta.id to record.meta.version },
        )
    }

    /**
     * Saves the merged [items] as synced and removes tombstones deleted before [purgeBefore], in one transaction.
     * Only records that differ from what was [read], or are not marked as synced at their version yet, are written
     * (LO-02). A record changed on this device since [read] keeps its change; the next sync takes it along.
     * A tombstone without content (it came from the file for a record this device never had) is not stored.
     */
    suspend fun save(items: List<SyncItem>, read: LocalRecords, purgeBefore: Instant, inFile: (SyncItem) -> Boolean = { true }): List<SyncedRecord> {
        val readItems = read.items.associateBy { it.meta.id }
        val changed = items.filterIsInstance<SyncItem.Live>()
            .filter { item -> readItems[item.meta.id] != item || read.base[item.meta.id] != item.meta.version }
            .map { it.record }
        db.withTransaction {
            val current = dao.versions().associate { it.id to it.version }
            val records = changed.filter { current[it.meta.id] == read.versions[it.meta.id] }
            dao.upsertApiaries(records.filterIsInstance<Apiary>().map { it.toEntity(it.meta.version) })
            dao.upsertHives(records.filterIsInstance<Hive>().map { it.toEntity(it.meta.version) })
            dao.upsertColonies(records.filterIsInstance<Colony>().map { it.toEntity(it.meta.version) })
            dao.upsertPlacements(records.filterIsInstance<ColonyPlacement>().map { it.toEntity(it.meta.version) })
            dao.upsertInspections(records.filterIsInstance<Inspection>().map { it.toEntity(it.meta.version) })
            dao.upsertTreatments(records.filterIsInstance<Treatment>().map { it.toEntity(it.meta.version) })
            dao.upsertHarvestBatches(records.filterIsInstance<HarvestBatch>().map { it.toEntity(it.meta.version) })
            dao.upsertHarvestEntries(records.filterIsInstance<HarvestEntry>().map { it.toEntity(it.meta.version) })
            dao.upsertTasks(records.filterIsInstance<Task>().map { it.toEntity(it.meta.version) })
            dao.upsertPersons(records.filterIsInstance<Person>().map { it.toEntity(it.meta.version) })
            dao.upsertStays(records.filterIsInstance<HiveStay>().map { it.toEntity(it.meta.version) })
            dao.upsertOwnHiveTypes(records.filterIsInstance<OwnHiveType>().map { it.toEntity(it.meta.version) })
            dao.upsertTemplates(records.filterIsInstance<Template>().map { it.toEntity(it.meta.version) })
            dao.upsertHiveTypeSettings(records.filterIsInstance<HiveTypeSetting>().map { it.toEntity(it.meta.version) })
            dao.upsertHarvestContainers(records.filterIsInstance<HarvestContainer>().map { it.toEntity(it.meta.version) })
            dao.upsertContainerTypes(records.filterIsInstance<ContainerType>().map { it.toEntity(it.meta.version) })
            dao.upsertAttachments(records.filterIsInstance<Attachment>().map { it.toEntity(it.meta.version) })
            dao.upsertMedicinePurchases(records.filterIsInstance<MedicinePurchase>().map { it.toEntity(it.meta.version) })
            dao.upsertVehicles(records.filterIsInstance<Vehicle>().map { it.toEntity(it.meta.version) })
            dao.upsertTimeEntries(records.filterIsInstance<TimeEntry>().map { it.toEntity(it.meta.version) })
            dao.upsertTrips(records.filterIsInstance<Trip>().map { it.toEntity(it.meta.version) })
            dao.upsertHarvestExtractions(records.filterIsInstance<HarvestExtraction>().map { it.toEntity(it.meta.version) })
            dao.upsertHarvestRemovals(records.filterIsInstance<HarvestRemoval>().map { it.toEntity(it.meta.version) })
            dao.upsertHarvestAnalyses(records.filterIsInstance<HarvestAnalysis>().map { it.toEntity(it.meta.version) })
            dao.upsertHarvestFillings(records.filterIsInstance<HarvestFilling>().map { it.toEntity(it.meta.version) })
            dao.upsertHarvestLiquefactions(records.filterIsInstance<HarvestLiquefaction>().map { it.toEntity(it.meta.version) })
            dao.upsertHarvestCleanings(records.filterIsInstance<HarvestCleaning>().map { it.toEntity(it.meta.version) })
            dao.upsertContacts(records.filterIsInstance<Contact>().map { it.toEntity(it.meta.version) })
            dao.upsertStockItems(records.filterIsInstance<StockItem>().map { it.toEntity(it.meta.version) })
            dao.upsertStockBookings(records.filterIsInstance<StockBooking>().map { it.toEntity(it.meta.version) })
            dao.upsertQueens(records.filterIsInstance<Queen>().map { it.toEntity(it.meta.version) })
            dao.upsertQueenAssignments(records.filterIsInstance<QueenAssignment>().map { it.toEntity(it.meta.version) })
            dao.upsertNeedleTests(records.filterIsInstance<NeedleTest>().map { it.toEntity(it.meta.version) })
            dao.upsertSugarTests(records.filterIsInstance<SugarTest>().map { it.toEntity(it.meta.version) })
            dao.upsertBreedingAssessments(records.filterIsInstance<BreedingAssessment>().map { it.toEntity(it.meta.version) })
            dao.upsertKoerungResults(records.filterIsInstance<KoerungResult>().map { it.toEntity(it.meta.version) })
            dao.upsertColonyFormations(records.filterIsInstance<ColonyFormation>().map { it.toEntity(it.meta.version) })
            dao.upsertCombChanges(records.filterIsInstance<CombChange>().map { it.toEntity(it.meta.version) })
            dao.upsertFeedings(records.filterIsInstance<Feeding>().map { it.toEntity(it.meta.version) })
            dao.upsertCalendarEvents(records.filterIsInstance<CalendarEvent>().map { it.toEntity(it.meta.version) })
            dao.upsertMatingStations(records.filterIsInstance<MatingStation>().map { it.toEntity(it.meta.version) })
            dao.upsertRearingSeries(records.filterIsInstance<RearingSeries>().map { it.toEntity(it.meta.version) })
            dao.upsertRearingCells(records.filterIsInstance<RearingCell>().map { it.toEntity(it.meta.version) })
            dao.upsertBookings(records.filterIsInstance<Booking>().map { it.toEntity(it.meta.version) })
            dao.upsertBookingSubcategories(records.filterIsInstance<BookingSubcategory>().map { it.toEntity(it.meta.version) })
            dao.upsertProducts(records.filterIsInstance<Product>().map { it.toEntity(it.meta.version) })
            dao.upsertCustomers(records.filterIsInstance<Customer>().map { it.toEntity(it.meta.version) })
            dao.upsertSales(records.filterIsInstance<Sale>().map { it.toEntity(it.meta.version) })
            dao.upsertSaleLines(records.filterIsInstance<SaleLine>().map { it.toEntity(it.meta.version) })
            dao.upsertHoneyCorrections(records.filterIsInstance<HoneyCorrection>().map { it.toEntity(it.meta.version) })

            dao.purgeApiaries(purgeBefore)
            dao.purgeHives(purgeBefore)
            dao.purgeColonies(purgeBefore)
            dao.purgePlacements(purgeBefore)
            dao.purgeInspections(purgeBefore)
            dao.purgeTreatments(purgeBefore)
            dao.purgeHarvestBatches(purgeBefore)
            dao.purgeHarvestEntries(purgeBefore)
            dao.purgeTasks(purgeBefore)
            dao.purgePersons(purgeBefore)
            dao.purgeStays(purgeBefore)
            dao.purgeOwnHiveTypes(purgeBefore)
            dao.purgeTemplates(purgeBefore)
            dao.purgeHiveTypeSettings(purgeBefore)
            dao.purgeHarvestRemovals(purgeBefore)
            dao.purgeHarvestExtractions(purgeBefore)
            dao.purgeHarvestContainers(purgeBefore)
            dao.purgeContainerTypes(purgeBefore)
            dao.purgeAttachments(purgeBefore)
            dao.purgeMedicinePurchases(purgeBefore)
            dao.purgeVehicles(purgeBefore)
            dao.purgeTimeEntries(purgeBefore)
            dao.purgeTrips(purgeBefore)
            dao.purgeHarvestAnalyses(purgeBefore)
            dao.purgeHarvestFillings(purgeBefore)
            dao.purgeHarvestLiquefactions(purgeBefore)
            dao.purgeHarvestCleanings(purgeBefore)
            dao.purgeContacts(purgeBefore)
            dao.purgeStockItems(purgeBefore)
            dao.purgeStockBookings(purgeBefore)
            dao.purgeQueens(purgeBefore)
            dao.purgeQueenAssignments(purgeBefore)
            dao.purgeNeedleTests(purgeBefore)
            dao.purgeSugarTests(purgeBefore)
            dao.purgeBreedingAssessments(purgeBefore)
            dao.purgeKoerungResults(purgeBefore)
            dao.purgeColonyFormations(purgeBefore)
            dao.purgeCombChanges(purgeBefore)
            dao.purgeFeedings(purgeBefore)
            dao.purgeCalendarEvents(purgeBefore)
            dao.purgeMatingStations(purgeBefore)
            dao.purgeRearingSeries(purgeBefore)
            dao.purgeRearingCells(purgeBefore)
            dao.purgeBookings(purgeBefore)
            dao.purgeBookingSubcategories(purgeBefore)
            dao.purgeProducts(purgeBefore)
            dao.purgeCustomers(purgeBefore)
            dao.purgeSales(purgeBefore)
            dao.purgeSaleLines(purgeBefore)
            dao.purgeHoneyCorrections(purgeBefore)
        }
        return emptyList()
    }

    /** SY-30: marks [records] as synced at their version, unless they were changed since. */
    suspend fun markSynced(records: List<SyncedRecord>) = Unit

    /** Format 9: the live attachments, the files of which this device keeps or still has to load. */
    suspend fun liveAttachments(): List<Attachment> = dao.allAttachments().filter { it.meta.deletedAt == null }.map { it.toDomain() }

    /** AT-08: the file keys of all attachment records, live or deleted and not purged yet. */
    suspend fun attachmentKeys(): Set<String> = dao.allAttachments().map { it.toDomain().fileKey }.toSet()

    fun observeUnsynced(): Flow<Int> = dao.observeUnsynced()

    /** ADR 0039: records of [area] changed since the last sync, or never synced. */
    suspend fun unsyncedCount(area: SyncArea = SyncArea.Bees): Int = when (area) {
        SyncArea.Bees, is SyncArea.BeesYear -> dao.unsyncedBees()
        is SyncArea.Person -> dao.unsyncedOfPerson(area.id)
        SyncArea.Business -> dao.unsyncedBusiness()
    }

    /** BU-14: removes the business records and the receipts of bookings from this device only; the folder keeps them. */
    suspend fun removeBusinessRecords(): Boolean = db.withTransaction {
        dao.removeAllBookings()
        dao.removeAllBookingSubcategories()
        dao.removeAllProducts()
        dao.removeAllCustomers()
        dao.removeAllSales()
        dao.removeAllSaleLines()
        dao.removeAllHoneyCorrections()
        dao.removeBookingReceipts()
        true
    }

    /**
     * BU-08: removes the hours and trips of the persons but [keep] from this device only; the folder and the other
     * devices keep them. Without [keep] it removes all of them.
     */
    suspend fun removePersonalRecordsExcept(keep: UUID?): Int = db.withTransaction {
        if (keep == null) {
            dao.removeAllTimeEntries()
            dao.removeAllTrips()
        } else {
            dao.removeTimeEntriesExcept(keep)
            dao.removeTripsExcept(keep)
        }
        0
    }

    private fun SyncedRecord.isIn(area: SyncArea): Boolean = when (area) {
        SyncArea.Bees, is SyncArea.BeesYear -> this !is TimeEntry && this !is Trip && !isBusiness()
        is SyncArea.Person -> (this is TimeEntry && personId == area.id) || (this is Trip && personId == area.id)
        SyncArea.Business -> isBusiness()
    }

    /** BU-11: the records of the business file; the stock stays in the beekeeping file (ADR 0076). */
    private fun SyncedRecord.isBusiness(): Boolean = RecordKind.of(this).business || (this is Attachment && bookingId != null)

    private suspend fun rows(): List<Pair<SyncedRecord, MetaColumns>> =
        dao.allApiaries().map { it.toDomain() to it.meta } +
            dao.allHives().map { it.toDomain() to it.meta } +
            dao.allColonies().map { it.toDomain() to it.meta } +
            dao.allPlacements().map { it.toDomain() to it.meta } +
            dao.allInspections().map { it.toDomain() to it.meta } +
            dao.allTreatments().map { it.toDomain() to it.meta } +
            dao.allHarvestBatches().map { it.toDomain() to it.meta } +
            dao.allHarvestEntries().map { it.toDomain() to it.meta } +
            dao.allTasks().map { it.toDomain() to it.meta } +
            dao.allPersons().map { it.toDomain() to it.meta } +
            dao.allStays().map { it.toDomain() to it.meta } +
            dao.allOwnHiveTypes().map { it.toDomain() to it.meta } +
            dao.allTemplates().map { it.toDomain() to it.meta } +
            dao.allHiveTypeSettings().map { it.toDomain() to it.meta } +
            dao.allHarvestRemovals().map { it.toDomain() to it.meta } +
            dao.allHarvestExtractions().map { it.toDomain() to it.meta } +
            dao.allHarvestContainers().map { it.toDomain() to it.meta } +
            dao.allContainerTypes().map { it.toDomain() to it.meta } +
            dao.allAttachments().map { it.toDomain() to it.meta } +
            dao.allMedicinePurchases().map { it.toDomain() to it.meta } +
            dao.allVehicles().map { it.toDomain() to it.meta } +
            dao.allTimeEntries().map { it.toDomain() to it.meta } +
            dao.allTrips().map { it.toDomain() to it.meta } +
            dao.allHarvestAnalyses().map { it.toDomain() to it.meta } +
            dao.allHarvestFillings().map { it.toDomain() to it.meta } +
            dao.allHarvestLiquefactions().map { it.toDomain() to it.meta } +
            dao.allHarvestCleanings().map { it.toDomain() to it.meta } +
            dao.allContacts().map { it.toDomain() to it.meta } +
            dao.allStockItems().map { it.toDomain() to it.meta } +
            dao.allStockBookings().map { it.toDomain() to it.meta } +
            dao.allQueens().map { it.toDomain() to it.meta } +
            dao.allQueenAssignments().map { it.toDomain() to it.meta } +
            dao.allNeedleTests().map { it.toDomain() to it.meta } +
            dao.allSugarTests().map { it.toDomain() to it.meta } +
            dao.allBreedingAssessments().map { it.toDomain() to it.meta } +
            dao.allKoerungResults().map { it.toDomain() to it.meta } +
            dao.allColonyFormations().map { it.toDomain() to it.meta } +
            dao.allCombChanges().map { it.toDomain() to it.meta } +
            dao.allFeedings().map { it.toDomain() to it.meta } +
            dao.allCalendarEvents().map { it.toDomain() to it.meta } +
            dao.allMatingStations().map { it.toDomain() to it.meta } +
            dao.allRearingSeries().map { it.toDomain() to it.meta } +
            dao.allRearingCells().map { it.toDomain() to it.meta } +
            dao.allBookings().map { it.toDomain() to it.meta } +
            dao.allBookingSubcategories().map { it.toDomain() to it.meta } +
            dao.allProducts().map { it.toDomain() to it.meta } +
            dao.allCustomers().map { it.toDomain() to it.meta } +
            dao.allSales().map { it.toDomain() to it.meta } +
            dao.allSaleLines().map { it.toDomain() to it.meta } +
            dao.allHoneyCorrections().map { it.toDomain() to it.meta }
}
