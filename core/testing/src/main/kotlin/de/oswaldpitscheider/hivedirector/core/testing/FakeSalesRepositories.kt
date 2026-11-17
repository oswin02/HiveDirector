package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.repository.CustomerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ProductRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SaleWithLines
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.CustomerInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ProductInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SaleInput
import de.oswaldpitscheider.hivedirector.core.model.validation.SaleLineInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.YearMonth
import java.util.UUID

/** In-memory products with the validation of [ProductInput] and the unique name. */
class FakeProductRepository : ProductRepository {
    val products = MutableStateFlow<List<Product>>(emptyList())
    val deleted = mutableListOf<UUID>()

    override fun observeAll(): Flow<List<Product>> = products.map { list -> list.sortedBy { it.name.lowercase() } }

    override fun observe(id: UUID): Flow<Product?> = products.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: ProductInput): WriteResult<Product> = when (val result = input.toEntity(testMeta(), active = true)) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid ->
            if (nameTaken(input.name, null)) {
                WriteResult.Rejected(setOf(ValidationError.PRODUCT_NAME_TAKEN))
            } else {
                products.value = products.value + result.value
                WriteResult.Saved(result.value)
            }
    }

    override suspend fun update(id: UUID, input: ProductInput): WriteResult<Product> {
        val existing = products.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = input.toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE), existing.active)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid ->
                if (nameTaken(input.name, id)) {
                    WriteResult.Rejected(setOf(ValidationError.PRODUCT_NAME_TAKEN))
                } else {
                    products.value = products.value.map { if (it.meta.id == id) result.value else it }
                    WriteResult.Saved(result.value)
                }
        }
    }

    override suspend fun setActive(id: UUID, active: Boolean): WriteResult<Product> {
        val existing = products.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        val saved = existing.copy(active = active)
        products.value = products.value.map { if (it.meta.id == id) saved else it }
        return WriteResult.Saved(saved)
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (products.value.none { it.meta.id == id }) return WriteResult.NotFound
        products.value = products.value.filterNot { it.meta.id == id }
        deleted += id
        return WriteResult.Saved(Unit)
    }

    private fun nameTaken(name: String, except: UUID?) = products.value.any { it.meta.id != except && it.name.lowercase() == name.trim().lowercase() }
}

/** In-memory customers with the validation of [CustomerInput]. */
class FakeCustomerRepository : CustomerRepository {
    val customers = MutableStateFlow<List<Customer>>(emptyList())
    val deleted = mutableListOf<UUID>()

    override fun observeAll(): Flow<List<Customer>> = customers.map { list -> list.sortedBy { it.name.lowercase() } }

    override fun observe(id: UUID): Flow<Customer?> = customers.map { list -> list.find { it.meta.id == id } }

    override suspend fun create(input: CustomerInput): WriteResult<Customer> = when (val result = input.toEntity(testMeta(), active = true)) {
        is Validated.Invalid -> WriteResult.Rejected(result.errors)
        is Validated.Valid -> {
            customers.value = customers.value + result.value
            WriteResult.Saved(result.value)
        }
    }

    override suspend fun update(id: UUID, input: CustomerInput): WriteResult<Customer> {
        val existing = customers.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        return when (val result = input.toEntity(existing.meta.touch(CHANGED_AT, TEST_DEVICE), existing.active)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                customers.value = customers.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun setActive(id: UUID, active: Boolean): WriteResult<Customer> {
        val existing = customers.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        val saved = existing.copy(active = active)
        customers.value = customers.value.map { if (it.meta.id == id) saved else it }
        return WriteResult.Saved(saved)
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (customers.value.none { it.meta.id == id }) return WriteResult.NotFound
        customers.value = customers.value.filterNot { it.meta.id == id }
        deleted += id
        return WriteResult.Saved(Unit)
    }
}

/** In-memory sales with the rules the screens rely on; the products come from [products]. Today is [TODAY]. */
class FakeSaleRepository(private val products: FakeProductRepository = FakeProductRepository()) : SaleRepository {
    val sales = MutableStateFlow<List<SaleWithLines>>(emptyList())
    val deleted = mutableListOf<UUID>()

    override fun observeMonth(month: YearMonth): Flow<List<SaleWithLines>> =
        sales.map { list -> list.filter { YearMonth.from(it.sale.date) == month }.sortedByDescending { it.sale.date } }

    override fun observeAll(): Flow<List<SaleWithLines>> = sales.map { list -> list.sortedByDescending { it.sale.date } }

    override fun observe(id: UUID): Flow<SaleWithLines?> = sales.map { list -> list.find { it.sale.meta.id == id } }

    override suspend fun create(sale: SaleInput, lines: List<SaleLineInput>): WriteResult<SaleWithLines> = save(null, sale, lines)

    override suspend fun update(id: UUID, sale: SaleInput, lines: List<SaleLineInput>): WriteResult<SaleWithLines> {
        if (sales.value.none { it.sale.meta.id == id }) return WriteResult.NotFound
        return save(id, sale, lines)
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (sales.value.none { it.sale.meta.id == id }) return WriteResult.NotFound
        sales.value = sales.value.filterNot { it.sale.meta.id == id }
        deleted += id
        return WriteResult.Saved(Unit)
    }

    private fun save(id: UUID?, input: SaleInput, lineInputs: List<SaleLineInput>): WriteResult<SaleWithLines> {
        val existing = id?.let { key -> sales.value.find { it.sale.meta.id == key } }
        val meta = existing?.sale?.meta?.touch(CHANGED_AT, TEST_DEVICE) ?: testMeta()
        val errors = linkedSetOf<ValidationError>()
        val saleResult = input.toEntity(meta, TODAY)
        if (saleResult is Validated.Invalid) errors += saleResult.errors
        if (lineInputs.isEmpty()) errors += ValidationError.SALE_EMPTY
        val lines = lineInputs.map { line ->
            val product = line.productId?.let { key -> products.products.value.find { it.meta.id == key } }
            if (line.productId != null && product == null) errors += ValidationError.PRODUCT_NOT_FOUND
            val result = line.toEntity(testMeta(), meta.id, product)
            if (result is Validated.Invalid) errors += if (line.productId != null) result.errors - ValidationError.SALE_LINE_PRODUCT_MISSING else result.errors
            (result as? Validated.Valid)?.value
        }
        if (errors.isNotEmpty()) return WriteResult.Rejected(errors)
        val saved = SaleWithLines((saleResult as Validated.Valid).value, lines.filterNotNull())
        sales.value = sales.value.filterNot { it.sale.meta.id == meta.id } + saved
        return WriteResult.Saved(saved)
    }
}
