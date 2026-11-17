package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.Booking
import de.oswaldpitscheider.hivedirector.core.model.Contact
import de.oswaldpitscheider.hivedirector.core.model.Customer
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrectionReason
import de.oswaldpitscheider.hivedirector.core.model.Product
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Sale
import de.oswaldpitscheider.hivedirector.core.model.SaleLine
import java.time.LocalDate
import java.util.UUID

/** Values of a [Product] (SA-01): the prices are in euro cents. */
data class ProductInput(
    val name: String,
    val honeyType: String? = null,
    /** Null for a loose product sold by the kilogram. */
    val jarGrams: Int? = null,
    val consumerPriceCents: Int,
    val retailerPriceCents: Int? = null,
) {
    fun toEntity(meta: RecordMeta, active: Boolean): Validated<Product> = validate {
        val name = required(normalizeText(name), ValidationError.NAME_MISSING)
        check((normalizeText(this@ProductInput.name)?.length ?: 0) <= Product.NAME_MAX_LENGTH, ValidationError.NAME_TOO_LONG)
        check(jarGrams == null || jarGrams > 0, ValidationError.JAR_SIZE_INVALID)
        check(priceOk(consumerPriceCents) && (retailerPriceCents == null || priceOk(retailerPriceCents)), ValidationError.PRICE_INVALID)
        thenBuild {
            Product(meta, name.value, normalizeText(honeyType), jarGrams, consumerPriceCents, retailerPriceCents, active)
        }
    }
}

/** A price is at least 0 and at most 999,999.99 euro (SA-01, SA-03). */
internal fun priceOk(cents: Int): Boolean = cents in 0..Booking.MAX_AMOUNT_CENTS

/** Values of a [Customer] (SA-02). */
data class CustomerInput(
    val name: String,
    val retailer: Boolean,
    val phone: String? = null,
    val address: String? = null,
    val notes: String? = null,
) {
    fun toEntity(meta: RecordMeta, active: Boolean): Validated<Customer> = validate {
        val name = required(normalizeText(name), ValidationError.NAME_MISSING)
        check((normalizeText(this@CustomerInput.name)?.length ?: 0) <= Customer.NAME_MAX_LENGTH, ValidationError.NAME_TOO_LONG)
        check(normalizeText(phone)?.let(Contact::isValidPhone) ?: true, ValidationError.PHONE_INVALID)
        check((normalizeText(address)?.length ?: 0) <= Customer.ADDRESS_MAX_LENGTH, ValidationError.ADDRESS_TOO_LONG)
        thenBuild { Customer(meta, name.value, retailer, normalizeText(phone), normalizeText(address), normalizeText(notes), active) }
    }
}

/** Values of a [Sale] without its lines (SA-03). */
data class SaleInput(val date: LocalDate, val customerId: UUID? = null, val notes: String? = null) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<Sale> = validate {
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        thenBuild { Sale(meta, date, customerId, normalizeText(notes)) }
    }
}

/** Values of a [SaleLine] (SA-03): [jars] for a product with a jar size, [grams] for loose honey. */
data class SaleLineInput(
    val productId: UUID?,
    val batchId: UUID?,
    val jars: Int? = null,
    val grams: Int? = null,
    val unitPriceCents: Int,
    val vatPermille: Int? = null,
) {
    /** [product] is the chosen product; the jar size is copied from it, so a later change of the product does not change the sale. */
    fun toEntity(meta: RecordMeta, saleId: UUID, product: Product?): Validated<SaleLine> = validate {
        check(productId != null && product != null, ValidationError.SALE_LINE_PRODUCT_MISSING)
        check(batchId != null, ValidationError.SALE_LINE_BATCH_MISSING)
        val quantityOk = when {
            product == null -> true
            product.jarGrams != null -> jars != null && jars >= 1 && grams == null
            else -> grams != null && grams >= 1 && jars == null
        }
        check(quantityOk, ValidationError.SALE_QUANTITY_INVALID)
        check(priceOk(unitPriceCents), ValidationError.PRICE_INVALID)
        check(vatPermille == null || vatPermille in 0..Booking.MAX_VAT_PERMILLE, ValidationError.VAT_OUT_OF_RANGE)
        thenBuild {
            SaleLine(meta, saleId, productId!!, batchId!!, product!!.jarGrams, jars, grams, unitPriceCents, vatPermille)
        }
    }
}

/** Values of a [HoneyCorrection] (SA-10): jars of a size or loose grams; negative when an inventory found more. */
data class HoneyCorrectionInput(
    val batchId: UUID?,
    val date: LocalDate,
    val jarGrams: Int? = null,
    val jars: Int? = null,
    val grams: Int? = null,
    val reason: HoneyCorrectionReason,
    val notes: String? = null,
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<HoneyCorrection> = validate {
        check(batchId != null, ValidationError.BATCH_NOT_FOUND)
        check(!date.isAfter(today), ValidationError.DATE_IN_FUTURE)
        check(jarGrams == null || jarGrams > 0, ValidationError.JAR_SIZE_INVALID)
        val amountOk = when {
            jars != null && grams == null -> jarGrams != null && jars != 0
            grams != null && jars == null -> jarGrams == null && grams != 0
            else -> false
        }
        check(amountOk, ValidationError.CORRECTION_AMOUNT_INVALID)
        thenBuild { HoneyCorrection(meta, batchId!!, date, jarGrams, jars, grams, reason, normalizeText(notes)) }
    }
}
