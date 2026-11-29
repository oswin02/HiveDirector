package de.oswaldpitscheider.hivedirector.core.model.sync.codec

import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrectionReason
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int

// The records of the stock and the business records, written to and read from the sync file.

// Format 13 (ST-01, ST-05): the stock, in the beekeeping file.
internal fun fieldsOf(record: StockItem): List<Pair<String, JsonElement>> = listOf(
    "name" to record.name.json(),
    "kind" to record.kind.code.json(),
    "unit" to record.unit.code.json(),
    "minimumMilli" to record.minimumMilli.json(),
    "place" to record.place.json(),
    "active" to JsonPrimitive(record.active),
    "notes" to record.notes.json(),
)

internal fun decodeStockItem(meta: RecordMeta, o: JsonObject) = StockItem(
    meta, o.string("name"), o.code("kind", StockKind::fromCode), o.code("unit", StockUnit::fromCode), o.intOrNull("minimumMilli"),
    o.stringOrNull("place"), o.boolean("active"), o.stringOrNull("notes"),
)

internal fun fieldsOf(record: StockBooking): List<Pair<String, JsonElement>> = listOf(
    "itemId" to record.itemId.json(),
    "date" to record.date.json(),
    "quantityMilli" to JsonPrimitive(record.quantityMilli),
    "reason" to record.reason.code.json(),
    "notes" to record.notes.json(),
)

internal fun decodeStockBooking(meta: RecordMeta, o: JsonObject) = StockBooking(
    meta, o.uuid("itemId"), o.date("date"), o.int("quantityMilli"), o.code("reason", StockReason::fromCode), o.stringOrNull("notes"),
)

// Format 13 (BU-11): the records of the business file.
internal fun fieldsOf(record: BookingSubcategory): List<Pair<String, JsonElement>> = listOf("category" to record.category.code.json(), "name" to record.name.json())

internal fun decodeBookingSubcategory(meta: RecordMeta, o: JsonObject) = BookingSubcategory(meta, o.code("category", BookingCategory::fromCode), o.string("name"))

internal fun fieldsOf(record: Booking): List<Pair<String, JsonElement>> = listOf(
    "type" to record.type.code.json(),
    "date" to record.date.json(),
    "category" to record.category.code.json(),
    "subcategoryId" to record.subcategoryId.json(),
    "amountCents" to JsonPrimitive(record.amountCents),
    "vatPermille" to record.vatPermille.json(),
    "description" to record.description.json(),
    "stockBookingId" to record.stockBookingId.json(),
    "notes" to record.notes.json(),
)

internal fun decodeBooking(meta: RecordMeta, o: JsonObject) = Booking(
    meta, o.code("type", BookingType::fromCode), o.date("date"), o.code("category", BookingCategory::fromCode), o.uuidOrNull("subcategoryId"),
    o.int("amountCents"), o.intOrNull("vatPermille"), o.stringOrNull("description"), o.uuidOrNull("stockBookingId"), o.stringOrNull("notes"),
)

internal fun fieldsOf(record: Product): List<Pair<String, JsonElement>> = listOf(
    "name" to record.name.json(),
    "honeyType" to record.honeyType.json(),
    "jarGrams" to record.jarGrams.json(),
    "consumerPriceCents" to JsonPrimitive(record.consumerPriceCents),
    "retailerPriceCents" to record.retailerPriceCents.json(),
    "active" to JsonPrimitive(record.active),
)

internal fun decodeProduct(meta: RecordMeta, o: JsonObject) = Product(
    meta, o.string("name"), o.stringOrNull("honeyType"), o.intOrNull("jarGrams"), o.int("consumerPriceCents"),
    o.intOrNull("retailerPriceCents"), o.boolean("active"),
)

internal fun fieldsOf(record: Customer): List<Pair<String, JsonElement>> = listOf(
    "name" to record.name.json(),
    "retailer" to JsonPrimitive(record.retailer),
    "phone" to record.phone.json(),
    "address" to record.address.json(),
    "notes" to record.notes.json(),
    "active" to JsonPrimitive(record.active),
)

internal fun decodeCustomer(meta: RecordMeta, o: JsonObject) = Customer(
    meta, o.string("name"), o.boolean("retailer"), o.stringOrNull("phone"), o.stringOrNull("address"), o.stringOrNull("notes"),
    o.boolean("active"),
)

internal fun fieldsOf(record: Sale): List<Pair<String, JsonElement>> = listOf("date" to record.date.json(), "customerId" to record.customerId.json(), "notes" to record.notes.json())

internal fun decodeSale(meta: RecordMeta, o: JsonObject) = Sale(meta, o.date("date"), o.uuidOrNull("customerId"), o.stringOrNull("notes"))

internal fun fieldsOf(record: SaleLine): List<Pair<String, JsonElement>> = listOf(
    "saleId" to record.saleId.json(),
    "productId" to record.productId.json(),
    "batchId" to record.batchId.json(),
    "jarGrams" to record.jarGrams.json(),
    "jars" to record.jars.json(),
    "grams" to record.grams.json(),
    "unitPriceCents" to JsonPrimitive(record.unitPriceCents),
    "vatPermille" to record.vatPermille.json(),
)

internal fun decodeSaleLine(meta: RecordMeta, o: JsonObject) = SaleLine(
    meta, o.uuid("saleId"), o.uuid("productId"), o.uuid("batchId"), o.intOrNull("jarGrams"), o.intOrNull("jars"), o.intOrNull("grams"),
    o.int("unitPriceCents"), o.intOrNull("vatPermille"),
)

internal fun fieldsOf(record: HoneyCorrection): List<Pair<String, JsonElement>> = listOf(
    "batchId" to record.batchId.json(),
    "date" to record.date.json(),
    "jarGrams" to record.jarGrams.json(),
    "jars" to record.jars.json(),
    "grams" to record.grams.json(),
    "reason" to record.reason.code.json(),
    "notes" to record.notes.json(),
)

internal fun decodeHoneyCorrection(meta: RecordMeta, o: JsonObject) = HoneyCorrection(
    meta, o.uuid("batchId"), o.date("date"), o.intOrNull("jarGrams"), o.intOrNull("jars"), o.intOrNull("grams"),
    o.code("reason", HoneyCorrectionReason::fromCode), o.stringOrNull("notes"),
)
