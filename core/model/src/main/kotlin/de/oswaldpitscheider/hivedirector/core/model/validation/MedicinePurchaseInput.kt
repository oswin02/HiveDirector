package de.oswaldpitscheider.hivedirector.core.model.validation

import de.oswaldpitscheider.hivedirector.core.model.MedicinePurchase
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import java.time.LocalDate

/** Raw form values of a [MedicinePurchase] (TR-01). */
data class MedicinePurchaseInput(
    val product: String? = null,
    val activeIngredient: String? = null,
    val batchNumber: String? = null,
    val purchasedOn: LocalDate,
    val supplier: String? = null,
    val quantity: String? = null,
    val notes: String? = null,
) {
    fun toEntity(meta: RecordMeta, today: LocalDate): Validated<MedicinePurchase> = validate {
        val product = required(normalizeText(product), ValidationError.PRODUCT_MISSING)
        check(!purchasedOn.isAfter(today), ValidationError.DATE_IN_FUTURE)
        thenBuild {
            MedicinePurchase(
                meta = meta,
                product = product.value,
                activeIngredient = normalizeText(activeIngredient),
                batchNumber = normalizeText(batchNumber),
                purchasedOn = purchasedOn,
                supplier = normalizeText(supplier),
                quantity = normalizeText(quantity),
                notes = normalizeText(notes),
            )
        }
    }
}
