package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import java.time.LocalDate
import java.util.UUID

// One table per synced record type. No foreign keys (ADR 0017); reference columns are indexed.
// Enums are stored by their stable code, weights in grams, scales as numbers.

/** Since version 14 (ST-01): material of the operation, in the beekeeping file. */
@Entity(tableName = "stock_item", primaryKeys = ["id"])
data class StockItemEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    val kind: String,
    val unit: String,
    val minimumMilli: Int?,
    val place: String?,
    val active: Boolean,
    val notes: String?,
)

/** Since version 14 (ST-05): a change of an item's stock. */
@Entity(tableName = "stock_booking", primaryKeys = ["id"], indices = [Index("itemId")])
data class StockBookingEntity(
    @Embedded val meta: MetaColumns,
    val itemId: UUID,
    val date: LocalDate,
    val quantityMilli: Int,
    val reason: String,
    val notes: String?,
)

/** Since version 14 (MO-01): an income or expense, in the business file. */
@Entity(tableName = "booking", primaryKeys = ["id"], indices = [Index("subcategoryId")])
data class BookingEntity(
    @Embedded val meta: MetaColumns,
    val type: String,
    val date: LocalDate,
    val category: String,
    val subcategoryId: UUID?,
    val amountCents: Int,
    val vatPermille: Int?,
    val description: String?,
    val stockBookingId: UUID?,
    val notes: String?,
)

/** Since version 14 (MO-03): an own subcategory. */
@Entity(tableName = "booking_subcategory", primaryKeys = ["id"])
data class BookingSubcategoryEntity(
    @Embedded val meta: MetaColumns,
    val category: String,
    val name: String,
)

/** Since version 14 (SA-01). */
@Entity(tableName = "product", primaryKeys = ["id"])
data class ProductEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    val honeyType: String?,
    val jarGrams: Int?,
    val consumerPriceCents: Int,
    val retailerPriceCents: Int?,
    val active: Boolean,
)

/** Since version 14 (SA-02). */
@Entity(tableName = "customer", primaryKeys = ["id"])
data class CustomerEntity(
    @Embedded val meta: MetaColumns,
    val name: String,
    val retailer: Boolean,
    val phone: String?,
    val address: String?,
    val notes: String?,
    val active: Boolean,
)

/** Since version 14 (SA-03). */
@Entity(tableName = "sale", primaryKeys = ["id"], indices = [Index("customerId")])
data class SaleEntity(
    @Embedded val meta: MetaColumns,
    val date: LocalDate,
    val customerId: UUID?,
    val notes: String?,
)

/** Since version 14 (SA-03). */
@Entity(tableName = "sale_line", primaryKeys = ["id"], indices = [Index("saleId"), Index("productId"), Index("batchId")])
data class SaleLineEntity(
    @Embedded val meta: MetaColumns,
    val saleId: UUID,
    val productId: UUID,
    val batchId: UUID,
    val jarGrams: Int?,
    val jars: Int?,
    val grams: Int?,
    val unitPriceCents: Int,
    val vatPermille: Int?,
)
