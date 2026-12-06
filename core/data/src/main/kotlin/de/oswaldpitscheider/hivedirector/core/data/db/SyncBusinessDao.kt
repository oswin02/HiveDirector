package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Query
import androidx.room.Upsert
import java.time.Instant

/** The sync queries of the tables of one subject area; Business (ADR 0119). */
interface SyncBusinessDao {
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
}
