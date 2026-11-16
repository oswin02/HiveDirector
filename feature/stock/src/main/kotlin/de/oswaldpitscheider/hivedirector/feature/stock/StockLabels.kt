package de.oswaldpitscheider.hivedirector.feature.stock

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockReason
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError

internal fun StockKind.labelRes(): Int = when (this) {
    StockKind.JARS -> R.string.stock_kind_jars
    StockKind.LIDS -> R.string.stock_kind_lids
    StockKind.LABELS -> R.string.stock_kind_labels
    StockKind.FRAMES -> R.string.stock_kind_frames
    StockKind.FEED -> R.string.stock_kind_feed
    StockKind.TREATMENT -> R.string.stock_kind_treatment
    StockKind.OTHER -> R.string.stock_kind_other
}

internal fun StockUnit.labelRes(): Int = when (this) {
    StockUnit.PIECE -> R.string.stock_unit_piece
    StockUnit.KG -> R.string.stock_unit_kg
    StockUnit.LITRE -> R.string.stock_unit_litre
}

internal fun StockReason.labelRes(): Int = when (this) {
    StockReason.PURCHASE -> R.string.stock_reason_purchase
    StockReason.USE -> R.string.stock_reason_use
    StockReason.CORRECTION -> R.string.stock_reason_correction
    StockReason.OTHER -> R.string.stock_reason_other
}

/** The stock as shown: the number and the unit, e.g. "236 pieces" or "12,5 kg". */
@Composable
internal fun levelText(milli: Int, unit: StockUnit): String =
    stringResource(R.string.stock_level, formatStockQuantity(milli), stringResource(unit.labelRes()))

/** The message of a refused input, in the words of the stock screens. */
internal fun ValidationError.messageRes(): Int = when (this) {
    ValidationError.NAME_MISSING -> R.string.stock_error_name_missing
    ValidationError.NAME_TOO_LONG -> R.string.stock_error_name_too_long
    ValidationError.STOCK_NAME_TAKEN -> R.string.stock_error_name_taken
    ValidationError.KIND_MISSING -> R.string.stock_error_kind_missing
    ValidationError.UNIT_MISSING -> R.string.stock_error_unit_missing
    ValidationError.STOCK_KIND_LOCKED -> R.string.stock_error_kind_locked
    ValidationError.PLACE_TOO_LONG -> R.string.stock_error_place_too_long
    ValidationError.QUANTITY_NOT_WHOLE -> R.string.stock_error_whole
    ValidationError.NUMBER_TOO_MANY_DECIMALS -> R.string.stock_error_decimals
    ValidationError.AMOUNT_MISSING -> R.string.stock_error_quantity_missing
    ValidationError.QUANTITY_ZERO -> R.string.stock_error_quantity_zero
    ValidationError.DATE_IN_FUTURE -> R.string.stock_error_date_future
    else -> R.string.stock_error_number
}
