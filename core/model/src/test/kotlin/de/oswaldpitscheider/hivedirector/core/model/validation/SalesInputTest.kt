package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.testMeta
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

// SA-01 to SA-03: products, customers and sales.
class SalesInputTest {

    private val today = LocalDate.of(2026, 11, 16)
    private val batch = UUID(0, 11)
    private val product = Product(testMeta(), "Blütenhonig 500 g", "Blütenhonig", 500, 800, 650)
    private val loose = Product(testMeta(), "Waldhonig lose", null, null, 1_600)

    @Test
    fun `SA-01 a product has a name, optionally a honey type and a jar size, and a consumer price, all trimmed`() {
        val saved = ProductInput(" Blütenhonig 500 g ", " Blütenhonig ", 500, 800, 650).toEntity(testMeta(), active = true).valid()

        assertEquals(listOf("Blütenhonig 500 g", "Blütenhonig", 500, 800, 650), listOf(saved.name, saved.honeyType, saved.jarGrams, saved.consumerPriceCents, saved.retailerPriceCents))
        val plain = ProductInput("Honig", "  ", null, 1_000, null).toEntity(testMeta(), true).valid()
        assertNull(plain.honeyType)
        assertNull(plain.jarGrams)
        assertNull(plain.retailerPriceCents)
    }

    @Test
    fun `SA-01 the name needs 1 to 60 characters, the jar size is whole grams above zero, the prices are not negative`() {
        ProductInput(" ", null, null, 100, null).toEntity(testMeta(), true).assertRejectedWithExactly(ValidationError.NAME_MISSING)
        ProductInput("a".repeat(61), null, null, 100, null).toEntity(testMeta(), true).assertRejectedWithExactly(ValidationError.NAME_TOO_LONG)
        ProductInput("Honig", null, 0, 100, null).toEntity(testMeta(), true).assertRejectedWithExactly(ValidationError.JAR_SIZE_INVALID)
        ProductInput("Honig", null, null, -1, null).toEntity(testMeta(), true).assertRejectedWithExactly(ValidationError.PRICE_INVALID)
        ProductInput("Honig", null, null, 100, -1).toEntity(testMeta(), true).assertRejectedWithExactly(ValidationError.PRICE_INVALID)
        ProductInput("Honig", null, null, 100_000_000, null).toEntity(testMeta(), true).assertRejectedWithExactly(ValidationError.PRICE_INVALID)
        ProductInput("Honig", null, null, 0, 0).toEntity(testMeta(), true).valid()
    }

    @Test
    fun `SA-02 a customer has a name, whether it is a retailer, and optionally a phone number, an address and notes`() {
        val saved = CustomerInput(" Hofladen Brixen ", true, " 0472 123456 ", " Domplatz 1 ", " Freitag ").toEntity(testMeta(), active = true).valid()

        assertEquals(listOf("Hofladen Brixen", true, "0472 123456", "Domplatz 1", "Freitag"), listOf(saved.name, saved.retailer, saved.phone, saved.address, saved.notes))
        val plain = CustomerInput("Anna", false, " ", " ", " ").toEntity(testMeta(), true).valid()
        assertNull(plain.phone)
        assertNull(plain.address)
    }

    @Test
    fun `SA-02 the name has 1 to 60 characters, a phone number follows the rules of the contacts, the address has at most 200`() {
        CustomerInput(" ", false).toEntity(testMeta(), true).assertRejectedWithExactly(ValidationError.NAME_MISSING)
        CustomerInput("a".repeat(61), false).toEntity(testMeta(), true).assertRejectedWithExactly(ValidationError.NAME_TOO_LONG)
        CustomerInput("Anna", false, phone = "ab").toEntity(testMeta(), true).assertRejectedWithExactly(ValidationError.PHONE_INVALID)
        CustomerInput("Anna", false, address = "a".repeat(201)).toEntity(testMeta(), true).assertRejectedWithExactly(ValidationError.ADDRESS_TOO_LONG)
        CustomerInput("Anna", false, address = "a".repeat(200)).toEntity(testMeta(), true).valid()
    }

    @Test
    fun `SA-03 a sale has a date that is not in the future, optionally a customer, and notes`() {
        val customer = UUID(0, 4)
        val saved = SaleInput(today, customer, " bar ").toEntity(testMeta(), today).valid()

        assertEquals(listOf(today, customer, "bar"), listOf(saved.date, saved.customerId, saved.notes))
        assertNull(SaleInput(today, null, null).toEntity(testMeta(), today).valid().customerId)
        SaleInput(today.plusDays(1), null, null).toEntity(testMeta(), today).assertRejectedWithExactly(ValidationError.DATE_IN_FUTURE)
    }

    @Test
    fun `SA-03 a line of jars takes the jar size of the product, a line of loose honey takes grams`() {
        val jars = SaleLineInput(product.meta.id, batch, jars = 24, unitPriceCents = 650).toEntity(testMeta(), UUID(0, 1), product).valid()
        assertEquals(listOf(500, 24, null, 650), listOf(jars.jarGrams, jars.jars, jars.grams, jars.unitPriceCents))

        val kilos = SaleLineInput(loose.meta.id, batch, grams = 2_500, unitPriceCents = 1_600, vatPermille = 100).toEntity(testMeta(), UUID(0, 1), loose).valid()
        assertEquals(listOf(null, null, 2_500, 100), listOf(kilos.jarGrams, kilos.jars, kilos.grams, kilos.vatPermille))
    }

    @Test
    fun `SA-03 a line needs a product, a batch, a price and a quantity that fits the product`() {
        fun errors(input: SaleLineInput, product: Product?) = (input.toEntity(testMeta(), UUID(0, 1), product) as Validated.Invalid).errors

        assertEquals(setOf(ValidationError.SALE_LINE_PRODUCT_MISSING), errors(SaleLineInput(null, batch, jars = 1, unitPriceCents = 100), null))
        assertEquals(setOf(ValidationError.SALE_LINE_BATCH_MISSING), errors(SaleLineInput(product.meta.id, null, jars = 1, unitPriceCents = 100), product))
        assertEquals(setOf(ValidationError.SALE_QUANTITY_INVALID), errors(SaleLineInput(product.meta.id, batch, unitPriceCents = 100), product))
        assertEquals(setOf(ValidationError.SALE_QUANTITY_INVALID), errors(SaleLineInput(product.meta.id, batch, jars = 0, unitPriceCents = 100), product))
        assertEquals(setOf(ValidationError.SALE_QUANTITY_INVALID), errors(SaleLineInput(product.meta.id, batch, grams = 500, unitPriceCents = 100), product))
        assertEquals(setOf(ValidationError.SALE_QUANTITY_INVALID), errors(SaleLineInput(loose.meta.id, batch, jars = 2, unitPriceCents = 100), loose))
        assertEquals(setOf(ValidationError.PRICE_INVALID), errors(SaleLineInput(product.meta.id, batch, jars = 1, unitPriceCents = -1), product))
        assertEquals(setOf(ValidationError.VAT_OUT_OF_RANGE), errors(SaleLineInput(product.meta.id, batch, jars = 1, unitPriceCents = 100, vatPermille = 1001), product))
    }
}
