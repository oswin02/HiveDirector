package de.oswaldpitscheider.hivedirector.core.model.sync.codec

import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Attachment
import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.BreedingAssessment
import de.oswaldpitscheider.hivedirector.core.model.CalendarEvent
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyFormation
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.Feeding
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
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.NeedleTest
import de.oswaldpitscheider.hivedirector.core.model.OwnHiveType
import de.oswaldpitscheider.hivedirector.core.model.Person
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.Queen
import de.oswaldpitscheider.hivedirector.core.model.QueenAssignment
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.SugarTest
import de.oswaldpitscheider.hivedirector.core.model.SyncedRecord
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.Template
import de.oswaldpitscheider.hivedirector.core.model.TimeEntry
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.Trip
import de.oswaldpitscheider.hivedirector.core.model.Vehicle
import de.oswaldpitscheider.hivedirector.core.model.sync.RecordKind
import de.oswaldpitscheider.hivedirector.core.model.sync.SyncItem
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int

// One record of the sync file: the common fields here, the fields of each kind in the codec of its group.

internal fun encodeItem(item: SyncItem): JsonObject {
    val meta = item.meta
    val fields = linkedMapOf(
        "id" to meta.id.json(),
        "version" to JsonPrimitive(meta.version),
        "updatedAt" to meta.updatedAt.json(),
        "updatedBy" to meta.updatedBy.json(),
        "deletedAt" to meta.deletedAt.json(),
    )
    // Tombstones keep only the common fields.
    if (item is SyncItem.Live && !meta.isDeleted) fields += content(item.record)
    return JsonObject(fields)
}

private fun content(record: SyncedRecord): List<Pair<String, JsonElement>> = when (record) {
    is Apiary -> fieldsOf(record)
    is Hive -> fieldsOf(record)
    is Colony -> fieldsOf(record)
    is HiveStay -> fieldsOf(record)
    is ColonyPlacement -> fieldsOf(record)
    is Inspection -> fieldsOf(record)
    is Treatment -> fieldsOf(record)
    is HarvestBatch -> fieldsOf(record)
    is HarvestAnalysis -> fieldsOf(record)
    is HarvestFilling -> fieldsOf(record)
    is HarvestLiquefaction -> fieldsOf(record)
    is Contact -> fieldsOf(record)
    is StockItem -> fieldsOf(record)
    is Queen -> fieldsOf(record)
    is QueenAssignment -> fieldsOf(record)
    is NeedleTest -> fieldsOf(record)
    is SugarTest -> fieldsOf(record)
    is BreedingAssessment -> fieldsOf(record)
    is KoerungResult -> fieldsOf(record)
    is CombChange -> fieldsOf(record)
    is CalendarEvent -> fieldsOf(record)
    is MatingStation -> fieldsOf(record)
    is RearingSeries -> fieldsOf(record)
    is RearingCell -> fieldsOf(record)
    is Feeding -> fieldsOf(record)
    is ColonyFormation -> fieldsOf(record)
    is StockBooking -> fieldsOf(record)
    is BookingSubcategory -> fieldsOf(record)
    is Booking -> fieldsOf(record)
    is Product -> fieldsOf(record)
    is Customer -> fieldsOf(record)
    is Sale -> fieldsOf(record)
    is SaleLine -> fieldsOf(record)
    is HoneyCorrection -> fieldsOf(record)
    is HarvestCleaning -> fieldsOf(record)
    is HarvestContainer -> fieldsOf(record)
    is ContainerType -> fieldsOf(record)
    is Attachment -> fieldsOf(record)
    is MedicinePurchase -> fieldsOf(record)
    is Vehicle -> fieldsOf(record)
    is TimeEntry -> fieldsOf(record)
    is Trip -> fieldsOf(record)
    is HarvestEntry -> fieldsOf(record)
    is Person -> fieldsOf(record)
    is Task -> fieldsOf(record)
    is OwnHiveType -> fieldsOf(record)
    is HarvestRemoval -> fieldsOf(record)
    is HarvestExtraction -> fieldsOf(record)
    is HiveTypeSetting -> fieldsOf(record)
    is Template -> fieldsOf(record)
}

internal fun decodeItem(kind: RecordKind, o: JsonObject): SyncItem {
    val meta = RecordMeta(
        id = o.uuid("id"),
        version = o.int("version"),
        updatedAt = o.instant("updatedAt"),
        updatedBy = o.uuid("updatedBy"),
        deletedAt = o.instantOrNull("deletedAt"),
    )
    if (meta.isDeleted) return SyncItem.Tombstone(kind, meta)
    val record = when (kind) {
        RecordKind.APIARY -> decodeApiary(meta, o)
        RecordKind.HIVE -> decodeHive(meta, o)
        RecordKind.HIVE_STAY -> decodeHiveStay(meta, o)
        RecordKind.COLONY -> decodeColony(meta, o)
        RecordKind.COLONY_PLACEMENT -> decodeColonyPlacement(meta, o)
        RecordKind.INSPECTION -> decodeInspection(meta, o)
        RecordKind.TREATMENT -> decodeTreatment(meta, o)
        RecordKind.HARVEST_BATCH -> decodeHarvestBatch(meta, o)
        RecordKind.HARVEST_ANALYSIS -> decodeHarvestAnalysis(meta, o)
        RecordKind.HARVEST_FILLING -> decodeHarvestFilling(meta, o)
        RecordKind.HARVEST_LIQUEFACTION -> decodeHarvestLiquefaction(meta, o)
        RecordKind.CONTACT -> decodeContact(meta, o)
        RecordKind.STOCK_ITEM -> decodeStockItem(meta, o)
        RecordKind.QUEEN -> decodeQueen(meta, o)
        RecordKind.QUEEN_ASSIGNMENT -> decodeQueenAssignment(meta, o)
        RecordKind.NEEDLE_TEST -> decodeNeedleTest(meta, o)
        RecordKind.SUGAR_TEST -> decodeSugarTest(meta, o)
        RecordKind.BREEDING_ASSESSMENT -> decodeBreedingAssessment(meta, o)
        RecordKind.KOERUNG_RESULT -> decodeKoerungResult(meta, o)
        RecordKind.CALENDAR_EVENT -> decodeCalendarEvent(meta, o)
        RecordKind.MATING_STATION -> decodeMatingStation(meta, o)
        RecordKind.REARING_SERIES -> decodeRearingSeries(meta, o)
        RecordKind.REARING_CELL -> decodeRearingCell(meta, o)
        RecordKind.FEEDING -> decodeFeeding(meta, o)
        RecordKind.COMB_CHANGE -> decodeCombChange(meta, o)
        RecordKind.COLONY_FORMATION -> decodeColonyFormation(meta, o)
        RecordKind.STOCK_BOOKING -> decodeStockBooking(meta, o)
        RecordKind.BOOKING_SUBCATEGORY -> decodeBookingSubcategory(meta, o)
        RecordKind.BOOKING -> decodeBooking(meta, o)
        RecordKind.PRODUCT -> decodeProduct(meta, o)
        RecordKind.CUSTOMER -> decodeCustomer(meta, o)
        RecordKind.SALE -> decodeSale(meta, o)
        RecordKind.SALE_LINE -> decodeSaleLine(meta, o)
        RecordKind.HONEY_CORRECTION -> decodeHoneyCorrection(meta, o)
        RecordKind.HARVEST_CLEANING -> decodeHarvestCleaning(meta, o)
        RecordKind.HARVEST_CONTAINER -> decodeHarvestContainer(meta, o)
        RecordKind.CONTAINER_TYPE -> decodeContainerType(meta, o)
        RecordKind.ATTACHMENT -> decodeAttachment(meta, o)
        RecordKind.MEDICINE_PURCHASE -> decodeMedicinePurchase(meta, o)
        RecordKind.VEHICLE -> decodeVehicle(meta, o)
        RecordKind.TIME_ENTRY -> decodeTimeEntry(meta, o)
        RecordKind.TRIP -> decodeTrip(meta, o)
        RecordKind.HARVEST_ENTRY -> decodeHarvestEntry(meta, o)
        RecordKind.PERSON -> decodePerson(meta, o)
        RecordKind.TASK -> decodeTask(meta, o)
        RecordKind.OWN_HIVE_TYPE -> decodeOwnHiveType(meta, o)
        RecordKind.HARVEST_REMOVAL -> decodeHarvestRemoval(meta, o)
        RecordKind.HARVEST_EXTRACTION -> decodeHarvestExtraction(meta, o)
        RecordKind.HIVE_TYPE_SETTING -> decodeHiveTypeSetting(meta, o)
        RecordKind.TEMPLATE -> decodeTemplate(meta, o)
    }
    return SyncItem.Live(record)
}
