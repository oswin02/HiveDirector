package de.oswaldpitscheider.hivedirector.core.model.sync

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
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
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockItem

/** The record types of the sync file, in the order of their arrays. */
enum class RecordKind(val arrayName: String, val personal: Boolean = false, val business: Boolean = false) {
    APIARY("apiaries"),
    HIVE("hives"),
    COLONY("colonies"),
    COLONY_PLACEMENT("colonyPlacements"),
    HIVE_STAY("hiveStays"),
    INSPECTION("inspections"),
    TREATMENT("treatments"),
    HARVEST_BATCH("harvestBatches"),
    HARVEST_ENTRY("harvestEntries"),
    PERSON("persons"),
    TASK("tasks"),
    /** Format 27 (CA-17): written after the tasks, in the beekeeping file; no dated kind of the year files (SY-22). */
    CALENDAR_EVENT("calendarEvents"),
    /** Format 28 (RS-21): written after the events, in the beekeeping file; no dated kind of the year files (SY-22). */
    MATING_STATION("matingStations"),
    /** Format 28 (RS-21): written after the mating stations. */
    REARING_SERIES("rearingSeries"),
    /** Format 28 (RS-21): written after the series, whose children they are. */
    REARING_CELL("rearingCells"),
    /** Format 4 (HT-04): written after all other arrays. */
    OWN_HIVE_TYPE("ownHiveTypes"),
    /** Format 5 (TP-01): written after all other arrays. */
    TEMPLATE("templates"),
    /** Format 6 (HT-11): written after all other arrays. */
    HIVE_TYPE_SETTING("hiveTypeSettings"),
    /** Format 6 (HV-12): written after all other arrays. */
    HARVEST_REMOVAL("harvestRemovals"),
    /** Format 6 (HV-22): written after all other arrays. */
    HARVEST_EXTRACTION("harvestExtractions"),
    /** Format 6 (HV-26): written after all other arrays. */
    HARVEST_CONTAINER("harvestContainers"),
    /** Format 7 (HV-28): written after all other arrays. */
    CONTAINER_TYPE("containerTypes"),
    /** Format 9 (AT-04): written after all other arrays. */
    ATTACHMENT("attachments"),
    /** Format 9 (TR-01): written after all other arrays. */
    MEDICINE_PURCHASE("medicinePurchases"),
    /** Format 10 (VL-01): written after all other arrays, in the beekeeping file. */
    VEHICLE("vehicles"),
    /** Format 10 (TT-01): in the file of a person. */
    TIME_ENTRY("timeEntries", personal = true),
    /** Format 10 (VL-02): in the file of a person. */
    TRIP("trips", personal = true),
    /** Format 11 (HQ-03): written after all other arrays, in the beekeeping file. */
    HARVEST_ANALYSIS("harvestAnalyses"),
    /** Format 11 (HQ-07): written after the analyses. */
    HARVEST_FILLING("harvestFillings"),
    /** Format 11 (HQ-09): written after the fillings. */
    HARVEST_LIQUEFACTION("harvestLiquefactions"),
    /** Format 11 (HQ-13): written after the re-liquefyings. */
    HARVEST_CLEANING("harvestCleanings"),
    /** Format 12 (AC-12): written after all other arrays, in the beekeeping file. */
    CONTACT("contacts"),
    /** Format 13 (ST-01): written after all other arrays, in the beekeeping file (ADR 0076). */
    STOCK_ITEM("stockItems"),
    /** Format 13 (ST-05): written after the items. */
    STOCK_BOOKING("stockBookings"),
    /** Format 14 (QN-18): written after the stock bookings, in the beekeeping file (ADR 0072). */
    QUEEN("queens"),
    /** Format 14 (QN-18): written after the queens. */
    QUEEN_ASSIGNMENT("queenAssignments"),
    /** Format 15 (BT-09): written after the queen assignments, in the beekeeping file. */
    NEEDLE_TEST("needleTests"),
    /** Format 15 (BT-10): written after the needle tests. */
    SUGAR_TEST("sugarTests"),
    /** Format 17 (BT-06): written after the powdered sugar tests, in the beekeeping file. */
    BREEDING_ASSESSMENT("breedingAssessments"),
    /** Format 18 (KO-01): written after the breeding assessments, in the beekeeping file. */
    KOERUNG_RESULT("koerungResults"),
    /** Format 20 (CF-09): written after the Körung results, in the beekeeping file. */
    COLONY_FORMATION("colonyFormations"),
    /** Format 22 (CB-02): written after the colony formations, in the beekeeping file. */
    COMB_CHANGE("combChanges"),
    /** Format 26 (FD-15): written after the combs and boxes, in the beekeeping file. */
    FEEDING("feedings"),
    /** Format 13 (MO-03): the business file, in this order (BU-11). */
    BOOKING_SUBCATEGORY("bookingSubcategories", business = true),
    BOOKING("bookings", business = true),
    PRODUCT("products", business = true),
    CUSTOMER("customers", business = true),
    SALE("sales", business = true),
    SALE_LINE("saleLines", business = true),
    HONEY_CORRECTION("honeyCorrections", business = true),
    ;

    companion object {
        fun of(record: SyncedRecord): RecordKind = when (record) {
            is Apiary -> APIARY
            is Hive -> HIVE
            is Colony -> COLONY
            is ColonyPlacement -> COLONY_PLACEMENT
            is HiveStay -> HIVE_STAY
            is Inspection -> INSPECTION
            is Treatment -> TREATMENT
            is HarvestBatch -> HARVEST_BATCH
            is HarvestEntry -> HARVEST_ENTRY
            is Person -> PERSON
            is Task -> TASK
            is OwnHiveType -> OWN_HIVE_TYPE
            is Template -> TEMPLATE
            is HiveTypeSetting -> HIVE_TYPE_SETTING
            is HarvestRemoval -> HARVEST_REMOVAL
            is HarvestExtraction -> HARVEST_EXTRACTION
            is HarvestContainer -> HARVEST_CONTAINER
            is ContainerType -> CONTAINER_TYPE
            is Attachment -> ATTACHMENT
            is MedicinePurchase -> MEDICINE_PURCHASE
            is Vehicle -> VEHICLE
            is TimeEntry -> TIME_ENTRY
            is Trip -> TRIP
            is HarvestAnalysis -> HARVEST_ANALYSIS
            is HarvestFilling -> HARVEST_FILLING
            is HarvestLiquefaction -> HARVEST_LIQUEFACTION
            is HarvestCleaning -> HARVEST_CLEANING
            is Contact -> CONTACT
            is StockItem -> STOCK_ITEM
            is StockBooking -> STOCK_BOOKING
            is Queen -> QUEEN
            is QueenAssignment -> QUEEN_ASSIGNMENT
            is NeedleTest -> NEEDLE_TEST
            is SugarTest -> SUGAR_TEST
            is BreedingAssessment -> BREEDING_ASSESSMENT
            is KoerungResult -> KOERUNG_RESULT
            is ColonyFormation -> COLONY_FORMATION
            is CombChange -> COMB_CHANGE
            is Feeding -> FEEDING
            is CalendarEvent -> CALENDAR_EVENT
            is MatingStation -> MATING_STATION
            is RearingSeries -> REARING_SERIES
            is RearingCell -> REARING_CELL
            is BookingSubcategory -> BOOKING_SUBCATEGORY
            is Booking -> BOOKING
            is Product -> PRODUCT
            is Customer -> CUSTOMER
            is Sale -> SALE
            is SaleLine -> SALE_LINE
            is HoneyCorrection -> HONEY_CORRECTION
        }
    }
}
