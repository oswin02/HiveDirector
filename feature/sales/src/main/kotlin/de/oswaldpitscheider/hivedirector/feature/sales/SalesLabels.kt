package de.oswaldpitscheider.hivedirector.feature.sales

import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError

/** The message of a refused value of a line of a sale (SA-03). */
internal fun ValidationError.lineMessage(): Int = when (this) {
    ValidationError.SALE_LINE_PRODUCT_MISSING -> R.string.sale_error_product
    ValidationError.SALE_LINE_BATCH_MISSING -> R.string.sale_error_batch
    ValidationError.AMOUNT_MISSING -> R.string.sale_error_quantity_missing
    ValidationError.QUANTITY_NOT_WHOLE -> R.string.sale_error_quantity_whole
    ValidationError.QUANTITY_ZERO -> R.string.sale_error_quantity_zero
    ValidationError.NUMBER_TOO_MANY_DECIMALS -> R.string.sale_error_quantity_decimals
    ValidationError.VAT_OUT_OF_RANGE -> R.string.sale_error_vat_range
    else -> R.string.sale_error_number
}

/** The message for a price; an empty field and a number with too many decimals read differently from a quantity. */
internal fun ValidationError.priceMessage(): Int = when (this) {
    ValidationError.AMOUNT_MISSING -> R.string.sale_error_price_missing
    ValidationError.NUMBER_TOO_MANY_DECIMALS -> R.string.sale_error_price_decimals
    ValidationError.AMOUNT_TOO_LARGE -> R.string.sale_error_price_large
    else -> R.string.sale_error_number
}

internal fun ValidationError.saleMessage(): Int = when (this) {
    ValidationError.DATE_IN_FUTURE -> R.string.sale_error_date_future
    ValidationError.CUSTOMER_NOT_FOUND -> R.string.sale_error_customer
    else -> R.string.sale_error_lines
}

internal fun ValidationError.productMessage(field: ProductField): Int = when {
    field == ProductField.NAME && this == ValidationError.NAME_TOO_LONG -> R.string.products_error_name_long
    field == ProductField.NAME && this == ValidationError.PRODUCT_NAME_TAKEN -> R.string.products_error_name_taken
    field == ProductField.NAME -> R.string.products_error_name_missing
    field == ProductField.JAR_SIZE -> R.string.products_error_jar_size
    this == ValidationError.AMOUNT_MISSING -> R.string.products_error_price_missing
    this == ValidationError.NUMBER_TOO_MANY_DECIMALS -> R.string.products_error_price_decimals
    this == ValidationError.AMOUNT_TOO_LARGE -> R.string.products_error_price_large
    else -> R.string.products_error_price_number
}

internal fun ValidationError.customerMessage(): Int = when (this) {
    ValidationError.NAME_TOO_LONG -> R.string.customers_error_name_long
    ValidationError.PHONE_INVALID -> R.string.customers_error_phone
    ValidationError.ADDRESS_TOO_LONG -> R.string.customers_error_address
    else -> R.string.customers_error_name_missing
}
