package de.oswaldpitscheider.hivedirector.feature.money

import de.oswaldpitscheider.hivedirector.core.model.BookingCategory
import de.oswaldpitscheider.hivedirector.core.model.BookingType
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError

internal fun BookingCategory.labelRes(): Int = when (this) {
    BookingCategory.HONEY_SALES -> R.string.money_category_honey_sales
    BookingCategory.COLONIES_QUEENS -> R.string.money_category_colonies_queens
    BookingCategory.WAX -> R.string.money_category_wax
    BookingCategory.SUBSIDIES -> R.string.money_category_subsidies
    BookingCategory.OTHER_INCOME -> R.string.money_category_other_income
    BookingCategory.MATERIAL -> R.string.money_category_material
    BookingCategory.FEED -> R.string.money_category_feed
    BookingCategory.TREATMENT -> R.string.money_category_treatment
    BookingCategory.VEHICLE -> R.string.money_category_vehicle
    BookingCategory.FEES -> R.string.money_category_fees
    BookingCategory.OTHER_EXPENSE -> R.string.money_category_other_expense
}

internal fun BookingType.labelRes(): Int = if (this == BookingType.INCOME) R.string.money_income else R.string.money_expenses

/** The message of a refused value of a booking, in the words of the money screens. */
internal fun ValidationError.bookingMessage(stock: Boolean = false): Int = when (this) {
    ValidationError.CATEGORY_MISSING, ValidationError.CATEGORY_TYPE_MISMATCH -> R.string.money_error_category
    ValidationError.DATE_IN_FUTURE -> R.string.money_error_date_future
    ValidationError.AMOUNT_MISSING -> if (stock) R.string.money_error_stock_quantity else R.string.money_error_amount_missing
    ValidationError.NUMBER_TOO_MANY_DECIMALS -> R.string.money_error_amount_decimals
    ValidationError.AMOUNT_NOT_POSITIVE -> R.string.money_error_amount_zero
    ValidationError.AMOUNT_TOO_LARGE -> R.string.money_error_amount_large
    ValidationError.VAT_OUT_OF_RANGE -> R.string.money_error_vat_range
    ValidationError.DESCRIPTION_TOO_LONG -> R.string.money_error_description
    ValidationError.SUBCATEGORY_INVALID -> R.string.money_error_subcategory
    ValidationError.STOCK_ITEM_NOT_FOUND, ValidationError.EXPENSE_STOCK_NOT_ALLOWED -> R.string.money_error_stock_item
    ValidationError.QUANTITY_NOT_WHOLE -> R.string.money_error_stock_whole
    ValidationError.QUANTITY_ZERO -> R.string.money_error_stock_zero
    else -> R.string.money_error_amount_number
}

internal fun ValidationError.subcategoryMessage(): Int = when (this) {
    ValidationError.NAME_TOO_LONG -> R.string.money_error_name_too_long
    ValidationError.SUBCATEGORY_NAME_TAKEN -> R.string.money_error_name_taken
    ValidationError.CATEGORY_MISSING -> R.string.money_error_category
    else -> R.string.money_error_name_missing
}
