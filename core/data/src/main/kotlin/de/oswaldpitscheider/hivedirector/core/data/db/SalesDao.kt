package de.oswaldpitscheider.hivedirector.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/** SA-01 to SA-03: the products, the customers and the sales with their lines. */
@Dao
interface SalesDao {
    @Query("SELECT * FROM product WHERE deletedAt IS NULL")
    fun observeLiveProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM product WHERE id = :id AND deletedAt IS NULL")
    fun observeLiveProduct(id: UUID): Flow<ProductEntity?>

    @Query("SELECT * FROM product WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLiveProduct(id: UUID): ProductEntity?

    @Query("SELECT * FROM product WHERE deletedAt IS NULL")
    suspend fun liveProducts(): List<ProductEntity>

    @Insert
    suspend fun insertProduct(row: ProductEntity)

    @Update
    suspend fun updateProduct(row: ProductEntity)

    @Query("SELECT * FROM customer WHERE deletedAt IS NULL")
    fun observeLiveCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customer WHERE id = :id AND deletedAt IS NULL")
    fun observeLiveCustomer(id: UUID): Flow<CustomerEntity?>

    @Query("SELECT * FROM customer WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLiveCustomer(id: UUID): CustomerEntity?

    @Insert
    suspend fun insertCustomer(row: CustomerEntity)

    @Update
    suspend fun updateCustomer(row: CustomerEntity)

    @Query("SELECT * FROM sale WHERE deletedAt IS NULL AND date >= :from AND date <= :to ORDER BY date DESC, rowid DESC")
    fun observeSalesBetween(from: LocalDate, to: LocalDate): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sale WHERE deletedAt IS NULL ORDER BY date DESC, rowid DESC")
    fun observeLiveSales(): Flow<List<SaleEntity>>

    @Query("SELECT * FROM sale WHERE id = :id AND deletedAt IS NULL")
    fun observeLiveSale(id: UUID): Flow<SaleEntity?>

    @Query("SELECT * FROM sale WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLiveSale(id: UUID): SaleEntity?

    @Insert
    suspend fun insertSale(row: SaleEntity)

    @Update
    suspend fun updateSale(row: SaleEntity)

    @Query("SELECT * FROM sale_line WHERE " + VISIBLE_SALE_LINE + " ORDER BY rowid")
    fun observeVisibleLines(): Flow<List<SaleLineEntity>>

    /** SA-07: the lines of the live sales dated from [from] to [to] only, so a month does not read the lines of all years. */
    @Query(
        "SELECT * FROM sale_line WHERE deletedAt IS NULL AND saleId IN " +
            "(SELECT id FROM sale WHERE deletedAt IS NULL AND date >= :from AND date <= :to) ORDER BY rowid",
    )
    fun observeVisibleLinesBetween(from: LocalDate, to: LocalDate): Flow<List<SaleLineEntity>>

    @Query("SELECT * FROM sale_line WHERE saleId = :saleId AND " + VISIBLE_SALE_LINE + " ORDER BY rowid")
    fun observeVisibleLinesOfSale(saleId: UUID): Flow<List<SaleLineEntity>>

    @Query("SELECT * FROM sale_line WHERE saleId = :saleId AND " + VISIBLE_SALE_LINE + " ORDER BY rowid")
    suspend fun linesOfSale(saleId: UUID): List<SaleLineEntity>

    @Insert
    suspend fun insertLine(row: SaleLineEntity)

    /** Cascade from a deleted or changed sale (SA-13): every live line gets [at]. */
    @Query(
        "UPDATE sale_line SET deletedAt = :at, updatedAt = :at, updatedBy = :by, version = version + 1 " +
            "WHERE saleId = :saleId AND deletedAt IS NULL",
    )
    suspend fun deleteLiveLinesOfSale(saleId: UUID, at: Instant, by: UUID)

    @Query("SELECT * FROM honey_correction WHERE deletedAt IS NULL ORDER BY date DESC, rowid DESC")
    fun observeLiveCorrections(): Flow<List<HoneyCorrectionEntity>>

    @Query("SELECT * FROM honey_correction WHERE batchId = :batchId AND deletedAt IS NULL ORDER BY date DESC, rowid DESC")
    fun observeLiveCorrectionsOfBatch(batchId: UUID): Flow<List<HoneyCorrectionEntity>>

    @Query("SELECT * FROM honey_correction WHERE id = :id AND deletedAt IS NULL")
    fun observeLiveCorrection(id: UUID): Flow<HoneyCorrectionEntity?>

    @Query("SELECT * FROM honey_correction WHERE id = :id AND deletedAt IS NULL")
    suspend fun findLiveCorrection(id: UUID): HoneyCorrectionEntity?

    @Insert
    suspend fun insertCorrection(row: HoneyCorrectionEntity)

    @Update
    suspend fun updateCorrection(row: HoneyCorrectionEntity)
}
