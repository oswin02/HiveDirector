package de.oswaldpitscheider.hivedirector.core.data.db

import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingSubcategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import de.oswaldpitscheider.hivedirector.core.model.StockBooking
import de.oswaldpitscheider.hivedirector.core.model.StockItem
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.StockUnit

// Domain record ↔ table row. syncedVersion is device-local and exists only in the row.

fun StockItem.toEntity(syncedVersion: Int?) =
    StockItemEntity(meta.toColumns(syncedVersion), name, kind.code, unit.code, minimumMilli, place, active, notes)

fun StockItemEntity.toDomain() = StockItem(
    meta.toDomain(), name, decode(kind, "stock kind", StockKind::fromCode), decode(unit, "stock unit", StockUnit::fromCode), minimumMilli, place, active, notes,
)

fun StockBooking.toEntity(syncedVersion: Int?) = StockBookingEntity(meta.toColumns(syncedVersion), itemId, date, quantityMilli, reason.code, notes)

fun StockBookingEntity.toDomain() = StockBooking(meta.toDomain(), itemId, date, quantityMilli, decode(reason, "stock reason", StockReason::fromCode), notes)

fun Booking.toEntity(syncedVersion: Int?) = BookingEntity(
    meta.toColumns(syncedVersion), type.code, date, category.code, subcategoryId, amountCents, vatPermille, description, stockBookingId, notes,
)

fun BookingEntity.toDomain() = Booking(
    meta.toDomain(), decode(type, "booking type", BookingType::fromCode), date, decode(category, "booking category", BookingCategory::fromCode),
    subcategoryId, amountCents, vatPermille, description, stockBookingId, notes,
)

fun BookingSubcategory.toEntity(syncedVersion: Int?) = BookingSubcategoryEntity(meta.toColumns(syncedVersion), category.code, name)

fun BookingSubcategoryEntity.toDomain() = BookingSubcategory(meta.toDomain(), decode(category, "booking category", BookingCategory::fromCode), name)

fun Product.toEntity(syncedVersion: Int?) =
    ProductEntity(meta.toColumns(syncedVersion), name, honeyType, jarGrams, consumerPriceCents, retailerPriceCents, active)

fun ProductEntity.toDomain() = Product(meta.toDomain(), name, honeyType, jarGrams, consumerPriceCents, retailerPriceCents, active)

fun Customer.toEntity(syncedVersion: Int?) = CustomerEntity(meta.toColumns(syncedVersion), name, retailer, phone, address, notes, active)

fun CustomerEntity.toDomain() = Customer(meta.toDomain(), name, retailer, phone, address, notes, active)

fun Sale.toEntity(syncedVersion: Int?) = SaleEntity(meta.toColumns(syncedVersion), date, customerId, notes)

fun SaleEntity.toDomain() = Sale(meta.toDomain(), date, customerId, notes)

fun SaleLine.toEntity(syncedVersion: Int?) =
    SaleLineEntity(meta.toColumns(syncedVersion), saleId, productId, batchId, jarGrams, jars, grams, unitPriceCents, vatPermille)

fun SaleLineEntity.toDomain() = SaleLine(meta.toDomain(), saleId, productId, batchId, jarGrams, jars, grams, unitPriceCents, vatPermille)
